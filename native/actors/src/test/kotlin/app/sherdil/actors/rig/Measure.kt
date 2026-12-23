package app.sherdil.actors.rig

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Plain arrays only: 3 floats a position and normal, 3 indices a triangle, 4 joints and 4 weights a vertex. */
class Shape(val positions: FloatArray, val normals: FloatArray, val indices: IntArray, val joints: IntArray, val weights: FloatArray) {
    val vertices get() = positions.size / 3
    val triangles get() = indices.size / 3
}

/**
 * Geometry measurements that know nothing of the code that made the mesh.
 * A palette holds one column-major 4x4 per joint (joint world times inverse bind), 16 floats each. Lengths are metres.
 */
object Measure {
    /** [open] directed edges have no partner running the other way, [crowded] edges carry over two faces, [volume] is negative when inside out. */
    data class Closure(val open: Int, val crowded: Int, val degenerate: Int, val volume: Double) {
        val watertight get() = open == 0 && volume > 0
    }

    /** Copies that share a position exactly (a UV seam) count as one point. */
    fun weld(positions: FloatArray): IntArray {
        val seen = HashMap<Triple<Float, Float, Float>, Int>()
        return IntArray(positions.size / 3) { seen.getOrPut(Triple(positions[it * 3] + 0f, positions[it * 3 + 1] + 0f, positions[it * 3 + 2] + 0f)) { it } }
    }

    fun closure(positions: FloatArray, indices: IntArray): Closure {
        val id = weld(positions)
        val runs = HashMap<Long, Int>()
        var degenerate = 0
        var volume = 0.0
        for (t in indices.indices step 3) {
            val c = IntArray(3) { id[indices[t + it]] }
            if (c[0] == c[1] || c[1] == c[2] || c[2] == c[0]) { degenerate++; continue }
            for (k in 0..2) runs.merge(key(c[k], c[(k + 1) % 3]), 1, Int::plus)
            val (a, b, d) = c.map { point(positions, it) }
            volume += dot(a, cross(b, d)) / 6
        }
        var open = 0
        var crowded = 0
        for ((edge, n) in runs) {
            val back = runs[key(edge.toInt(), (edge ushr 32).toInt())] ?: 0
            open += max(0, n - back)
            if (n + back > 2 && (edge ushr 32).toInt() < edge.toInt()) crowded++
        }
        return Closure(open, crowded, degenerate, volume)
    }

    /** Vertices whose weights are negative, not finite, do not sum to one, or name a joint the skeleton lacks. */
    fun badWeights(shape: Shape, jointCount: Int, slack: Float = 1e-3f): Int = (0 until shape.vertices).count { v ->
        val w = (0..3).map { shape.weights[v * 4 + it] }
        w.any { !it.isFinite() || it < 0 } || abs(w.sum() - 1) > slack || (0..3).any { w[it] > 0 && shape.joints[v * 4 + it] !in 0 until jointCount }
    }

    /** Linear blend skinning, written apart from the production one so that the two can be compared. */
    fun skin(shape: Shape, palette: FloatArray): Shape {
        val p = FloatArray(shape.positions.size)
        val n = FloatArray(shape.normals.size)
        for (v in 0 until shape.vertices) {
            val m = DoubleArray(16)
            for (k in 0..3) {
                val w = shape.weights[v * 4 + k]
                if (w != 0f) for (i in 0..15) m[i] += w.toDouble() * palette[shape.joints[v * 4 + k] * 16 + i]
            }
            val a = point(shape.positions, v)
            val b = point(shape.normals, v)
            val d = DoubleArray(3) { r -> m[r] * b[0] + m[4 + r] * b[1] + m[8 + r] * b[2] }
            val l = max(length(d), 1e-12)
            for (r in 0..2) {
                p[v * 3 + r] = (m[r] * a[0] + m[4 + r] * a[1] + m[8 + r] * a[2] + m[12 + r]).toFloat()
                n[v * 3 + r] = (d[r] / l).toFloat()
            }
        }
        return Shape(p, n, shape.indices, shape.joints, shape.weights)
    }

    /** The corners of each connected surface. */
    fun shells(places: FloatArray, corners: IntArray): List<IntArray> {
        val id = weld(places)
        val root = IntArray(places.size / 3) { it }
        fun find(x: Int): Int {
            var r = x
            while (root[r] != r) r = root[r]
            root[x] = r
            return r
        }
        for (i in corners.indices) root[find(id[corners[i]])] = find(id[corners[i - i % 3]])
        return corners.indices.groupBy { find(id[corners[it]]) }.values.map { all -> all.map { corners[it] }.toIntArray() }
    }

    /** [area] and [share] are the cloth that faces the wrong way, [worst] the lowest cosine between a face and its skinned normal. */
    data class Inverted(val count: Int, val area: Double, val share: Double, val worst: Double, val triangle: Int)

    /** Faces that turn against their own skinned vertex normals. Slivers under [sliver] square metres have no reliable normal. */
    fun inverted(shape: Shape, sliver: Double = 1e-7, limit: Double = 0.0): Inverted {
        var count = 0; var area = 0.0; var total = 0.0; var worst = 1.0; var which = -1
        for (t in 0 until shape.triangles) {
            val (a, b, c) = (0..2).map { point(shape.positions, shape.indices[t * 3 + it]) }
            val face = cross(minus(b, a), minus(c, a))
            val size = length(face) / 2
            total += size
            if (size < sliver) continue
            val normal = DoubleArray(3) { r -> (0..2).sumOf { shape.normals[shape.indices[t * 3 + it] * 3 + r].toDouble() } }
            val cosine = dot(face, normal) / max(2 * size * length(normal), 1e-12)
            if (cosine < worst) { worst = cosine; which = t }
            if (cosine < limit) { count++; area += size }
        }
        return Inverted(count, area, area / max(total, 1e-12), worst, which)
    }

    /** One slice of a limb: [width] runs along the hinge axis, [depth] across it. [closed] is false when the slice hits a hole. */
    data class Section(val at: Double, val area: Double, val width: Double, val depth: Double, val closed: Boolean)

    /** The outline of a closed mesh on a plane, taking only the loop that surrounds or lies nearest [centre]. Null when the plane misses. */
    fun section(positions: FloatArray, indices: IntArray, centre: DoubleArray, normal: DoubleArray, hinge: DoubleArray, at: Double = 0.0): Section? {
        val n = unit(normal)
        val u = unit(minus(hinge, scale(n, dot(hinge, n))))
        val v = cross(n, u)
        val id = weld(positions)
        val side = DoubleArray(positions.size / 3) { dot(minus(point(positions, it), centre), n).let { d -> if (d == 0.0) 1e-12 else d } }
        val spots = HashMap<Long, DoubleArray>()
        val lines = ArrayList<Pair<Long, Long>>()
        for (t in indices.indices step 3) {
            val ends = ArrayList<Pair<Long, Boolean>>(2)
            for (k in 0..2) {
                val a = indices[t + k]; val b = indices[t + (k + 1) % 3]
                if (side[a] > 0 == side[b] > 0) continue
                val name = key(min(id[a], id[b]), max(id[a], id[b]))
                spots.getOrPut(name) {
                    val f = side[a] / (side[a] - side[b])
                    val p = point(positions, a); val q = point(positions, b)
                    val r = DoubleArray(3) { p[it] + (q[it] - p[it]) * f - centre[it] }
                    doubleArrayOf(dot(r, u), dot(r, v))
                }
                ends += name to (side[a] > 0)
            }
            if (ends.size == 2 && ends[0].first != ends[1].first) lines += if (ends[0].second) ends[0].first to ends[1].first else ends[1].first to ends[0].first
        }
        if (lines.isEmpty()) return null
        val parent = HashMap<Long, Long>()
        fun root(x: Long): Long { var r = x; while (parent.getOrDefault(r, r) != r) r = parent.getValue(r); parent[x] = r; return r }
        for ((a, b) in lines) parent[root(a)] = root(b)
        val loops = lines.groupBy { root(it.first) }.values.map { loop ->
            val p = loop.map { spots.getValue(it.first) } + loop.map { spots.getValue(it.second) }
            val area = abs(loop.sumOf { (a, b) -> spots.getValue(a).let { s -> spots.getValue(b).let { e -> s[0] * e[1] - s[1] * e[0] } } } / 2)
            val turns = abs(loop.sumOf { (a, b) -> spots.getValue(a).let { s -> spots.getValue(b).let { e -> atan2(s[0] * e[1] - s[1] * e[0], s[0] * e[0] + s[1] * e[1]) } } }) / (2 * PI)
            val closed = loop.map { it.first }.sorted() == loop.map { it.second }.sorted()
            (if (turns > 0.5) -1.0 else p.minOf { hypot(it[0], it[1]) }) to
                Section(at, area, p.maxOf { it[0] } - p.minOf { it[0] }, p.maxOf { it[1] } - p.minOf { it[1] }, closed)
        }
        return loops.minWith(compareBy({ it.first }, { -it.second.area })).second
    }

    /** Lowest posed to bind ratios found along a limb, with the slice that gave the lowest depth. */
    data class Bend(val area: Double, val width: Double, val depth: Double, val at: Double, val missed: Int)

    /**
     * Slices a limb at the same stations in bind and posed. Each chain is three points: root joint, hinge, end joint.
     * Station -1 is the root, 0 the hinge, 1 the end. The slicing plane turns smoothly through the bisector near the hinge.
     * A healthy bend keeps depth, area and width near 1 or above: plain two-bone skinning gives a depth of cos(half the bend).
     */
    fun bend(bind: Shape, posed: Shape, bindChain: List<DoubleArray>, posedChain: List<DoubleArray>, bindHinge: DoubleArray, posedHinge: DoubleArray,
             reach: Double = 0.6, stations: Int = 49): Bend {
        var area = Double.MAX_VALUE; var width = Double.MAX_VALUE; var depth = Double.MAX_VALUE; var at = 0.0; var missed = 0
        fun cut(shape: Shape, chain: List<DoubleArray>, hinge: DoubleArray, s: Double): Section? {
            val before = unit(minus(chain[1], chain[0])); val after = unit(minus(chain[2], chain[1]))
            val centre = if (s < 0) plus(chain[1], scale(minus(chain[0], chain[1]), -s)) else plus(chain[1], scale(minus(chain[2], chain[1]), s))
            val f = ((s / 0.3 + 1) / 2).coerceIn(0.0, 1.0)
            return section(shape.positions, shape.indices, centre, plus(scale(before, 1 - f), scale(after, f)), hinge, s)
        }
        for (i in 0 until stations) {
            val s = -reach + 2 * reach * i / (stations - 1)
            val a = cut(bind, bindChain, bindHinge, s)
            val b = cut(posed, posedChain, posedHinge, s)
            if (a == null || b == null || !a.closed || !b.closed) { missed++; continue }
            area = min(area, b.area / a.area); width = min(width, b.width / a.width)
            if (b.depth / a.depth < depth) { depth = b.depth / a.depth; at = s }
        }
        return Bend(area, width, depth, at, missed)
    }

    /** Above one half means [p] is inside. Stays right for overlapping shells, where counting ray hits does not. */
    fun winding(positions: FloatArray, indices: IntArray, p: DoubleArray): Double {
        var sum = 0.0
        for (t in indices.indices step 3) {
            val (a, b, c) = (0..2).map { minus(point(positions, indices[t + it]), p) }
            val la = length(a); val lb = length(b); val lc = length(c)
            sum += 2 * atan2(dot(a, cross(b, c)), la * lb * lc + dot(a, b) * lc + dot(b, c) * la + dot(c, a) * lb)
        }
        return sum / (4 * PI)
    }

    fun distance(positions: FloatArray, indices: IntArray, p: DoubleArray): Double {
        var best = Double.MAX_VALUE
        for (t in indices.indices step 3) best = min(best, triangleDistance(p, point(positions, indices[t]), point(positions, indices[t + 1]), point(positions, indices[t + 2])))
        return best
    }

    /** [gap] is the widest opening on any side of the seam, [unsewn] the sides that had no overlap even in bind, [held] the share of tucked points still inside. */
    data class Seam(val gap: Double, val open: Int, val unsewn: Int, val held: Double, val tucked: Int)

    /**
     * [tuck] is the piece that disappears into [cover], as a glove cuff does into a sleeve. In bind its vertices inside the cover are sorted into
     * [sides] around the axis. After posing, a side is open when none of its tucked points is still inside, and the gap is how far the nearest one is.
     */
    fun seam(tuck: Shape, cover: Shape, posedTuck: Shape, posedCover: Shape, centre: DoubleArray, axis: DoubleArray, sides: Int = 16): Seam {
        val n = unit(axis)
        val u = unit(cross(n, if (abs(n[0]) < 0.8) doubleArrayOf(1.0, 0.0, 0.0) else doubleArrayOf(0.0, 1.0, 0.0)))
        val v = cross(n, u)
        val low = DoubleArray(3) { r -> (0 until cover.vertices).minOf { cover.positions[it * 3 + r] }.toDouble() }
        val high = DoubleArray(3) { r -> (0 until cover.vertices).maxOf { cover.positions[it * 3 + r] }.toDouble() }
        val groups = List(sides) { ArrayList<Int>() }
        for (i in weld(tuck.positions).distinct()) {
            val p = point(tuck.positions, i)
            if ((0..2).any { p[it] < low[it] || p[it] > high[it] } || winding(cover.positions, cover.indices, p) < 0.5) continue
            val r = minus(p, centre)
            groups[((atan2(dot(r, v), dot(r, u)) / (2 * PI) + 1) * sides).toInt() % sides] += i
        }
        var gap = 0.0; var open = 0; var held = 0
        for (group in groups) {
            if (group.isEmpty()) continue
            val kept = group.count { winding(posedCover.positions, posedCover.indices, point(posedTuck.positions, it)) >= 0.5 }
            held += kept
            if (kept == 0) { open++; gap = max(gap, group.minOf { distance(posedCover.positions, posedCover.indices, point(posedTuck.positions, it)) }) }
        }
        val tucked = groups.sumOf { it.size }
        return Seam(gap, open, groups.count { it.isEmpty() }, held / max(tucked, 1).toDouble(), tucked)
    }

    /** Posed to bind length over the welded edges. [high99] is the 99th percentile, which one bad edge cannot move. */
    data class Stretch(val low: Double, val high: Double, val high99: Double, val a: Int, val b: Int)

    /** Edges shorter than [shortest] in bind are left out: the mesher leaves some that are too small to see. */
    fun stretch(bind: Shape, posed: Shape, shortest: Double = 0.002): Stretch {
        val id = weld(bind.positions)
        val edges = HashSet<Long>()
        for (t in bind.indices.indices step 3) for (k in 0..2) {
            val a = id[bind.indices[t + k]]; val b = id[bind.indices[t + (k + 1) % 3]]
            if (a != b) edges += key(min(a, b), max(a, b))
        }
        val all = edges.mapNotNull {
            val a = (it ushr 32).toInt(); val b = it.toInt()
            val was = length(minus(point(bind.positions, a), point(bind.positions, b)))
            if (was < shortest) null else length(minus(point(posed.positions, a), point(posed.positions, b))) / was to it
        }.sortedBy { it.first }
        require(all.isNotEmpty()) { "no edge is as long as $shortest" }
        val top = all.last()
        return Stretch(all.first().first, top.first, all[(all.size - 1) * 99 / 100].first, (top.second ushr 32).toInt(), top.second.toInt())
    }

    /** Vertices that one bind point shares but skinning pulls apart: a UV seam whose copies carry different weights. Metres. */
    fun split(bind: Shape, posed: Shape): Double {
        val id = weld(bind.positions)
        return (0 until bind.vertices).maxOf { length(minus(point(posed.positions, it), point(posed.positions, id[it]))) }
    }

    /** Clearances over the ground in metres, negative when sunk. [heel] and [toe] are the lowest points of the back and front third. */
    data class Sole(val heel: Double, val toe: Double, val lowest: Double, val touching: Double) {
        val floating get() = max(0.0, lowest)
        val sunk get() = max(0.0, -lowest)
    }

    /**
     * The tread is every vertex within [tread] of the lowest point of one boot in bind, whose toe points to -Z.
     * [posed] is in world metres and [ground] gives the height of the land under (x, z). [touching] is the share of tread within [slack] of it.
     */
    fun sole(bind: Shape, posed: Shape, tread: Double = 0.012, slack: Double = 0.005, ground: (Double, Double) -> Double = { _, _ -> 0.0 }): Sole {
        val floor = (0 until bind.vertices).minOf { bind.positions[it * 3 + 1] }
        val under = (0 until bind.vertices).filter { bind.positions[it * 3 + 1] <= floor + tread }
        val front = under.minOf { bind.positions[it * 3 + 2] }; val back = under.maxOf { bind.positions[it * 3 + 2] }
        val clear = under.associateWith { point(posed.positions, it).let { p -> p[1] - ground(p[0], p[2]) } }
        val third = (back - front) / 3
        return Sole(under.filter { bind.positions[it * 3 + 2] >= back - third }.minOf { clear.getValue(it) },
            under.filter { bind.positions[it * 3 + 2] <= front + third }.minOf { clear.getValue(it) },
            (0 until posed.vertices).minOf { point(posed.positions, it).let { p -> p[1] - ground(p[0], p[2]) } },
            clear.values.count { abs(it) <= slack } / under.size.toDouble())
    }

    private fun key(a: Int, b: Int) = (a.toLong() shl 32) or b.toLong()
    private fun point(a: FloatArray, i: Int) = doubleArrayOf(a[i * 3].toDouble(), a[i * 3 + 1].toDouble(), a[i * 3 + 2].toDouble())
    private fun plus(a: DoubleArray, b: DoubleArray) = DoubleArray(3) { a[it] + b[it] }
    private fun minus(a: DoubleArray, b: DoubleArray) = DoubleArray(3) { a[it] - b[it] }
    private fun scale(a: DoubleArray, s: Double) = DoubleArray(3) { a[it] * s }
    private fun dot(a: DoubleArray, b: DoubleArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
    private fun cross(a: DoubleArray, b: DoubleArray) = doubleArrayOf(a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
    private fun length(a: DoubleArray) = sqrt(dot(a, a))
    private fun unit(a: DoubleArray) = scale(a, 1 / max(length(a), 1e-12))

    private fun triangleDistance(p: DoubleArray, a: DoubleArray, b: DoubleArray, c: DoubleArray): Double {
        val ab = minus(b, a); val ac = minus(c, a); val n = cross(ab, ac); val nn = dot(n, n)
        if (nn > 1e-24) {
            val r = minus(p, a)
            val v = dot(cross(r, ac), n) / nn; val w = dot(cross(ab, r), n) / nn
            if (v >= 0 && w >= 0 && v + w <= 1) return abs(dot(r, n)) / sqrt(nn)
        }
        return minOf(segmentDistance(p, a, b), segmentDistance(p, b, c), segmentDistance(p, c, a))
    }

    private fun segmentDistance(p: DoubleArray, a: DoubleArray, b: DoubleArray): Double {
        val d = minus(b, a)
        return length(minus(p, plus(a, scale(d, (dot(minus(p, a), d) / max(dot(d, d), 1e-24)).coerceIn(0.0, 1.0)))))
    }
}

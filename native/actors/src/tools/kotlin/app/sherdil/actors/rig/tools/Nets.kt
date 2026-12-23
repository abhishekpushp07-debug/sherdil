package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*
import java.util.stream.IntStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot

/**
 * One closed garment or part, sculpted between [low] and [high] with cubes of [cell] metres and then thinned to [triangles].
 * [cut] says how its cloth is laid out flat.
 */
class Piece(
    val name: String, val surface: Surface, val cell: Double, val triangles: Int, val low: Vec3, val high: Vec3,
    val follows: Follows, val colour: (Vec3, Vec3) -> Vec3, val cut: Cut = BOLT, val field: Field,
)

/** Lays a triangle on a flat sheet of cloth: given its middle and its normal, it tells where any point near by lands, in metres. */
typealias Cut = (Vec3, Vec3) -> (Vec3) -> Pair<Double, Double>

/** Cloth laid on from the side it faces. */
val BOLT: Cut = { _, normal ->
    when ((0..2).maxByOrNull { abs(normal.axis(it)) }) {
        0 -> { p -> p.z to p.y }
        1 -> { p -> p.x to p.z }
        else -> { p -> p.x to p.y }
    }
}

/**
 * Cloth rolled round an upright body or a limb, with the seam where [seam] radians point. [place] brings a point to that limb,
 * whose length runs along Y. [girth] is how many metres of cloth go once round, divided by a full turn.
 */
fun rolled(girth: Double, seam: Double, place: (Vec3) -> Vec3): Cut = { middle, _ ->
    val centre = turned(around(place(middle)) - seam - PI)
    val lay = { p: Vec3 ->
        val q = place(p)
        // On a slope the cloth is longer than it is tall.
        girth * (centre + turned(around(q) - seam - PI - centre)) to q.y - 0.7 * hypot(q.x, q.z)
    }
    lay
}

/**
 * Turns a field into triangles by surface nets: one vertex in every cube the skin crosses, one square across every edge it cuts.
 * Each vertex then slides onto the true skin and takes the field's own slope as its normal. [shade] darkens the creases.
 */
fun MeshBuilder.sculpt(piece: Piece, shade: (Vec3, Vec3) -> Double) {
    val cell = piece.cell
    val size = piece.high - piece.low
    val nx = ceil(size.x / cell).toInt() + 1
    val ny = ceil(size.y / cell).toInt() + 1
    val nz = ceil(size.z / cell).toInt() + 1
    val field = piece.field
    fun corner(x: Int, y: Int, z: Int) = (z * ny + y) * nx + x
    fun place(x: Double, y: Double, z: Double) = piece.low + Vec3(x, y, z) * cell
    val values = DoubleArray(nx * ny * nz)
    IntStream.range(0, nz).parallel().forEach { z ->
        for (y in 0 until ny) for (x in 0 until nx) {
            val value = field.at(place(x.toDouble(), y.toDouble(), z.toDouble()))
            values[corner(x, y, z)] = value
            check(value > 0 || x in 1..nx - 2 && y in 1..ny - 2 && z in 1..nz - 2) { "${piece.name} is cut off by its bounds" }
        }
    }

    val cubes = ArrayList<IntArray>()
    val index = IntArray(values.size) { -1 }
    for (z in 0 until nz - 1) for (y in 0 until ny - 1) for (x in 0 until nx - 1) {
        val inside = (0..7).count { values[corner(x + (it and 1), y + (it shr 1 and 1), z + (it shr 2))] < 0 }
        if (inside in 1..7) {
            index[corner(x, y, z)] = cubes.size
            cubes += intArrayOf(x, y, z)
        }
    }

    val places = arrayOfNulls<Vec3>(cubes.size)
    IntStream.range(0, cubes.size).parallel().forEach { i ->
        val (x, y, z) = cubes[i]
        var sum = Vec3.ZERO
        var cuts = 0
        for ((from, to) in EDGES) {
            val a = values[corner(x + (from and 1), y + (from shr 1 and 1), z + (from shr 2))]
            val b = values[corner(x + (to and 1), y + (to shr 1 and 1), z + (to shr 2))]
            if ((a < 0) == (b < 0)) continue
            val t = a / (a - b)
            fun part(bit: Int) = (from shr bit and 1) * (1 - t) + (to shr bit and 1) * t
            sum += Vec3(part(0), part(1), part(2))
            cuts++
        }
        val middle = sum * (1.0 / cuts)
        val start = place(x + middle.x, y + middle.y, z + middle.z)
        var at = start
        repeat(3) {
            val slope = field.slope(at)
            at -= slope * (field.at(at) / (slope dot slope).coerceAtLeast(0.2))
        }
        places[i] = if ((at - start).length > cell) start else at
    }

    val corners = ArrayList<Int>()
    fun square(a: Int, b: Int, c: Int, d: Int) {
        // Cut along the shorter diagonal, which keeps thin folds from turning into saw teeth.
        fun gap(i: Int, j: Int) = (places[i]!! - places[j]!!).length
        corners += if (gap(a, c) <= gap(b, d)) listOf(a, b, c, a, c, d) else listOf(b, c, d, b, d, a)
    }
    for (z in 1 until nz - 1) for (y in 1 until ny - 1) for (x in 1 until nx - 1) {
        val here = values[corner(x, y, z)] < 0
        fun cube(dx: Int, dy: Int, dz: Int) = index[corner(x - dx, y - dy, z - dz)]
        fun across(far: Double, a: Int, b: Int, c: Int, d: Int) {
            if ((far < 0) == here) return
            if (here) square(a, b, c, d) else square(d, c, b, a)
        }
        across(values[corner(x + 1, y, z)], cube(0, 1, 1), cube(0, 0, 1), cube(0, 0, 0), cube(0, 1, 0))
        across(values[corner(x, y + 1, z)], cube(1, 0, 1), cube(1, 0, 0), cube(0, 0, 0), cube(0, 0, 1))
        across(values[corner(x, y, z + 1)], cube(1, 1, 0), cube(0, 1, 0), cube(0, 0, 0), cube(1, 0, 0))
    }
    lay(piece, places.map { it!! }, corners.toIntArray(), shade)
}

/** Thins the raw surface of a piece, then gives what is left its normals, colours, weights and cloth. */
private fun MeshBuilder.lay(piece: Piece, places: List<Vec3>, raw: IntArray, shade: (Vec3, Vec3) -> Double) {
    fun normal(at: Vec3) = piece.field.slope(at).let { if (it.length < 1e-6) Vec3.UP else it.unit() }
    val traits = arrayOfNulls<DoubleArray>(places.size)
    IntStream.range(0, places.size).parallel().forEach { i ->
        val at = places[i]
        val n = normal(at)
        val c = piece.colour(at, n)
        val skin = skinAt(at, piece.follows)
        val bent = carried(at, skin)
        val turned = (carried(at + n * 0.01, skin) - bent) * 0.01
        traits[i] = doubleArrayOf(at.x, at.y, at.z, n.x * FOLDS, n.y * FOLDS, n.z * FOLDS, bent.x * 0.5, bent.y * 0.5, bent.z * 0.5, turned.x, turned.y, turned.z, c.x * PAINT, c.y * PAINT, c.z * PAINT)
    }
    val kept = simplified(raw, traits.requireNoNulls(), piece.triangles)

    class Look(val normal: Vec3, val colour: Vec3, val skin: List<Pair<Int, Double>>)
    val looks = kept.distinct().parallelStream().map { i ->
        val at = places[i]
        val n = normal(at)
        i to Look(n, piece.colour(at, n) * shade(at, n), skinAt(at, piece.follows))
    }.toList().toMap()
    // A point on a seam lands in two places on the cloth and becomes two vertices.
    val made = HashMap<Triple<Int, Long, Long>, Int>()
    for (t in kept.indices step 3) {
        val (a, b, c) = (0..2).map { places[kept[t + it]] }
        val flat = piece.cut((a + b + c) * (1.0 / 3), (b - a) cross (c - a))
        val (i, j, k) = (0..2).map { corner ->
            val point = kept[t + corner]
            val (u, v) = flat(places[point])
            made.getOrPut(Triple(point, Math.round(u * 1e4), Math.round(v * 1e4))) { looks.getValue(point).let { vertex(places[point], it.normal, u, v, it.colour, it.skin) } }
        }
        triangle(piece.surface, i, j, k)
    }
}

/** How much a turned normal and a changed colour count, in metres. */
private const val FOLDS = 0.008
private const val PAINT = 0.03

/** A pose that bends everything. Where a point goes in it stands for all its weights when the surface is thinned. */
private val CROUCHED = palette(Pose().apply {
    for (side in Side.entries) {
        raiseArm(side, turnX(80.0) * turnZ(30.0 * side.sign))
        bend(forearm(side), flex = 135.0, twist = 40.0)
        bend(hand(side), flex = 40.0)
        for (digit in Digit.entries) curl(side, digit, 50.0)
        bend(thigh(side), flex = 80.0, aside = 15.0)
        bend(shin(side), flex = 130.0)
        bend(foot(side), flex = 15.0)
        bend(toe(side), flex = 30.0)
    }
    for (bone in listOf(Bone.WAIST, Bone.SPINE, Bone.CHEST, Bone.NECK, Bone.HEAD)) bend(bone, flex = 12.0, twist = 12.0)
})

private fun carried(p: Vec3, skin: List<Pair<Int, Double>>) = skin.fold(Vec3.ZERO) { sum, (joint, weight) ->
    val o = joint * JOINT_FLOATS
    fun row(r: Int) = CROUCHED[o + r] * p.x + CROUCHED[o + 4 + r] * p.y + CROUCHED[o + 8 + r] * p.z + CROUCHED[o + 12 + r]
    sum + Vec3(row(0), row(1), row(2)) * weight
}

/** Pairs of cube corners that share an edge, numbered by bits x, y, z. */
private val EDGES = (0..7).flatMap { a -> listOf(1, 2, 4).filter { a and it == 0 }.map { a to (a or it) } }

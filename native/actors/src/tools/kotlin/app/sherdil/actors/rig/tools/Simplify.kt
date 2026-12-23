package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*
import java.util.PriorityQueue
import kotlin.math.sqrt

/**
 * Removes the vertices a closed surface misses least until [triangles] are left by quadric errors over [traits] (Garland and Heckbert).
 * The traits of a vertex are its place, its normal, its place and normal in a bent pose, and its colour, all scaled to metres:
 * the normal keeps the folds, where it goes in a bent pose keeps the joints supple, its colour keeps the brows.
 * Vertices never move, so all of them stay on the sculpted skin. Returns the corners that are left.
 */
fun simplified(corners: IntArray, traits: Array<DoubleArray>, triangles: Int): IntArray {
    val size = traits.firstOrNull()?.size ?: return corners
    val faces = corners.copyOf()
    val alive = BooleanArray(faces.size / 3) { true }
    var left = alive.size
    val around = Array(traits.size) { LinkedHashSet<Int>() }
    for (i in faces.indices) around[faces[i]] += i / 3
    val errors = Array(traits.size) { Quadric(size) }
    for (t in alive.indices) {
        val flat = Quadric(size).apply { plane(traits[faces[t * 3]], traits[faces[t * 3 + 1]], traits[faces[t * 3 + 2]]) }
        for (c in 0..2) errors[faces[t * 3 + c]] += flat
    }

    fun neighbours(v: Int) = around[v].flatMapTo(HashSet()) { t -> listOf(faces[t * 3], faces[t * 3 + 1], faces[t * 3 + 2]) }.apply { remove(v) }
    val age = IntArray(traits.size)
    class Move(val from: Int, val to: Int, val cost: Double, val ages: Int)
    val queue = PriorityQueue<Move>(compareBy({ it.cost }, { it.from }, { it.to }))
    fun offer(a: Int, b: Int) {
        val toB = errors[a].at(traits[b]) + errors[b].at(traits[b])
        val toA = errors[a].at(traits[a]) + errors[b].at(traits[a])
        queue += if (toB <= toA) Move(a, b, toB, age[a] + age[b]) else Move(b, a, toA, age[a] + age[b])
    }
    for (a in traits.indices) for (b in neighbours(a)) if (a < b) offer(a, b)

    /** A face may not flip, neither here nor in the bent pose, nor turn into a needle when one corner moves. */
    fun spoils(t: Int, from: Int, to: Int): Boolean {
        fun trait(v: Int, at: Int) = traits[v].let { Vec3(it[at], it[at + 1], it[at + 2]) }
        val now = (0..2).map { faces[t * 3 + it] }
        val then = now.map { if (it == from) to else it }
        fun across(corners: List<Int>, at: Int) = corners.map { trait(it, at) }.let { (a, b, c) -> (b - a) cross (c - a) }
        for (at in listOf(PLACE, BENT)) {
            val before = across(now, at)
            val after = across(then, at)
            if ((before dot after) < 0.3 * before.length * after.length) return true
        }
        val face = across(then, PLACE)
        // The normals the corners bring along must still agree with the face, or it would be lit from the wrong side.
        fun lit(corners: List<Int>, at: Int) = (across(corners, at) dot corners.map { trait(it, at + NORMAL) }.reduce(Vec3::plus))
        if (lit(then, PLACE) < 0.5 * face.length * then.map { trait(it, NORMAL) }.reduce(Vec3::plus).length) return true
        if (lit(then, BENT) < 0 && lit(now, BENT) >= 0) return true
        val longest = (0..2).maxOf { (trait(then[it], PLACE) - trait(then[(it + 1) % 3], PLACE)).length }
        return face.length < 0.08 * longest * longest
    }

    while (left > triangles) {
        val move = queue.poll() ?: break
        val (from, to) = move.from to move.to
        if (around[from].isEmpty() || around[to].isEmpty() || age[from] + age[to] != move.ages) continue
        val shared = around[from].filter { it in around[to] }
        if (shared.size != 2) continue
        // Two neighbours in common, no more, or the surface would pinch itself.
        if (neighbours(from).count { it in neighbours(to) } != 2) continue
        val moved = around[from].filter { it !in around[to] }
        if (moved.any { spoils(it, from, to) }) continue
        for (t in shared) {
            alive[t] = false
            for (c in 0..2) around[faces[t * 3 + c]] -= t
            left--
        }
        for (t in moved) {
            for (c in 0..2) if (faces[t * 3 + c] == from) faces[t * 3 + c] = to
            around[to] += t
        }
        around[from].clear()
        errors[to] += errors[from]
        age[to] += age[from] + 1
        for (v in neighbours(to)) offer(to, v)
    }
    return alive.indices.filter { alive[it] }.flatMap { t -> (0..2).map { faces[t * 3 + it] } }.toIntArray()
}

/** Where the three numbers of each trait begin. */
private const val PLACE = 0
private const val NORMAL = 3
private const val BENT = 6

/** The squared distance to a set of planes in any number of dimensions: v·Av − 2b·v + c. A is the same across its diagonal, so only one half is kept. */
private class Quadric(private val size: Int) {
    private val a = DoubleArray(size * (size + 1) / 2)
    private val b = DoubleArray(size)
    private var c = 0.0

    operator fun plusAssign(o: Quadric) {
        for (i in a.indices) a[i] += o.a[i]
        for (i in b.indices) b[i] += o.b[i]
        c += o.c
    }

    /** The plane through three points, weighted by the area between them. */
    fun plane(p: DoubleArray, q: DoubleArray, r: DoubleArray) {
        val e = DoubleArray(size) { q[it] - p[it] }
        val f = DoubleArray(size) { r[it] - p[it] }
        val long = sqrt(dot(e, e))
        if (long < 1e-12) return
        for (i in e.indices) e[i] /= long
        val along = dot(e, f)
        for (i in f.indices) f[i] -= e[i] * along
        val tall = sqrt(dot(f, f))
        if (tall < 1e-12) return
        for (i in f.indices) f[i] /= tall
        val area = long * tall / 2
        val pe = dot(p, e)
        val pf = dot(p, f)
        var k = 0
        for (i in 0 until size) {
            for (j in 0..i) a[k++] = area * ((if (i == j) 1.0 else 0.0) - e[i] * e[j] - f[i] * f[j])
            b[i] = area * (p[i] - pe * e[i] - pf * f[i])
        }
        c = area * (dot(p, p) - pe * pe - pf * pf)
    }

    fun at(v: DoubleArray): Double {
        var sum = c
        var k = 0
        for (i in 0 until size) {
            var half = -b[i]
            for (j in 0 until i) half += a[k++] * v[j]
            sum += (2 * half + a[k++] * v[i]) * v[i]
        }
        return sum.coerceAtLeast(0.0)
    }

    private fun dot(p: DoubleArray, q: DoubleArray): Double {
        var sum = 0.0
        for (i in p.indices) sum += p[i] * q[i]
        return sum
    }
}

package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Straps, laces, rims and lugs are too thin for the sculptor's grid, so they are drawn along a line instead. What follows nothing hangs on the joint in [rigid]. */
class Trim(val surface: Surface, val follows: Follows?, val colour: Vec3, val rigid: List<Pair<Int, Double>> = RIGID)

/** Draws a line of points straighter, [times] over. Its ends stay. */
fun List<Vec3>.eased(times: Int) = (1..times).fold(this) { line, _ -> line.mapIndexed { i, p -> if (i == 0 || i == line.lastIndex) p else p * 0.5 + (line[i - 1] + line[i + 1]) * 0.25 } }

/** A flat band along [path]. Its broad side faces [out], one direction for each point. */
fun MeshBuilder.strap(trim: Trim, path: List<Vec3>, out: List<Vec3>, width: Double, thick: Double) {
    val corners = listOf(-width / 2 to 0.0, width / 2 to 0.0, width / 2 to thick, -width / 2 to thick)
    sweep(trim, path, out, corners, smooth = false)
}

/** A round cord along [path]. */
fun MeshBuilder.cord(trim: Trim, path: List<Vec3>, out: List<Vec3>, radius: Double, sides: Int = 8) =
    sweep(trim, path, out, List(sides) { i -> (2 * PI * i / sides).let { radius * cos(it) to radius * sin(it) } }, smooth = true)

/** Carries a closed outline, counted from +side toward [out], along a path and caps both ends. */
private fun MeshBuilder.sweep(trim: Trim, path: List<Vec3>, out: List<Vec3>, outline: List<Pair<Double, Double>>, smooth: Boolean) {
    val ahead = path.indices.map { (path[minOf(it + 1, path.size - 1)] - path[maxOf(it - 1, 0)]).unit() }
    val side = path.indices.map { (out[it] cross ahead[it]).unit() }
    val up = path.indices.map { ahead[it] cross side[it] }
    val run = path.indices.runningFold(0.0) { sum, i -> if (i == 0) sum else sum + (path[i] - path[i - 1]).length }.drop(1)
    val n = outline.size
    fun point(i: Int, k: Int) = path[i] + side[i] * outline[k % n].first + up[i] * outline[k % n].second
    fun corner(at: Vec3, normal: Vec3, u: Double, v: Double) = vertex(at, normal, u, v, trim.colour, trim.follows?.let { skinAt(at, it) } ?: trim.rigid)

    var around = 0.0
    for (k in 0 until n) {
        val (ax, ay) = outline[k]
        val (bx, by) = outline[(k + 1) % n]
        val long = hypot(bx - ax, by - ay)
        fun normal(i: Int, x: Double, y: Double) = (side[i] * x + up[i] * y).unit()
        val rows = path.indices.map { i ->
            val na = if (smooth) normal(i, ax, ay) else normal(i, by - ay, ax - bx)
            val nb = if (smooth) normal(i, bx, by) else na
            corner(point(i, k), na, around, run[i]) to corner(point(i, k + 1), nb, around + long, run[i])
        }
        for (i in 1 until rows.size) {
            triangle(trim.surface, rows[i - 1].first, rows[i - 1].second, rows[i].second)
            triangle(trim.surface, rows[i - 1].first, rows[i].second, rows[i].first)
        }
        around += long
    }
    for ((i, normal) in listOf(0 to -ahead[0], path.size - 1 to ahead.last())) {
        val ring = (0 until n).map { corner(point(i, it), normal, outline[it].first, outline[it].second) }
        for (k in 1 until n - 1) if (i == 0) triangle(trim.surface, ring[0], ring[k + 1], ring[k]) else triangle(trim.surface, ring[0], ring[k], ring[k + 1])
    }
}

/** A lug or a plate: a convex [outline], counter-clockwise seen against [ahead], pushed from the first point of [path] to the last. */
fun MeshBuilder.lug(trim: Trim, from: Vec3, to: Vec3, out: Vec3, outline: List<Pair<Double, Double>>) =
    sweep(trim, listOf(from, to), listOf(out, out), outline, smooth = false)

/** Slides points onto the skin of a field and [above] it, and tells which way is out there. */
fun Field.drape(points: List<Vec3>, above: Double = 0.0): Pair<List<Vec3>, List<Vec3>> {
    val laid = points.map { start ->
        var p = start
        repeat(8) {
            val slope = slope(p)
            p -= slope * ((at(p) - above) / (slope dot slope).coerceAtLeast(0.2))
        }
        p
    }
    return laid to laid.map { slope(it).unit() }
}

/** A smooth line through a few hand-placed points. */
fun through(points: List<Vec3>, steps: Int): List<Vec3> = (0 until (points.size - 1) * steps + 1).map { i ->
    val k = minOf(i / steps, points.size - 2)
    val t = i.toDouble() / steps - k
    val a = points[maxOf(k - 1, 0)]
    val b = points[k]
    val c = points[k + 1]
    val d = points[minOf(k + 2, points.size - 1)]
    b + (c - a) * (0.5 * t) + (a * 2.0 - b * 5.0 + c * 4.0 - d) * (0.5 * t * t) + (b * 3.0 - a - c * 3.0 + d) * (0.5 * t * t * t)
}

package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import java.util.stream.IntStream
import kotlin.math.abs
import kotlin.math.ceil

/** One closed garment or part, meshed between [low] and [high] with cubes of [cell] metres. */
class Piece(
    val name: String, val surface: Surface, val cell: Double, val low: Vec3, val high: Vec3,
    val follows: Follows, val colour: (Vec3, Vec3) -> Vec3, val field: Field,
)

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

    class Point(val at: Vec3, val normal: Vec3, val colour: Vec3, val skin: List<Pair<Int, Double>>)
    val points = arrayOfNulls<Point>(cubes.size)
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
        if ((at - start).length > cell) at = start
        val normal = field.slope(at).let { if (it.length < 1e-6) Vec3.UP else it.unit() }
        points[i] = Point(at, normal, piece.colour(at, normal) * shade(at, normal), skinAt(at, piece.follows))
    }

    // Cloth is laid on from the side it faces. A point on the border between two sides becomes two vertices.
    val made = IntArray(cubes.size * 3) { -1 }
    fun vertex(point: Int, axis: Int): Int {
        val key = point * 3 + axis
        if (made[key] < 0) {
            val p = points[point]!!
            val (u, v) = when (axis) {
                0 -> p.at.z to p.at.y
                1 -> p.at.x to p.at.z
                else -> p.at.x to p.at.y
            }
            made[key] = vertex(p.at, p.normal, u, v, p.colour, p.skin)
        }
        return made[key]
    }
    fun face(a: Int, b: Int, c: Int) {
        val pa = points[a]!!.at
        val n = (points[b]!!.at - pa) cross (points[c]!!.at - pa)
        val axis = (0..2).maxByOrNull { abs(n.axis(it)) }!!
        triangle(piece.surface, vertex(a, axis), vertex(b, axis), vertex(c, axis))
    }
    fun square(a: Int, b: Int, c: Int, d: Int) {
        // Cut along the shorter diagonal, which keeps thin folds from turning into saw teeth.
        fun gap(i: Int, j: Int) = (points[i]!!.at - points[j]!!.at).length
        if (gap(a, c) <= gap(b, d)) { face(a, b, c); face(a, c, d) } else { face(b, c, d); face(b, d, a) }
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
}

/** Pairs of cube corners that share an edge, numbered by bits x, y, z. */
private val EDGES = (0..7).flatMap { a -> listOf(1, 2, 4).filter { a and it == 0 }.map { a to (a or it) } }

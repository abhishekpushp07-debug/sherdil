package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** What a part is made of and its colour. */
class Finish(val surface: Surface, val colour: Vec3) {
    constructor(surface: Surface, hex: Int) : this(surface, colour(hex))
}

/** Points on the middle plane of a gun in millimetres: how far ahead of the shooting hand, how high above it, and so on. */
fun mm(vararg n: Int) = List(n.size / 2) { Vec3(0.0, n[it * 2 + 1] / 1000.0, -n[it * 2] / 1000.0) }

/** Makes hard, machined shapes that hang wholly on one joint. From afar only the shapes that make the outline are left, and those lose their bevels. */
class Smith(val near: Boolean, joint: Int = 0) {
    private val skin = listOf(joint to 1.0)
    private val mesh = MeshBuilder()

    /** Where and how the next parts are put on the gun. */
    private var place = Frame(Vec3.ZERO, Quat.IDENTITY)

    fun build() = mesh.build()

    /** Parts too small to be seen from afar. */
    fun fine(work: Smith.() -> Unit) {
        if (near) work()
    }

    fun on(frame: Frame, work: Smith.() -> Unit) {
        val before = place
        place = before * frame
        work()
        place = before
    }

    private fun corner(at: Vec3, normal: Vec3, u: Double, v: Double, finish: Finish, shade: Double = 1.0) =
        mesh.vertex(place * at, place.turn * normal, u, v, finish.colour * shade, skin)

    /**
     * A slab with the given [outline] seen from the side, [half] as thick to either side of [x], its edges broken by [edge].
     * Its edges are worn: bright on metal and a little lighter on everything else, so that a dark gun keeps its shape at dusk.
     */
    fun plate(finish: Finish, outline: List<Vec3>, half: Double, edge: Double = 1.5, x: Double = 0.0, taper: (Vec3) -> Double = { 1.0 }) {
        val points = if (area(outline) > 0) outline else outline.reversed()
        val n = points.size
        val bevel = if (near) edge / 1000 else 0.0
        val out = points.indices.map { i -> (points[(i + 1) % n] - points[i]).unit().let { Vec3(0.0, it.z, -it.y) } }
        // Neighbouring sides that meet at a flat angle share one normal, so a curve looks round.
        fun soft(i: Int, j: Int) = if (out[i] dot out[j] > 0.80) (out[i] + out[j]).unit() else out[i]
        val inner = points.indices.map { i ->
            val a = out[(i + n - 1) % n]
            points[i] - (a + out[i]) * (bevel / (1 + (a dot out[i])).coerceAtLeast(0.5))
        }
        fun side(p: Vec3) = half / 1000 * taper(p)
        fun aside(p: Vec3, by: Double) = p + Vec3(x / 1000 + by, 0.0, 0.0)
        val metal = finish.surface == Surface.METAL && near
        val worn = if (metal) 1.2 else 1.0
        val rubbed = if (metal) 2.4 else 1.5

        var run = 0.0
        for (i in 0 until n) {
            val j = (i + 1) % n
            val (p, q) = points[i] to points[j]
            val (np, nq) = soft(i, (i + n - 1) % n) to soft(i, j)
            val next = run + (q - p).length
            val wide = side(p) - bevel
            val broad = side(q) - bevel
            val ring = listOf(
                corner(aside(p, wide), np, wide, run, finish, worn), corner(aside(q, broad), nq, broad, next, finish, worn),
                corner(aside(q, -broad), nq, -broad, next, finish, worn), corner(aside(p, -wide), np, -wide, run, finish, worn),
            )
            quad(finish, ring[0], ring[3], ring[2], ring[1])
            if (bevel > 0) for (sign in listOf(1.0, -1.0)) {
                val face = Vec3(sign, 0.0, 0.0)
                val a = corner(aside(inner[i], sign * side(p)), face, p.y, -p.z, finish, rubbed)
                val b = corner(aside(inner[j], sign * side(q)), face, q.y, -q.z, finish, rubbed)
                val c = corner(aside(p, sign * wide), np, sign * wide, run, finish, rubbed)
                val d = corner(aside(q, sign * broad), nq, sign * broad, next, finish, rubbed)
                if (sign > 0) quad(finish, c, d, b, a) else quad(finish, c, a, b, d)
            }
            run = next
        }
        for (sign in listOf(1.0, -1.0)) flat(finish, inner, sign) { aside(it, sign * side(it)) }
    }

    /** Paints a flat [outline] on both sides at [half], or on one side only. For holes, grooves and pins that need no depth. */
    fun mark(finish: Finish, outline: List<Vec3>, half: Double, sides: List<Double> = listOf(1.0, -1.0)) {
        val points = if (area(outline) > 0) outline else outline.reversed()
        for (sign in sides) flat(finish, points, sign) { it + Vec3(sign * (half / 1000 + 0.0003), 0.0, 0.0) }
    }

    private fun flat(finish: Finish, points: List<Vec3>, sign: Double, lift: (Vec3) -> Vec3) {
        val at = points.map { corner(lift(it), Vec3(sign, 0.0, 0.0), it.y, -it.z, finish) }
        for ((a, b, c) in ears(points)) if (sign > 0) mesh.triangle(finish.surface, at[a], at[b], at[c]) else mesh.triangle(finish.surface, at[a], at[c], at[b])
    }

    /**
     * A turned part. Each station is a distance along [axis] from [base] and a radius, in millimetres. It begins and ends on the axis,
     * so a bore is drilled by stations that go back inside.
     */
    fun turned(finish: Finish, base: Vec3, vararg stations: Pair<Double, Double>, axis: Vec3 = Vec3.FORWARD, sides: Int = 12) {
        val round = if (near) sides else if (stations.maxOf { it.second } > 40) 8 else if (stations.maxOf { it.second } > 6) 4 else 3
        val across = (if (abs(axis.y) > 0.9) Vec3.RIGHT else Vec3.UP).let { (it - axis * (it dot axis)).unit() }
        val up = axis cross across
        // From afar a bore is a flat end.
        val shown = if (near) stations.asList() else stations.withIndex().filter { (i, s) -> i == 0 || s.first >= stations[i - 1].first }.map { it.value }.takeWhile { it.first <= stations.maxOf { s -> s.first } }
        val line = listOf(shown.first().first to 0.0) + shown + (shown.last().first to 0.0)
        for ((from, to) in line.zipWithNext()) {
            val along = to.first - from.first
            val away = to.second - from.second
            if (along == 0.0 && away == 0.0) continue
            // Inside a bore it is dark.
            val shade = if (along < 0 || to.second == 0.0 && to.first < stations.maxOf { it.first }) 0.15 else 1.0
            val rings = (0..round).map { i ->
                val angle = 2 * PI * i / round
                val radial = across * cos(angle) + up * sin(angle)
                val normal = (radial * along - axis * away).unit()
                listOf(from, to).map { (t, r) -> corner(base + axis * (t / 1000) + radial * (r / 1000), normal, angle * r / 1000, t / 1000, finish, shade) }
            }
            for ((a, b) in rings.zipWithNext()) {
                if (from.second > 0) mesh.triangle(finish.surface, a[0], b[0], b[1])
                if (to.second > 0) mesh.triangle(finish.surface, a[0], b[1], a[1])
                if (to.second == 0.0) mesh.triangle(finish.surface, a[0], b[0], b[1])
            }
        }
    }

    fun rod(finish: Finish, from: Vec3, to: Vec3, radius: Double, sides: Int = 6) =
        turned(finish, from, 0.0 to radius, (to - from).length * 1000 to radius, axis = (to - from).unit(), sides = sides)

    /** A bent strip in the middle plane, as a trigger guard is. [wide] goes from side to side. */
    fun strip(finish: Finish, path: List<Vec3>, wide: Double, thick: Double) {
        val out = path.indices.map { i -> (path[minOf(i + 1, path.size - 1)] - path[maxOf(i - 1, 0)]).unit().let { Vec3(0.0, -it.z, it.y) } }
        mesh.strap(Trim(finish.surface, null, finish.colour, skin), path.map { place * it }, out.map { place.turn * it }, wide / 1000, thick / 1000)
    }

    private fun quad(finish: Finish, a: Int, b: Int, c: Int, d: Int) {
        mesh.triangle(finish.surface, a, b, c)
        mesh.triangle(finish.surface, a, c, d)
    }
}

/** Twice the area inside an outline, positive when it runs counter-clockwise as seen from the right. */
private fun turn(a: Vec3, b: Vec3, c: Vec3) = (b - a cross (c - a)).x
private fun area(points: List<Vec3>) = points.indices.sumOf { i -> (points[i] cross points[(i + 1) % points.size]).x }

/** Cuts an outline into triangles, one corner after another. */
private fun ears(points: List<Vec3>): List<Triple<Int, Int, Int>> {
    val left = points.indices.toMutableList()
    val cut = ArrayList<Triple<Int, Int, Int>>()
    while (left.size > 3) {
        val at = left.indices.firstOrNull { i ->
            val (a, b, c) = listOf(-1, 0, 1).map { points[left[(i + it + left.size) % left.size]] }
            turn(a, b, c) > 1e-12 && left.none { k ->
                val p = points[k]
                p != a && p != b && p != c && turn(a, b, p) >= 0 && turn(b, c, p) >= 0 && turn(c, a, p) >= 0
            }
        }
        checkNotNull(at) { "The outline crosses itself near ${points[left[0]]}" }
        cut += Triple(left[(at + left.size - 1) % left.size], left[at], left[(at + 1) % left.size])
        left.removeAt(at)
    }
    return cut + Triple(left[0], left[1], left[2])
}

/** The side of a box magazine that hangs from [top], [wide] from back to front and [drop] long, and bends forward by [bend] degrees on the way. */
fun curved(top: Vec3, wide: Int, drop: Int, bend: Double, lean: Double = 0.0): List<Vec3> {
    val steps = if (bend > 25) 6 else 3
    var at = top
    val line = (0..steps).map { i ->
        val here = at to turnX(lean + bend * i / steps) * Vec3.FORWARD * (wide / 2000.0)
        at -= turnX(lean + bend * (i + 0.5) / steps) * Vec3.UP * (drop / 1000.0 / steps)
        here
    }
    return line.map { (p, half) -> p + half } + line.reversed().map { (p, half) -> p - half }
}

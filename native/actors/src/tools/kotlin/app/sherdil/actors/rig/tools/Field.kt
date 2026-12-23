package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.mix
import app.sherdil.actors.rig.smooth
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** A solid described by how far a point is from its skin: negative inside, positive outside, in metres. */
fun interface Field {
    fun at(p: Vec3): Double
}

/** Uphill, which is outward on the skin. */
fun Field.slope(p: Vec3, step: Double = 0.0008) = Vec3(
    at(Vec3(p.x + step, p.y, p.z)) - at(Vec3(p.x - step, p.y, p.z)),
    at(Vec3(p.x, p.y + step, p.z)) - at(Vec3(p.x, p.y - step, p.z)),
    at(Vec3(p.x, p.y, p.z + step)) - at(Vec3(p.x, p.y, p.z - step)),
) * (0.5 / step)

/** Joins two distances and rounds the crease over [k] metres. */
fun join(a: Double, b: Double, k: Double): Double {
    val h = max(k - abs(a - b), 0.0) / k
    return min(a, b) - h * h * k * 0.25
}

/** Takes b out of a, with a rounded lip. */
fun carve(a: Double, b: Double, k: Double) = -join(-a, b, k)

/** Keeps what lies in both, with a rounded edge. */
fun overlap(a: Double, b: Double, k: Double) = -join(-a, -b, k)

/** A straight limb that tapers from one ball to another. */
fun cone(p: Vec3, a: Vec3, b: Vec3, ra: Double, rb: Double): Double {
    val along = b - a
    val t = (((p - a) dot along) / (along dot along)).coerceIn(0.0, 1.0)
    return (p - a - along * t).length - mix(ra, rb, t)
}

fun ellipsoid(p: Vec3, centre: Vec3, radii: Vec3): Double {
    val d = p - centre
    val near = Vec3(d.x / radii.x, d.y / radii.y, d.z / radii.z).length
    val slope = Vec3(d.x / radii.x / radii.x, d.y / radii.y / radii.y, d.z / radii.z / radii.z).length
    return if (slope < 1e-9) -min(radii.x, min(radii.y, radii.z)) else near * (near - 1) / slope
}

fun box(p: Vec3, centre: Vec3, half: Vec3, round: Double): Double {
    val x = abs(p.x - centre.x) - half.x + round
    val y = abs(p.y - centre.y) - half.y + round
    val z = abs(p.z - centre.z) - half.z + round
    return Vec3(max(x, 0.0), max(y, 0.0), max(z, 0.0)).length + min(max(x, max(y, z)), 0.0) - round
}

/** One measured section of a [Limb]: at height [y] it is [halfWidth] by [halfDepth] about ([x], [z]). */
class Section(val y: Double, val halfWidth: Double, val halfDepth: Double, val x: Double = 0.0, val z: Double = 0.0)

/**
 * A trunk, sleeve or leg given by the measurements a tailor would take, joined by a smooth curve. It is closed with rounded ends.
 * With [square] at 2 every section is an ellipse. Above that it fills out toward its corners, as a chest does.
 */
class Limb(frame: Frame, vararg sections: Section, private val square: Double = 2.0) {
    private val cuts = sections.sortedBy { it.y }
    private val inverse = frame.inverse()

    fun at(p: Vec3): Double {
        val q = inverse * p
        val y = q.y.coerceIn(cuts.first().y, cuts.last().y)
        var i = 1
        while (i < cuts.size - 1 && y >= cuts[i].y) i++
        val a = cuts[max(i - 2, 0)]
        val b = cuts[i - 1]
        val c = cuts[i]
        val d = cuts[min(i + 1, cuts.size - 1)]
        val across = q.x - curve(y, a, b, c, d) { it.x }
        val deep = q.z - curve(y, a, b, c, d) { it.z }
        val wide = curve(y, a, b, c, d) { it.halfWidth }
        val thick = curve(y, a, b, c, d) { it.halfDepth }
        val x = abs(across / wide)
        val z = abs(deep / thick)
        val near = if (square == 2.0) hypot(x, z) else (x.pow(square) + z.pow(square)).pow(1 / square)
        // How fast the measure grows here turns it into metres.
        val slope = if (near < 1e-6) 0.0 else if (square == 2.0) hypot(x / wide, z / thick) / near
            else hypot((x / near).pow(square - 1) / wide, (z / near).pow(square - 1) / thick)
        val side = if (slope == 0.0) -min(wide, thick) else (near - 1) / slope
        return overlap(side, max(cuts.first().y - q.y, q.y - cuts.last().y), 0.012)
    }
}

/** A smooth curve through b and c that heads for its neighbours a and d. The stations need not be evenly spaced. */
private inline fun curve(y: Double, a: Section, b: Section, c: Section, d: Section, of: (Section) -> Double): Double {
    val span = c.y - b.y
    val t = (y - b.y) / span
    val leave = (of(c) - of(a)) / (c.y - a.y)
    val arrive = (of(d) - of(b)) / (d.y - b.y)
    val t2 = t * t
    val t3 = t2 * t
    return (2 * t3 - 3 * t2 + 1) * of(b) + (t3 - 2 * t2 + t) * span * leave + (3 * t2 - 2 * t3) * of(c) + (t3 - t2) * span * arrive
}

/** Soft random hills about one unit apart, between -1 and 1. */
fun hills(p: Vec3): Double {
    val x = floor(p.x)
    val y = floor(p.y)
    val z = floor(p.z)
    val fx = smooth(0.0, 1.0, p.x - x)
    val fy = smooth(0.0, 1.0, p.y - y)
    val fz = smooth(0.0, 1.0, p.z - z)
    fun corner(dx: Int, dy: Int, dz: Int): Double {
        var h = (x.toInt() + dx) * 73856093 xor (y.toInt() + dy) * 19349663 xor (z.toInt() + dz) * 83492791
        h = (h xor (h ushr 13)) * 1274126177
        return ((h xor (h ushr 16)) and 0xffff) / 32767.5 - 1
    }
    fun row(dy: Int, dz: Int) = mix(corner(0, dy, dz), corner(1, dy, dz), fx)
    return mix(mix(row(0, 0), row(1, 0), fy), mix(row(0, 1), row(1, 1), fy), fz)
}

fun bell(x: Double, width: Double) = exp(-(x / width) * (x / width))

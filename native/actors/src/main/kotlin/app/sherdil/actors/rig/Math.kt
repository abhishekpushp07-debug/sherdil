package app.sherdil.actors.rig

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Metres. In model space +X is the man's right, +Y up and -Z forward. In the world the axes are east, up and south. */
data class Vec3(val x: Double, val y: Double, val z: Double) {
    val length get() = sqrt(this dot this)

    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Double) = Vec3(x * s, y * s, z * s)
    operator fun unaryMinus() = Vec3(-x, -y, -z)
    infix fun dot(o: Vec3) = x * o.x + y * o.y + z * o.z
    infix fun cross(o: Vec3) = Vec3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    fun unit() = this * (1 / length)
    fun mirrored() = Vec3(-x, y, z)

    companion object {
        val ZERO = Vec3(0.0, 0.0, 0.0)
        val RIGHT = Vec3(1.0, 0.0, 0.0)
        val UP = Vec3(0.0, 1.0, 0.0)
        val FORWARD = Vec3(0.0, 0.0, -1.0)
    }
}

fun mix(a: Double, b: Double, t: Double) = a + (b - a) * t
fun mix(a: Vec3, b: Vec3, t: Double) = a + (b - a) * t

/** A unit quaternion. `a * b` turns by b first, then by a. */
data class Quat(val x: Double, val y: Double, val z: Double, val w: Double) {
    val vector get() = Vec3(x, y, z)

    operator fun times(o: Quat) = Quat(
        w * o.x + x * o.w + y * o.z - z * o.y,
        w * o.y - x * o.z + y * o.w + z * o.x,
        w * o.z + x * o.y - y * o.x + z * o.w,
        w * o.w - x * o.x - y * o.y - z * o.z,
    )

    operator fun times(v: Vec3): Vec3 {
        val tx = (y * v.z - z * v.y) * 2.0
        val ty = (z * v.x - x * v.z) * 2.0
        val tz = (x * v.y - y * v.x) * 2.0
        return Vec3(v.x + tx * w + (y * tz - z * ty), v.y + ty * w + (z * tx - x * tz), v.z + tz * w + (x * ty - y * tx))
    }

    fun inverse() = Quat(-x, -y, -z, w)
    infix fun dot(o: Quat) = x * o.x + y * o.y + z * o.z + w * o.w
    fun unit() = (1 / sqrt(this dot this)).let { Quat(x * it, y * it, z * it, w * it) }
    fun mirrored() = Quat(x, -y, -z, w)

    /** The part of this turn that spins about a unit [axis]. What is left, `this * twist.inverse()`, only swings the axis. */
    fun twistAbout(axis: Vec3): Quat {
        val along = x * axis.x + y * axis.y + z * axis.z
        if (along * along + w * w < 1e-12) return IDENTITY
        return Quat(axis.x * along, axis.y * along, axis.z * along, w).unit()
    }

    /** The turn as an axis scaled by its angle in radians, always the short way round. */
    fun toRotationVector(): Vec3 {
        val sine = sqrt(x * x + y * y + z * z)
        val by = if (sine < 1e-9) 2.0 else 2 * atan2(sine, abs(w)) / sine
        return if (w < 0) Vec3(-x * by, -y * by, -z * by) else Vec3(x * by, y * by, z * by)
    }

    /** The angle between two attitudes, in degrees. */
    fun degreesTo(o: Quat) = Math.toDegrees((inverse() * o).toRotationVector().length)

    companion object {
        val IDENTITY = Quat(0.0, 0.0, 0.0, 1.0)

        fun about(axis: Vec3, radians: Double) = (axis.unit() * sin(radians / 2)).let { Quat(it.x, it.y, it.z, cos(radians / 2)) }

        fun ofRotationVector(v: Vec3) = v.length.let { if (it < 1e-9) IDENTITY else about(v, it) }

        /** The shortest turn from one unit direction to another. */
        fun arc(from: Vec3, to: Vec3): Quat {
            val w = 1 + (from dot to)
            if (w < 1e-9) return about(if (abs(from.x) < 0.9) from cross Vec3.RIGHT else from cross Vec3.UP, PI)
            return Quat(from.y * to.z - from.z * to.y, from.z * to.x - from.x * to.z, from.x * to.y - from.y * to.x, w).unit()
        }

        /** The turn that takes the first pair of directions to the second. Each second direction only fixes the roll. */
        fun aligning(from: Vec3, fromSide: Vec3, to: Vec3, toSide: Vec3) = facing(to, toSide) * facing(from, fromSide).inverse()

        /** The attitude whose +Y is [up] and whose +Z leans as far toward [back] as it can. */
        private fun facing(up: Vec3, back: Vec3): Quat {
            val y = up.unit()
            val x = (y cross back).unit()
            return ofAxes(x, y, x cross y)
        }

        fun ofAxes(x: Vec3, y: Vec3, z: Vec3): Quat {
            val trace = x.x + y.y + z.z
            return when {
                trace > 0 -> Quat(y.z - z.y, z.x - x.z, x.y - y.x, 1 + trace)
                x.x > y.y && x.x > z.z -> Quat(1 + x.x - y.y - z.z, x.y + y.x, x.z + z.x, y.z - z.y)
                y.y > z.z -> Quat(x.y + y.x, 1 - x.x + y.y - z.z, y.z + z.y, z.x - x.z)
                else -> Quat(x.z + z.x, y.z + z.y, 1 - x.x - y.y + z.z, x.y - y.x)
            }.unit()
        }
    }
}

/** Turns in degrees for writing poses. About X, a hanging arm or leg swings forward. */
fun turnX(degrees: Double) = (degrees * PI / 360).let { Quat(sin(it), 0.0, 0.0, cos(it)) }
/** About Y, the front of the body turns to its left. */
fun turnY(degrees: Double) = (degrees * PI / 360).let { Quat(0.0, sin(it), 0.0, cos(it)) }
/** About Z, a hanging arm or leg swings toward the man's right. */
fun turnZ(degrees: Double) = (degrees * PI / 360).let { Quat(0.0, 0.0, sin(it), cos(it)) }

/** The short way from one attitude to another. */
fun slerp(a: Quat, b: Quat, t: Double): Quat {
    if (t == 0.0) return a
    if (t == 1.0) return b
    val cosine = a dot b
    val sign = if (cosine < 0) -1.0 else 1.0
    val angle = acos(abs(cosine).coerceAtMost(1.0))
    val p = if (angle < 1e-6) 1 - t else sin((1 - t) * angle) / sin(angle)
    val q = if (angle < 1e-6) t else sin(t * angle) / sin(angle)
    return Quat(p * a.x + sign * q * b.x, p * a.y + sign * q * b.y, p * a.z + sign * q * b.z, p * a.w + sign * q * b.w).unit()
}

/** A place and an attitude. `a * b` reads b in the space of a. */
data class Frame(val at: Vec3, val turn: Quat = Quat.IDENTITY) {
    operator fun times(point: Vec3) = at + turn * point
    operator fun times(o: Frame) = Frame(this * o.at, turn * o.turn)
    fun inverse() = turn.inverse().let { Frame(it * -at, it) }
    fun mirrored() = Frame(at.mirrored(), turn.mirrored())
}

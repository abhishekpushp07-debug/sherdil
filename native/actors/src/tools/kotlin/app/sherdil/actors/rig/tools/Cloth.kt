package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*
import kotlin.math.IEEErem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/** Angle round a limb: 0 in front, a quarter turn outward on the right side, half a turn behind. */
fun around(local: Vec3) = atan2(local.x, -local.z)

/** The short way round. */
fun turned(angle: Double) = angle.IEEErem(2 * PI)

/**
 * A handful of creases, each starting somewhere near [middle], running aslant round the limb and dying out.
 * [along] is measured down the limb. A crease is a soft ridge with a hollow under it.
 */
class Creases(
    seed: Int, count: Int, along: ClosedRange<Double>, middle: Double, spread: Double,
    private val lean: ClosedRange<Double>, width: ClosedRange<Double>, tall: ClosedRange<Double>, reach: ClosedRange<Double> = 0.6..1.4,
) {
    private class Crease(val along: Double, val around: Double, val lean: Double, val bow: Double, val reach: Double, val width: Double, val tall: Double)

    private val creases = Random(seed).run {
        fun within(range: ClosedRange<Double>) = nextDouble(range.start, range.endInclusive)
        List(count) { i ->
            // Spread down the limb with a little disorder, so no two gaps are alike and none is bare.
            val step = (along.endInclusive - along.start) / count
            Crease(along.start + step * (i + nextDouble(-0.2, 1.2)), middle + nextDouble(-spread, spread), within(lean), nextDouble(-0.012, 0.012), within(reach), within(width), within(tall))
        }
    }

    fun at(down: Double, angle: Double): Double {
        var sum = 0.0
        for (c in creases) {
            val turn = turned(angle - c.around)
            val fade = 1 - (turn / c.reach) * (turn / c.reach)
            if (fade <= 0) continue
            val off = (down - c.along - c.lean * turn - c.bow * turn * turn) / c.width
            if (abs(off) < 3.5) sum += c.tall * fade * fade * (bell(off, 1.0) - 0.5 * bell(off - 1.5, 0.9))
        }
        return sum
    }
}

/** How cloth lies over a body at rest: broad and shallow. */
fun lie(p: Vec3) = 0.0030 * hills(Vec3(p.x / 0.085, p.y / 0.12, p.z / 0.085)) + 0.0012 * hills(Vec3(p.x / 0.03, p.y / 0.05, p.z / 0.03) + Vec3(7.0, 3.0, 1.0))

/** Distance to a rounded rectangle on a sheet of cloth. */
fun panel(u: Double, v: Double, halfWidth: Double, halfHeight: Double, round: Double = 0.010): Double {
    val x = abs(u) - halfWidth + round
    val y = abs(v) - halfHeight + round
    return hypot(max(x, 0.0), max(y, 0.0)) + min(max(x, y), 0.0) - round
}

/** A panel sewn on: [tall] inside its edge, with the edge drawn in by the stitching. */
fun sewn(distance: Double, tall: Double) = tall * smooth(0.004, -0.004, distance) - 0.0014 * bell(distance - 0.004, 0.005)

/** Leaves the colour of the material as it is. Vertex colours only tint it. */
val LIGHT = Vec3(1.0, 1.0, 1.0)

fun plain(hex: Int, uneven: Double = 0.10): (Vec3, Vec3) -> Vec3 = colour(hex).let { c -> { p, _ -> c * (1 + uneven * hills(p * 30.0)) } }

/** The dark line of a seam. */
fun stitched(distance: Double) = 1 - 0.35 * bell(distance, 0.004)

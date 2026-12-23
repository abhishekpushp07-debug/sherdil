package app.sherdil.actors.walk

import app.sherdil.rules.Gait
import app.sherdil.rules.Stance
import kotlin.math.PI

/** How a gait looks. Lengths are in metres and angles in radians. */
internal data class Stride(
    /** How long a foot stays down, in steps. Above 1 both feet share the weight for a while, below 1 he flies between steps. */
    val stand: Double,
    /** Where a foot lands: ahead of the hips and to its own side. */
    val ahead: Double,
    val width: Double,
    val hips: Double,
    /** The hips rise and fall once a step. These are the parts in time with the landing and a quarter step later. */
    val bob: Double,
    val bobLate: Double,
    /** How far the hips move over the foot that carries. */
    val sway: Double,
    val lift: Double,
    val heelStrike: Double,
    val toeOff: Double,
    val lean: Double,
    val arms: Double,
    val elbow: Double,
) {
    fun toward(o: Stride, share: Double): Stride {
        fun mix(from: Double, to: Double) = from + (to - from) * share
        return Stride(
            mix(stand, o.stand), mix(ahead, o.ahead), mix(width, o.width), mix(hips, o.hips), mix(bob, o.bob), mix(bobLate, o.bobLate),
            mix(sway, o.sway), mix(lift, o.lift), mix(heelStrike, o.heelStrike), mix(toeOff, o.toeOff),
            mix(lean, o.lean), mix(arms, o.arms), mix(elbow, o.elbow),
        )
    }
}

/** One row of the table below. [highest] is the share of a step at which the hips are highest. */
internal fun stride(
    stand: Double, ahead: Double, width: Double, hips: Double, bob: Double, highest: Double, sway: Double, lift: Double,
    heelStrike: Double, toeOff: Double, lean: Double, arms: Double, elbow: Double,
) = Stride(
    stand, ahead, width, hips, bob * StrictMath.cos(2 * PI * highest), bob * StrictMath.sin(2 * PI * highest), sway, lift,
    heelStrike, toeOff, lean, arms, elbow,
)

// Walking is highest over the standing leg. Running is highest in flight.
private val STILL = stride(1.12, 0.0, 0.12, 0.918, 0.000, 0.56, 0.000, 0.05, 0.00, -0.30, 0.03, 0.30, 0.30)
private val WALK = stride(1.12, 0.285, 0.075, 0.922, 0.009, 0.56, 0.018, 0.045, 0.32, -1.10, 0.06, 0.60, 0.40)
private val RUN = stride(0.66, 0.24, 0.06, 0.868, 0.028, 0.83, 0.012, 0.17, 0.14, -1.15, 0.16, 0.85, 1.35)
private val SPRINT = stride(0.50, 0.24, 0.05, 0.865, 0.026, 0.75, 0.010, 0.26, 0.10, -1.25, 0.26, 1.05, 1.45)
private val CROUCH_STILL = STILL.copy(hips = 0.58, lean = 0.0, width = 0.14)
private val CROUCH = stride(1.20, 0.27, 0.11, 0.600, 0.008, 0.60, 0.030, 0.07, 0.15, -0.90, 0.00, 0.35, 0.90)

internal fun strideOf(stance: Stance, gait: Gait) = when (stance) {
    Stance.STAND -> when (gait) {
        Gait.STILL -> STILL
        Gait.WALK -> WALK
        Gait.RUN -> RUN
        Gait.SPRINT -> SPRINT
    }
    // Lying down gets its own movement later. Until then he stays low.
    Stance.CROUCH, Stance.PRONE -> if (gait == Gait.STILL) CROUCH_STILL else CROUCH
}

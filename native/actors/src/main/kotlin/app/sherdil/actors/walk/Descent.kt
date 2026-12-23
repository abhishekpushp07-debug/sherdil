package app.sherdil.actors.walk

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.turnY
import app.sherdil.actors.rig.turnZ

/** Joint heights over the ground when knee, elbow and flat hand rest on it. */
private const val KNEE = 0.08
private const val ELBOW = 0.05
private const val WRIST = 0.035
private val SHIN = Bone.FOOT_R.offset.length

/** He looks this many degrees below level. */
private const val GAZE = 5.0

// Everything here is written for the right side, in the axes of the model, from the place his hips lie over in the end.

private fun Vec3.on(side: Side) = if (side == Side.RIGHT) this else mirrored()
private fun Quat.on(side: Side) = if (side == Side.RIGHT) this else mirrored()
private fun LowLeg.on(side: Side) = copy(print = print.on(side), turn = turn.on(side), knee = knee.on(side))
private fun LowArm.on(side: Side) = copy(wrist = wrist.on(side), hand = hand.on(side), elbow = elbow.on(side))

private val KNEEL_AT = Vec3(0.235, KNEE, 0.35)

/** A leg whose shin goes back from the planted knee along [way]. */
private fun kneeling(way: Vec3, turn: Quat, heelUp: Double, toeHeld: Double) =
    LowLeg(Vec3.ZERO, turn, heelUp, KNEEL_AT, toeHeld, 1.0).ankleAt(KNEEL_AT + way.unit() * SHIN)

/** The knee is down and the toes are tucked under. */
private val KNEELING = kneeling(Vec3(0.05, 0.108, 0.4), turnY(7.0), 65.0, 1.0)

/** The boot has stepped back onto its toes and the knee is still up. */
private val STEPPED = KNEELING.copy(heelUp = 58.0, kneeHeld = 0.0)

/** The leg lies on the ground with the toes out. */
private val LYING = kneeling(Vec3(0.11, 0.042, 0.4), turnZ(60.0) * turnY(-12.0), LAID, 0.0)

/** The boot lifts and turns out before it lies down. */
private val TURNING = kneeling(Vec3(0.08, 0.12, 0.4), turnZ(30.0) * turnY(-2.0), 105.0, 0.0)

private val PALM_AT = Vec3(0.13, WRIST, -0.72)

/** The palm carries and the elbow is still up. */
private val ON_PALM = LowArm(PALM_AT, turnY(20.0) * Quat.ofAxes(Vec3.UP, -Vec3.FORWARD, Vec3.RIGHT), Vec3(0.34, 0.25, -0.50), 1.0, 0.0)
private val ON_ELBOW = ON_PALM.copy(elbow = PALM_AT + Vec3(0.12, ELBOW - WRIST, 0.22).unit() * Bone.HAND_R.offset.length, elbowHeld = 1.0)

/** The hands on their way down. */
private val REACHING = LowArm(Vec3(0.20, 0.42, -0.42), turnY(10.0) * turnX(50.0), Vec3(0.36, 0.45, -0.15), 0.0, 0.0)

/** A boot in the air on its way back. */
private fun swinging(ankle: Vec3, heelUp: Double, knee: Vec3) = LowLeg(Vec3.ZERO, turnY(3.0), heelUp, knee, 0.0, 0.0).ankleAt(ankle)

private val FIRST_SWING = swinging(Vec3(0.17, 0.24, 0.42), 40.0, Vec3(0.21, 0.25, 0.02))
private val LIFTED = swinging(Vec3(0.15, 0.26, 0.17), 45.0, Vec3(0.19, 0.28, -0.15))
private val SECOND_SWING = swinging(Vec3(0.17, 0.27, 0.36), 70.0, Vec3(0.19, 0.13, -0.03))

/** The first boot has gone back. */
internal const val KNEELS = 4.0

/** Until then one boot stands where it stood. */
internal const val STANDS = 6.0

/** The way down takes so many ticks. */
internal const val DOWN = 18.0

/**
 * What he does between [top], on his boots, and his belly, and when. The [first] boot goes back, then its knee, the hands, the other knee
 * and the elbows take his weight, and he lies down.
 */
internal fun descent(top: Low, first: Side): List<Pair<Double, Low>> {
    val second = first.other
    val standing = top.legs.getValue(second).on(second).let {
        // One who comes running first puts down the boot he will lean on.
        if (held(it.toeHeld)) it.flat() else LowLeg(Vec3(0.12, 0.0, -0.05), turnY(-7.0), 0.0, Vec3(0.14, 0.45, -0.30), 1.0, 0.0)
    }

    fun low(z: Double, y: Double, bow: Double, flex: Double, leading: LowLeg, following: LowLeg, arm: LowArm): Low {
        val up = ((GAZE - bow - flex) / 2).coerceIn(-29.0, 29.0)
        return Low(
            Vec3.ZERO, 0.0, Frame(Vec3(0.0, y, z), turnX(-bow)), turnX(-flex / 3), turnX(-up),
            mapOf(first to leading.on(first), second to following.on(second)), Side.entries.associateWith { arm.on(it) },
        )
    }
    return listOf(
        0.0 to top,
        2.0 to low(0.20, 0.54, 38.0, 28.0, FIRST_SWING, standing, REACHING.copy(wrist = Vec3(0.24, 0.45, -0.20))),
        KNEELS to low(0.23, 0.52, 35.0, 38.0, STEPPED, standing, REACHING.copy(wrist = Vec3(0.22, 0.42, -0.30))),
        STANDS to low(0.25, 0.485, 28.0, 56.0, KNEELING, standing, REACHING.copy(wrist = Vec3(0.20, 0.32, -0.42))),
        7.5 to low(0.20, 0.465, 58.0, 45.0, KNEELING, LIFTED, REACHING.copy(wrist = Vec3(0.17, 0.17, -0.59))),
        9.0 to low(0.13, 0.425, 97.0, 5.0, KNEELING, SECOND_SWING, ON_PALM),
        11.0 to low(0.10, 0.407, 97.0, 0.0, KNEELING, STEPPED, ON_PALM),
        12.5 to low(0.05, 0.372, 97.0, -4.0, KNEELING, KNEELING, ON_PALM),
        13.8 to low(0.01, 0.325, 98.0, -14.0, KNEELING, KNEELING, ON_PALM.copy(elbow = ON_ELBOW.elbow + Vec3(0.02, 0.07, 0.0))),
        15.0 to low(-0.03, 0.27, 92.0, -24.0, KNEELING, KNEELING, ON_ELBOW),
        16.5 to low(-0.06, 0.20, 91.0, -34.0, TURNING, TURNING, ON_ELBOW),
        DOWN to low(-0.07, 0.148, 90.0, -40.0, LYING, LYING, ON_ELBOW),
    )
}

internal val Side.other get() = if (this == Side.RIGHT) Side.LEFT else Side.RIGHT

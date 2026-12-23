package app.sherdil.actors.walk

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.mix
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

/** A hand that lies with the palm down. */
private val FLAT = Quat.ofAxes(Vec3.UP, -Vec3.FORWARD, Vec3.RIGHT)

private val KNEEL_AT = Vec3(0.20, KNEE, 0.35)

/** A leg whose shin goes back from the planted knee along [way]. */
private fun kneeling(way: Vec3, turn: Quat, heelUp: Double, toeHeld: Double) =
    LowLeg(Vec3.ZERO, turn, heelUp, KNEEL_AT, toeHeld, 1.0).ankleAt(KNEEL_AT + way.unit() * SHIN)

/** The knee is down and the toes are tucked under. */
private val KNEELING = kneeling(Vec3(0.05, 0.108, 0.4), turnZ(6.0) * turnY(7.0), 65.0, 1.0)

/** The boot has stepped back onto its toes and the knee is still up. */
private val STEPPED = KNEELING.copy(heelUp = 58.0, kneeHeld = 0.0)

/** The leg lies on the ground with the toes out. */
private val LYING = kneeling(Vec3(0.11, 0.052, 0.4), turnZ(20.0) * turnY(-12.0), LAID, 0.0)

/** The boot lifts and turns out before it lies down. */
private val TURNING = kneeling(Vec3(0.08, 0.12, 0.4), turnZ(30.0) * turnY(-2.0), 105.0, 0.0)

/** First each palm comes down a little ahead of its shoulder. Then that arm goes on to where he lies on it, the palm first. */
private val NEAR_PALM = LowArm(Vec3(0.20, WRIST, -0.27), turnY(10.0) * FLAT, Vec3(0.36, 0.30, -0.12), 1.0, 0.0)
private val FAR_PALM = LowArm(Vec3(0.19, WRIST, -0.87), turnY(30.0) * FLAT, Vec3(0.38, 0.22, -0.60), 1.0, 0.0)
private val ON_ELBOW = FAR_PALM.copy(elbow = FAR_PALM.wrist + Vec3(0.15, ELBOW - WRIST, 0.20).unit() * Bone.HAND_R.offset.length, elbowHeld = 1.0)

/** The hands on their way. */
private fun reaching(wrist: Vec3, elbow: Vec3) = LowArm(wrist, turnY(10.0) * turnX(50.0), elbow, 0.0, 0.0)
private val HANGING = reaching(Vec3(0.24, 0.50, 0.02), Vec3(0.32, 0.64, 0.22))
private val REACHING = reaching(Vec3(0.21, 0.32, -0.20), Vec3(0.34, 0.48, -0.04))
private val STEPPING = reaching(Vec3(0.22, 0.13, -0.58), Vec3(0.38, 0.27, -0.36))

/** A boot in the air on its way back. */
private fun swinging(ankle: Vec3, heelUp: Double, knee: Vec3) = LowLeg(Vec3.ZERO, turnY(3.0), heelUp, knee, 0.0, 0.0).ankleAt(ankle)

private val FIRST_SWING = swinging(Vec3(0.17, 0.24, 0.42), 40.0, Vec3(0.21, 0.25, 0.02))
private val LIFTED = swinging(Vec3(0.17, 0.20, 0.20), 40.0, Vec3(0.27, 0.32, -0.02))
private val SECOND_SWING = swinging(Vec3(0.17, 0.27, 0.50), 60.0, Vec3(0.15, 0.115, 0.17))

/** The first boot has gone back. */
internal const val KNEELS = 2.0

/** Until then one boot stands where it stood. */
internal const val STANDS = 3.6

/** The way down takes so many ticks. */
internal const val DOWN = 18.0

/**
 * What he does between [top], on his boots, and his belly, and when. The [first] boot goes back and its knee takes his weight, then the other one.
 * He leans onto his hands and then his elbows, and lies down.
 */
internal fun descent(top: Low, first: Side): List<Pair<Double, Low>> {
    val second = first.other
    val standing = top.legs.getValue(second).on(second).let {
        // One who comes running first puts down the boot he will lean on.
        if (held(it.toeHeld)) it.flat() else LowLeg(Vec3(0.12, 0.0, -0.03), turnY(-7.0), 0.0, Vec3(0.14, 0.45, -0.28), 1.0, 0.0)
    }

    fun low(z: Double, y: Double, bow: Double, flex: Double, leading: LowLeg, following: LowLeg, near: LowArm, far: LowArm = near): Low {
        val up = ((GAZE - bow - flex) / 2).coerceIn(-29.0, 29.0)
        return Low(
            Vec3.ZERO, 0.0, Frame(Vec3(0.0, y, z), turnX(-bow)), turnX(-flex / 3), turnX(-up),
            mapOf(first to leading.on(first), second to following.on(second)), mapOf(first to near.on(first), second to far.on(second)),
        )
    }
    // A standing man still has further to fall, and he is more upright on his first knee.
    val tall = tallness(top)
    val between = HANGING.copy(wrist = Vec3(0.22, 0.44, -0.06), elbow = Vec3(0.33, 0.57, 0.10))
    val sinking = low(0.14, 0.555 + 0.225 * tall, 34.0 - 10 * tall, 28.0 - 6 * tall, FIRST_SWING, standing, HANGING)
    return listOf(
        0.0 to top,
        1.0 to sinking,
        KNEELS to low(0.19, 0.52 + 0.08 * tall, 36.0 - 14 * tall, 32.0 - 10 * tall, STEPPED, standing, HANGING),
        3.0 to low(0.26, 0.466, 36.0 - 14 * tall, 38.0 - 12 * tall, KNEELING, standing, HANGING),
        STANDS to low(0.30, 0.476, 38.0 - 10 * tall, 38.0 - 6 * tall, KNEELING, standing, HANGING),
        4.4 to low(0.35, 0.480, 42.0, 35.0, KNEELING, LIFTED, between),
        5.2 to low(0.38, 0.479, 48.0, 30.0, KNEELING, SECOND_SWING, REACHING.copy(wrist = Vec3(0.21, 0.36, -0.14))),
        6.0 to low(0.38, 0.479, 54.0, 22.0, KNEELING, KNEELING, REACHING),
        7.6 to low(0.33, 0.480, 84.0, -4.0, KNEELING, KNEELING, NEAR_PALM, REACHING.copy(wrist = Vec3(0.20, 0.14, -0.26))),
        8.4 to low(0.31, 0.478, 90.0, -12.0, KNEELING, KNEELING, NEAR_PALM),
        9.2 to low(0.25, 0.467, 93.0, -16.0, KNEELING, KNEELING, NEAR_PALM),
        10.0 to low(0.17, 0.439, 95.0, -18.0, KNEELING, KNEELING, STEPPING, NEAR_PALM),
        11.0 to low(0.06, 0.361, 95.0, -20.0, KNEELING, KNEELING, FAR_PALM, NEAR_PALM),
        11.8 to low(0.01, 0.302, 96.0, -18.0, KNEELING, KNEELING, FAR_PALM.copy(elbow = ON_ELBOW.elbow + Vec3(0.02, 0.06, 0.0)), STEPPING),
        12.8 to low(-0.02, 0.246, 98.0, -17.0, KNEELING, KNEELING, ON_ELBOW, FAR_PALM.copy(elbow = ON_ELBOW.elbow + Vec3(0.02, 0.06, 0.0))),
        13.6 to low(-0.035, 0.205, 96.0, -20.0, KNEELING, KNEELING, ON_ELBOW),
        15.0 to low(-0.045, 0.17, 95.0, -21.0, TURNING, TURNING, ON_ELBOW),
        16.5 to low(-0.050, 0.15, 94.0, -21.0, LYING, LYING, ON_ELBOW),
        DOWN to low(-0.050, 0.148, 94.0, -21.0, LYING, LYING, ON_ELBOW),
    ).toMutableList().apply {
        // The boot that carries a running man stays until the other one has landed.
        if (held(top.legs.getValue(first).toeHeld) && !held(top.legs.getValue(second).toeHeld)) {
            val sunk = low(top) { of -> mix(of(top), of(sinking), 0.3) }
            add(1, 0.5 to Low(sunk.root, sunk.axis, sunk.hips, sunk.back, sunk.neck, mapOf(first to top.legs.getValue(first), second to standing.on(second)), sunk.arms))
        }
    }
}

/** 0 for a man who starts from a crouch, 1 for one who stands. */
internal fun tallness(top: Low) = ((top.hips.at.y - 0.6) / 0.35).coerceIn(0.0, 1.0)

internal val Side.other get() = if (this == Side.RIGHT) Side.LEFT else Side.RIGHT

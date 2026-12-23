package app.sherdil.actors.walk

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.mix
import app.sherdil.actors.rig.slerp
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

/** A foot of which the toes point along [ahead] and the inner edge lies on the ground, turned by [roll] degrees about them. */
private fun onItsSide(ahead: Vec3, roll: Double): Quat {
    val toes = ahead.unit()
    val outer = (Vec3.UP - toes * toes.y).unit()
    return Quat.about(toes, Math.toRadians(roll)) * Quat.ofAxes(outer, -toes cross outer, -toes)
}

/** The foot of the kneeling man points down. It falls over to the side, and in the end points back as well, as far out as hip and ankle turn. */
private val DOWNWARD = turnZ(6.0) * turnY(7.0) * turnX(-65.0)
private val SIDEWAYS = onItsSide(Vec3(0.9, -0.36, -0.15), 14.0)
private val OUTWARD = onItsSide(Vec3(0.75, -0.22, 0.62), -22.6)

private fun fallen(way: Vec3, foot: Quat, heelUp: Double) = kneeling(way, foot * turnX(heelUp), heelUp, 0.0)

/** The knee is down and the toes are tucked under. */
private val KNEELING = kneeling(Vec3(0.05, 0.108, 0.4), DOWNWARD * turnX(65.0), 65.0, 1.0)

/** From there to the leg that lies on the ground. The shin swings in a little, for only so the hip can turn the foot out, and the boot always just touches the ground. */
private val FALLING = listOf(
    KNEELING,
    fallen(Vec3(-0.004, 0.095, 0.4), slerp(DOWNWARD, SIDEWAYS, 0.5), 70.0),
    fallen(Vec3(-0.025, 0.053, 0.4), SIDEWAYS, 83.0),
    fallen(Vec3(-0.014, 0.035, 0.4), slerp(SIDEWAYS, OUTWARD, 0.5), 106.0),
    fallen(Vec3(0.03, -0.02, 0.4), OUTWARD, LAID),
)
private val LYING = FALLING.last()

/** The knee is just off the ground and goes back a little further. */
private val STEPS_AGAIN = KNEELING.copy(print = KNEELING.print + Vec3(0.0, 0.05, 0.0), knee = KNEELING.knee + Vec3(0.0, 0.05, 0.0), toeHeld = 0.0, kneeHeld = 0.0)

/** The boot has stepped back onto its toes and the knee is still up. */
private val STEPPED = KNEELING.copy(heelUp = 58.0, kneeHeld = 0.0)

/** First each palm comes down a little ahead of its shoulder. Then that arm goes on to where he lies on it, the palm first. */
private val NEAR_PALM = LowArm(Vec3(0.20, WRIST, -0.36), turnY(10.0) * FLAT, Vec3(0.38, 0.27, -0.18), 1.0, 0.0)
private val FAR_PALM = LowArm(Vec3(0.21, WRIST, -0.905), turnY(30.0) * FLAT, Vec3(0.40, 0.22, -0.65), 1.0, 0.0)
private val ON_ELBOW = FAR_PALM.copy(elbow = FAR_PALM.wrist + Vec3(0.15, ELBOW - WRIST, 0.20).unit() * Bone.HAND_R.offset.length, elbowHeld = 1.0)

/** Before a wall the elbow stays further back and the forearm lies across, up to that share. */
private fun LowArm.turnedIn(share: Double): LowArm {
    val forearm = slerp(Quat.IDENTITY, turnY(24.0), share)
    val closer = Vec3(0.0, 0.0, 0.08 * share)
    val at = ON_ELBOW.elbow
    return copy(wrist = at + closer + forearm * (wrist - at), hand = forearm * hand, elbow = at + closer + forearm * (elbow - at))
}

/** The hands on their way. */
private fun reaching(wrist: Vec3, elbow: Vec3) = LowArm(wrist, turnY(10.0) * turnX(50.0), elbow, 0.0, 0.0)
private val HANGING = reaching(Vec3(0.24, 0.50, 0.02), Vec3(0.32, 0.64, 0.22))
private val REACHING = reaching(Vec3(0.21, 0.30, -0.26), Vec3(0.35, 0.46, -0.08))
private val STEPPING = reaching(Vec3(0.24, 0.13, -0.61), Vec3(0.39, 0.21, -0.46))

/** A boot in the air on its way back. */
private fun swinging(ankle: Vec3, heelUp: Double, knee: Vec3) = LowLeg(Vec3.ZERO, turnY(3.0), heelUp, knee, 0.0, 0.0).ankleAt(ankle)

private val FIRST_SWING = swinging(Vec3(0.17, 0.22, 0.36), 38.0, Vec3(0.21, 0.25, 0.02))
private val LIFTED = swinging(Vec3(0.16, 0.20, 0.20), 35.0, Vec3(0.20, 0.31, -0.02))
private val SECOND_SWING = swinging(Vec3(0.17, 0.25, 0.535), 60.0, Vec3(0.15, 0.115, 0.17))

/** The first boot has gone back. */
internal const val KNEELS = 2.4

/** Until then one boot stands where it stood. */
internal const val STANDS = 3.45

/** Before a wall both knees are down by then, */
internal const val BOTH_KNEEL = 7.7

/** and he has walked back on his knees by then. */
internal const val CRAWLS = 9.7

/** The way down takes so many ticks. */
internal const val DOWN = 18.0

/**
 * What he does between [top], on his boots, and his belly, and when. The [first] boot goes back and its knee takes his weight, then the other one.
 * He leans onto his hands and then his elbows, and lies down.
 */
internal fun descent(top: Low, first: Side, room: Room): List<Pair<Double, Low>> {
    val second = first.other
    val standing = top.legs.getValue(second).on(second).let {
        // One who comes running first puts down the boot he will lean on.
        if (held(it.toeHeld)) it.flat() else LowLeg(Vec3(0.12, 0.0, -0.03), turnY(-7.0), 0.0, Vec3(0.14, 0.45, -0.28), 1.0, 0.0)
    }

    /** On one knee he brings his hips [over] it. */
    fun low(z: Double, y: Double, bow: Double, flex: Double, leading: LowLeg, following: LowLeg, near: LowArm, far: LowArm = near, over: Double = 0.0): Low {
        val up = ((GAZE - bow - flex) / 2).coerceIn(-29.0, 29.0)
        return Low(
            Vec3.ZERO, 0.0, Frame(Vec3(over * first.sign, y, z), turnX(-bow)), turnX(-flex / 3), turnX(-up),
            mapOf(first to leading.on(first), second to following.on(second)), mapOf(first to near.on(first), second to far.on(second)),
        )
    }
    val far = FAR_PALM.turnedIn(room.armsIn)
    val lying = ON_ELBOW.turnedIn(room.armsIn)
    // A standing man still has further to fall, and he is more upright on his first knee.
    val tall = tallness(top)
    // Behind his cover he stays lower on it and bows further.
    val tuck = ((0.56 - top.hips.at.y) / 0.195).coerceIn(0.0, 1.0)
    // Close to a wall his hips stay back, so that his helmet does.
    val sits = mix(0.025 * (1 - tall), 0.13, tuck) * room.tight
    // With his elbows further back his chest stays higher.
    val props = 5 * room.armsIn
    val between = HANGING.copy(wrist = Vec3(0.22, 0.44, -0.06), elbow = Vec3(0.33, 0.57, 0.10))
    // His hands go down with his hips.
    fun hanging(hips: Double) = Vec3(0.0, hips - 0.5, 0.0).let { HANGING.copy(wrist = HANGING.wrist + it, elbow = HANGING.elbow + it) }
    val sinking = low(0.14 + sits, 0.555 + 0.275 * tall - 0.11 * tuck, 30.0 - 10 * tall + 2 * tuck, 34.0 - 12 * tall + 26 * tuck, FIRST_SWING, standing, hanging(0.555 + 0.275 * tall - 0.11 * tuck))
        // The arms of a sprinting man need longer.
        .let { Low(it.root, it.axis, it.hips, it.back, it.neck, it.legs, low(top) { of -> mix(of(top), of(it), 0.6) }.arms) }
    return listOf(
        0.0 to top,
        1.2 to sinking,
        KNEELS to low(0.19 + sits, 0.52 + 0.06 * tall - 0.08 * tuck, 26.0 - 6 * tall + 7 * tuck - 90 * sits, 44.0 - 20 * tall + 14 * tuck + 90 * sits, STEPPED.copy(heelUp = 58.0 + 9 * tuck), standing, hanging(0.52 + 0.06 * tall - 0.08 * tuck)),
        3.15 to low(0.26 + sits, 0.466 - 0.025 * tuck, 24.0 - 6 * tall + 13 * tuck - 90 * sits, 50.0 - 22 * tall + 19 * tuck + 90 * sits, KNEELING, standing, HANGING, over = 0.03),
        STANDS to low(0.30, 0.476 - 0.03 * tuck, 24.0 + 16 * tuck - 90 * sits, 54.0 - 16 * tall + 10 * tuck + 90 * sits, KNEELING, standing, HANGING, over = 0.05),
        4.4 to low(0.35, 0.480 - 0.01 * tuck, 26.0 + 20 * tuck, 52.0 + 7 * tuck, KNEELING, LIFTED, between, over = 0.09),
        5.5 to low(0.38, 0.479, 40.0 + 10 * tuck, 38.0 + 11 * tuck, KNEELING, SECOND_SWING, REACHING.copy(wrist = Vec3(0.21, 0.36, -0.14)), over = 0.09),
        6.6 to low(0.38, 0.479, 54.0, 22.0 + 12 * tuck, KNEELING, KNEELING, REACHING, over = if (room.again) 0.09 else 0.03),
        7.8 to low(0.33, 0.480, 87.0, -7.0, KNEELING, KNEELING, NEAR_PALM, REACHING.copy(wrist = Vec3(0.20, 0.14, -0.34))),
        8.5 to low(0.30, 0.477, 90.0, -12.0, KNEELING, KNEELING, NEAR_PALM),
        8.8 to low(0.265, 0.470, 92.0, -15.0, KNEELING, KNEELING, NEAR_PALM),
        10.0 to low(0.155, 0.432, 96.0, -18.0, KNEELING, KNEELING, STEPPING, NEAR_PALM),
        11.03 to low(0.04, 0.340, 99.0, -18.0, KNEELING, KNEELING, far, NEAR_PALM),
        12.1 to low(-0.01, 0.262, 100.0 - props, -18.0, KNEELING, KNEELING, far.copy(elbow = lying.elbow + Vec3(0.02, 0.08, 0.02)), STEPPING),
        13.3 to low(-0.045, 0.187, 99.5 - props, -19.5, KNEELING, KNEELING, lying, far.copy(elbow = lying.elbow + Vec3(0.02, 0.06, 0.0))),
        14.0 to low(-0.048, 0.172, 99.0 - props, -20.0, KNEELING, KNEELING, lying),
        14.85 to low(-0.048, 0.168, 99.0 - props, -20.0, FALLING[1], KNEELING, lying),
        15.6 to low(-0.049, 0.163, 99.0 - props, -20.0, FALLING[2], FALLING[1], lying),
        16.3 to low(-0.049, 0.158, 99.0 - props, -20.0, FALLING[3], FALLING[2], lying),
        17.1 to low(-0.050, 0.153, 99.0 - props, -20.0, LYING, FALLING[3], lying),
        DOWN to low(-0.050, 0.148, 99.0 - props, -20.0, LYING, LYING, lying),
    ).map { (at, low) -> (if (room.again) later(at) else at) to low }.toMutableList().apply {
        if (room.again) add(indexOfFirst { it.first > CRAWLS }, CRAWLS to low(0.36, 0.479, 80.0, -1.0, KNEELING, KNEELING, REACHING.copy(wrist = Vec3(0.20, 0.13, -0.33), elbow = Vec3(0.37, 0.33, -0.15))))
        if (room.again) add(indexOfFirst { it.first == CRAWLS }, 8.7 to low(0.38, 0.470, 77.0, 2.0, STEPS_AGAIN, KNEELING, REACHING))
        // The boot that carries a running man stays until the other one has landed.
        if (held(top.legs.getValue(first).toeHeld) && !held(top.legs.getValue(second).toeHeld)) {
            val sunk = low(top) { of -> mix(of(top), of(sinking), 0.3) }
            add(1, 0.5 to Low(sunk.root, sunk.axis, sunk.hips, sunk.back, sunk.neck, mapOf(first to top.legs.getValue(first), second to standing.on(second)), sunk.arms))
        }
    }
}

/** A second step takes time. His arms have less far to go for it. */
private fun later(at: Double): Double {
    val i = LATER.indexOfLast { it.first <= at }.coerceAtMost(LATER.size - 2)
    val (from, to) = LATER[i] to LATER[i + 1]
    return mix(from.second, to.second, (at - from.first) / (to.first - from.first))
}
private val LATER = listOf(0.0 to 0.0, STANDS to STANDS, 6.6 to BOTH_KNEEL, 7.8 to 10.1, 14.0 to 15.3, DOWN to DOWN)

/** 0 for a man who starts from a crouch, 1 for one who stands. */
internal fun tallness(top: Low) = ((top.hips.at.y - 0.6) / 0.35).coerceIn(0.0, 1.0)

internal val Side.other get() = if (this == Side.RIGHT) Side.LEFT else Side.RIGHT

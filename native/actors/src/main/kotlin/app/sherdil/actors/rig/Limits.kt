package app.sherdil.actors.rig

/**
 * How far a joint turns from rest, in degrees, on the right side of the body. The left side mirrors it.
 * [spin] is about the limb's own length (Y), [x] and [z] swing it. See [turnX], [turnY] and [turnZ] for the directions.
 */
data class Limits(val x: ClosedRange<Double>, val spin: ClosedRange<Double>, val z: ClosedRange<Double>)

private val FIXED = 0.0..0.0
private fun within(degrees: Double) = -degrees..degrees
private val FREE = Limits(within(180.0), within(180.0), within(180.0))

private val KNUCKLE_1 = Limits(within(20.0), within(5.0), -95.0..25.0)
private val KNUCKLE_2 = Limits(FIXED, FIXED, -110.0..0.0)
private val KNUCKLE_3 = Limits(FIXED, FIXED, -80.0..5.0)

private val RIGHT_LIMITS = mapOf(
    Bone.WAIST to Limits(-35.0..12.0, within(12.0), within(15.0)),
    Bone.SPINE to Limits(-30.0..12.0, within(15.0), within(15.0)),
    Bone.CHEST to Limits(-25.0..12.0, within(18.0), within(15.0)),
    Bone.NECK to Limits(-35.0..30.0, within(35.0), within(20.0)),
    Bone.HEAD to Limits(-30.0..30.0, within(40.0), within(20.0)),
    Bone.CLAVICLE_R to Limits(within(20.0), -25.0..30.0, -10.0..40.0),
    Bone.UPPER_ARM_R to Limits(-60.0..180.0, within(90.0), -75.0..180.0),
    Bone.FOREARM_R to Limits(0.0..150.0, within(80.0), FIXED),
    Bone.HAND_R to Limits(-30.0..25.0, FIXED, -80.0..70.0),
    Bone.THUMB_1_R to Limits(within(45.0), within(45.0), within(60.0)),
    Bone.THUMB_2_R to Limits(within(35.0), within(50.0), within(60.0)),
    Bone.THUMB_3_R to Limits(within(40.0), within(55.0), within(75.0)),
    Bone.INDEX_1_R to KNUCKLE_1, Bone.INDEX_2_R to KNUCKLE_2, Bone.INDEX_3_R to KNUCKLE_3,
    Bone.MIDDLE_1_R to KNUCKLE_1, Bone.MIDDLE_2_R to KNUCKLE_2, Bone.MIDDLE_3_R to KNUCKLE_3,
    Bone.RING_1_R to KNUCKLE_1, Bone.RING_2_R to KNUCKLE_2, Bone.RING_3_R to KNUCKLE_3,
    Bone.LITTLE_1_R to KNUCKLE_1, Bone.LITTLE_2_R to KNUCKLE_2, Bone.LITTLE_3_R to KNUCKLE_3,
    Bone.THIGH_R to Limits(-25.0..130.0, within(50.0), -30.0..55.0),
    Bone.SHIN_R to Limits(-150.0..0.0, FIXED, FIXED),
    Bone.FOOT_R to Limits(-50.0..40.0, within(20.0), within(25.0)),
    Bone.TOE_R to Limits(-30.0..65.0, FIXED, FIXED),
)

/** For the right side. The pelvis carries the whole body and may turn freely. */
val Bone.limits get() = RIGHT_LIMITS[if (side == Side.LEFT) twin else this] ?: FREE

/** The nearest turn the joint can make. An elbow or knee keeps only its hinge. */
fun Limits.clamp(turn: Quat): Quat {
    val spun = turn.twistAbout(Vec3.UP)
    val swing = (turn * spun.inverse()).toRotationVector()
    fun Double.held(range: ClosedRange<Double>) = Math.toRadians(Math.toDegrees(this).coerceIn(range))
    return Quat.ofRotationVector(Vec3(swing.x.held(x), 0.0, swing.z.held(z))) *
        Quat.about(Vec3.UP, spun.toRotationVector().y.held(spin))
}

fun Pose.clamp(bone: Bone) {
    if (bone == Bone.PELVIS) return
    this[bone] = if (bone.side == Side.LEFT) bone.limits.clamp(this[bone].mirrored()).mirrored() else bone.limits.clamp(this[bone])
}

/**
 * Sets a joint in anatomical degrees, the same on both sides of the body.
 * [flex] folds the joint its natural way: elbow, knee, wrist to the palm, trunk and head forward, toes up.
 * [aside] moves away from the middle line, for the hand toward the thumb, for the trunk and head to his right.
 * [twist] turns a limb inward, so a forearm palm down, and the trunk and head to his right.
 */
fun Pose.bend(bone: Bone, flex: Double = 0.0, aside: Double = 0.0, twist: Double = 0.0) {
    val digit = bone.digit
    fun swing(x: Double, z: Double) = Quat.ofRotationVector(Vec3(Math.toRadians(x), 0.0, Math.toRadians(z)))
    val turn = when {
        digit != null -> Quat.about(curlAxis(digit), Math.toRadians(flex)) * turnX(aside)
        bone.side == null -> swing(-flex, -aside) * turnY(-twist)
        bone == Bone.HAND_R || bone == Bone.HAND_L -> swing(aside, -flex)
        bone == Bone.SHIN_R || bone == Bone.SHIN_L -> turnX(-flex)
        else -> swing(flex, aside) * turnY(twist)
    }
    this[bone] = if (bone.side == Side.LEFT) turn.mirrored() else turn
}

fun Pose.clamp() = Bone.entries.forEach(::clamp)

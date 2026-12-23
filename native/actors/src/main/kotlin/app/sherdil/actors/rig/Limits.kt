package app.sherdil.actors.rig

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** From one end of a joint's travel to the other, in degrees. */
data class Span(val low: Double, val high: Double) {
    fun hold(degrees: Double) = degrees.coerceIn(low, high)
    fun mirrored() = Span(-high, -low)
}

/** Where a joint can go. */
interface Limits {
    /** The nearest turn the joint can make. */
    fun clamp(turn: Quat): Quat
    /** The same joint on the other side of the body. */
    fun mirrored(): Limits
}

/** A joint that swings about [x] and [z] and rolls about the length of its limb by [spin]. See [turnX], [turnY] and [turnZ] for the directions. */
class Swing(val x: Span, val spin: Span, val z: Span) : Limits {
    override fun mirrored() = Swing(x, spin.mirrored(), z.mirrored())

    override fun clamp(turn: Quat): Quat {
        val swing = Quat.arc(DOWN, turn * DOWN)
        return hold(swing) * (still ?: turnY(spin.hold(rollBetween(swing, turn))))
    }

    /** The one roll of a joint that cannot roll. */
    private val still = if (spin.low == spin.high) turnY(spin.low) else null

    /** A swing whose half angle has a cosine above this stays inside the box whichever way it goes. */
    private val easy = minOf(-x.low, x.high, -z.low, z.high).let { if (it > 0) cos(it * PI / 360) + 1e-9 else 2.0 }

    private fun hold(swing: Quat): Quat {
        if (swing.w > easy) return swing
        val short = swing.toRotationVector() * (180 / PI)
        val held = box(short)
        if ((held - short).length < 1e-9) return swing
        val near = Quat.ofRotationVector(held * (PI / 180))
        // The same swing taken the long way round may lie closer to the end of the travel: 185 degrees of a knee ends at 150, not at 0.
        val far = Quat.ofRotationVector(box(short - short.unit() * 360.0) * (PI / 180))
        return if (abs(far dot swing) > abs(near dot swing)) far else near
    }

    private fun box(swing: Vec3) = Vec3(x.hold(swing.x), 0.0, z.hold(swing.z))
}

/**
 * The shoulder, seen from the chest. The arm may point anywhere within 110 degrees of [middle], which lies out, ahead and a little down.
 * The edge of that cone passes close by straight up, which is where a lifted arm ends.
 * It rolls by [spin] about its length, counted from an arm along [middle]: from an arm that hangs, the roll of one that points up could be anything.
 */
class Shoulder(private val middle: Vec3, private val spin: Span) : Limits {
    private val toMiddle = Quat.arc(DOWN, middle)

    override fun mirrored() = Shoulder(middle.mirrored(), spin.mirrored())

    override fun clamp(turn: Quat): Quat {
        val arm = turn * DOWN
        val roll = rollBetween(unrolled(arm), turn)
        return unrolled(hold(arm)) * turnY(spin.hold(roll))
    }

    /** The attitude of an arm that points along [arm] with its roll in the middle of what it can do. */
    fun unrolled(arm: Vec3) = Quat.arc(middle, arm) * toMiddle * turnY(-OPENS * smooth(0.0, 1.0, arm.y) * if (middle.x > 0) 1 else -1)

    private fun hold(arm: Vec3): Vec3 {
        val off = arm dot middle
        return if (off >= cos(WIDE)) arm else middle * cos(WIDE) + (arm - middle * off).unit() * sin(WIDE)
    }

    private companion object {
        /** A raised arm opens outward, so its forearm can fold behind the head and over the shoulder. In degrees. */
        const val OPENS = 45.0
        const val WIDE = 110 * PI / 180
    }
}

/** How far [turn] is rolled past [flat] about the length of the limb, in degrees. */
private fun rollBetween(flat: Quat, turn: Quat): Double {
    val roll = flat.inverse() * turn
    return Math.toDegrees(2 * atan2(if (roll.w < 0) -roll.y else roll.y, abs(roll.w)))
}

private val DOWN = -Vec3.UP
private val FIXED = Span(0.0, 0.0)
private fun within(degrees: Double) = Span(-degrees, degrees)

private fun rightLimits(bone: Bone): Limits? = when (bone) {
    Bone.WAIST -> Swing(Span(-35.0, 12.0), within(12.0), within(15.0))
    Bone.SPINE -> Swing(Span(-30.0, 12.0), within(15.0), within(15.0))
    Bone.CHEST -> Swing(Span(-25.0, 12.0), within(18.0), within(15.0))
    Bone.NECK -> Swing(Span(-35.0, 30.0), within(35.0), within(20.0))
    Bone.HEAD -> Swing(Span(-30.0, 30.0), within(40.0), within(20.0))
    Bone.CLAVICLE_R -> Swing(within(20.0), Span(-25.0, 30.0), Span(-10.0, 40.0))
    Bone.UPPER_ARM_R -> Shoulder(Vec3(0.93, -0.20, -0.31).unit(), within(95.0))
    Bone.FOREARM_R -> Swing(Span(0.0, 150.0), within(80.0), FIXED)
    Bone.HAND_R -> Swing(Span(-30.0, 25.0), FIXED, Span(-80.0, 70.0))
    Bone.THUMB_1_R -> Swing(within(45.0), within(45.0), within(60.0))
    Bone.THUMB_2_R -> Swing(within(35.0), within(50.0), within(60.0))
    Bone.THUMB_3_R -> Swing(within(40.0), within(55.0), within(75.0))
    Bone.INDEX_1_R, Bone.MIDDLE_1_R, Bone.RING_1_R, Bone.LITTLE_1_R -> Swing(within(20.0), within(5.0), Span(-95.0, 25.0))
    Bone.INDEX_2_R, Bone.MIDDLE_2_R, Bone.RING_2_R, Bone.LITTLE_2_R -> Swing(FIXED, FIXED, Span(-110.0, 0.0))
    Bone.INDEX_3_R, Bone.MIDDLE_3_R, Bone.RING_3_R, Bone.LITTLE_3_R -> Swing(FIXED, FIXED, Span(-80.0, 5.0))
    Bone.THIGH_R -> Swing(Span(-25.0, 130.0), within(50.0), Span(-30.0, 55.0))
    Bone.SHIN_R -> Swing(Span(-150.0, 0.0), FIXED, FIXED)
    Bone.FOOT_R -> Swing(Span(-50.0, 40.0), within(20.0), within(25.0))
    Bone.TOE_R -> Swing(Span(-30.0, 65.0), FIXED, FIXED)
    else -> null
}

private val LIMITS = arrayOfNulls<Limits>(Bone.entries.size).also { all ->
    for (bone in Bone.entries) all[bone.ordinal] = if (bone.side == Side.LEFT) rightLimits(bone.twin)?.mirrored() else rightLimits(bone)
}

/** The travel of a joint on its own side of the body. The pelvis carries everything and may turn freely. */
val Bone.limits get() = LIMITS[ordinal]

/** An elbow or a knee: a hinge about X, and for the forearm a roll. */
internal val Bone.hinged get() = this == Bone.FOREARM_R || this == Bone.FOREARM_L || this == Bone.SHIN_R || this == Bone.SHIN_L

fun Pose.clamp(bone: Bone) {
    val limits = bone.limits ?: return
    // The arm is held to what shoulder blade and shoulder reach together, however the two share it.
    val girdle = if (limits is Shoulder) this[bone.parent!!] else null
    this[bone] = if (girdle == null) limits.clamp(this[bone]) else girdle.inverse() * limits.clamp(girdle * this[bone])
}

fun Pose.clamp() = Bone.entries.forEach(::clamp)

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

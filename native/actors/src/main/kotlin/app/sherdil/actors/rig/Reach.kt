package app.sherdil.actors.rig

import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.hypot

/** Elbows drop down, back and a little outward. */
fun elbowPole(side: Side) = Vec3(0.45 * side.sign, -0.8, 0.4)
/** Knees point forward and a little outward. */
fun kneePole(side: Side) = Vec3(0.08 * side.sign, 0.0, -1.0)

/**
 * Puts the wrist at a point in model space, with the elbow toward [pole].
 * Like every reach here it returns the gap it could not close, in metres. Bones never stretch: out of reach the arm is straight.
 */
fun Pose.reachWrist(side: Side, target: Vec3, pole: Vec3 = elbowPole(side)): Double {
    // The shoulder moves with the arm it carries, so settle the two together and finish on the arm.
    repeat(3) {
        reach(hand(side), target, pole, bend = 1.0)
        raiseArm(side, this[clavicle(side)] * this[upperArm(side)])
    }
    return reach(hand(side), target, pole, bend = 1.0)
}

/** Puts the ankle at a point in model space, with the knee toward [pole]. */
fun Pose.reachAnkle(side: Side, target: Vec3, pole: Vec3 = kneePole(side)) = reach(foot(side), target, pole, bend = -1.0)

/**
 * Points the upper arm, given its attitude against the chest, and lets the shoulder girdle follow as it does in life:
 * a third of any lift past 30 degrees comes from the clavicle, and reaching forward draws the shoulder forward.
 */
fun Pose.raiseArm(side: Side, attitude: Quat) {
    val arm = attitude * -Vec3.UP
    val lift = Math.toDegrees(acos((-arm.y).coerceIn(-1.0, 1.0)))
    bend(clavicle(side), aside = ((lift - 30) / 3).coerceIn(0.0, 40.0), twist = 15 * (-arm.z).coerceAtLeast(0.0))
    this[upperArm(side)] = this[clavicle(side)].inverse() * attitude
    clamp(upperArm(side))
}

/**
 * Brings the palm to a handle: its grip frame lands on [grip]. The forearm takes the roll and the wrist takes the rest.
 * Where the wrist cannot bend that far the palm stays on the handle and the hand sits as near the wanted angle as it can.
 */
fun Pose.reachHand(side: Side, grip: Frame, pole: Vec3 = elbowPole(side)): Double {
    val wanted = grip.turn * palm(side).local.turn.inverse()
    var held = wanted
    repeat(6) {
        reachWrist(side, grip.at - held * palm(side).local.at, pole)
        val turn = frame(forearm(side)).turn.inverse() * wanted
        val roll = turn.twistAbout(Vec3.UP)
        this[forearm(side)] = this[forearm(side)] * roll
        this[hand(side)] = roll.inverse() * turn
        clamp(forearm(side))
        clamp(hand(side))
        held = frame(hand(side)).turn
    }
    return ((frame(hand(side)) * palm(side).local).at - grip.at).length
}

/**
 * Stands the boot on the ground. [sole] is the point under the ankle joint and the way the boot lies, model axes meaning flat and straight ahead.
 * The gap is the worse of heel and toe, so an ankle that cannot bend far enough shows up too.
 */
fun Pose.plantFoot(side: Side, sole: Frame, pole: Vec3 = kneePole(side)): Double {
    val ankle = sole * Vec3(0.0, foot(side).rest.y, 0.0)
    reachAnkle(side, ankle, pole)
    this[foot(side)] = frame(shin(side)).turn.inverse() * sole.turn
    clamp(foot(side))
    val boot = frame(foot(side))
    return listOf(heel(side), toeTip(side)).maxOf { contact ->
        val under = contact.rest.at - foot(side).rest
        (boot * under - (sole * (under + Vec3(0.0, foot(side).rest.y, 0.0)))).length
    }
}

/** Two bones and a hinge about X. The hinge angle fixes the distance, then the upper bone swings the end onto the target. */
private fun Pose.reach(end: Bone, target: Vec3, pole: Vec3, bend: Double): Double {
    val lower = end.parent!!
    val upper = lower.parent!!
    val shoulder = frame(upper).at
    val aim = target - shoulder
    val angle = hinge(lower.offset, end.offset, aim.length, bend)
    val range = lower.limits.x
    this[lower] = turnX(Math.toDegrees(angle).coerceIn(range))

    if (aim.length > 1e-6) {
        val parent = frame(upper.parent!!).turn
        val tip = lower.offset + this[lower] * end.offset
        val out = Vec3(0.0, 0.0, bend)
        val side = listOf(pole, parent * out, parent * Vec3.UP).first { (it cross aim).length > 1e-3 * it.length * aim.length }
        this[upper] = parent.inverse() * Quat.aligning(tip, out, aim, side)
        clamp(upper)
    }
    return (frame(end).at - target).length
}

/** The turn about X that leaves the far end of [second] at [distance] from the start of [first], or as near as the lengths allow. */
private fun hinge(first: Vec3, second: Vec3, distance: Double, bend: Double): Double {
    // |first + R second|² = distance² reads fixed + even·cos + odd·sin = 0 once the squares are moved across.
    val even = first.y * second.y + first.z * second.z
    val odd = first.z * second.y - first.y * second.z
    val wanted = (distance * distance - (first dot first) - (second dot second)) / 2 - first.x * second.x
    return atan2(odd, even) + bend * acos((wanted / hypot(even, odd)).coerceIn(-1.0, 1.0))
}

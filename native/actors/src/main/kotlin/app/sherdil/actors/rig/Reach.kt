package app.sherdil.actors.rig

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max

/** What a reach could not do: how far off the contact is, in metres, and how far the hand or boot is turned from what was asked. */
data class Miss(val metres: Double, val degrees: Double)

/** From joint to joint with the limb straight. The last millimetres of a reach turn the knee by degrees, so keep moving targets inside 99% of this. */
val ARM_REACH = Bone.FOREARM_R.offset.length + Bone.HAND_R.offset.length
val LEG_REACH = (Bone.SHIN_R.offset + Bone.FOOT_R.offset).length

/** Straight ahead and a little outward, where the knees of a standing man point. */
fun kneePole(side: Side) = Vec3(0.08 * side.sign, 0.0, -1.0)

/**
 * Puts the wrist at a point in model space, with the elbow toward [pole]. Without one the elbow goes where it would by itself.
 * Returns the gap it could not close, in metres. Bones never stretch: out of reach the arm is straight.
 */
fun Pose.reachWrist(side: Side, target: Vec3, pole: Vec3? = null) = (arm(frame(Bone.CHEST), side, target, pole).at - target).length

/** Puts the ankle at a point in model space, with the knee toward [pole] or where it goes by itself, and returns the gap in metres. */
fun Pose.reachAnkle(side: Side, target: Vec3, pole: Vec3? = null) = (leg(side, target, pole).at - target).length

private fun Pose.leg(side: Side, target: Vec3, pole: Vec3?): Frame {
    val pelvis = frame(Bone.PELVIS)
    return fold(pelvis, foot(side), target, pole ?: (pelvis.turn * kneeBy(side, pelvis.turn.inverse() * (target - pelvis * thigh(side).offset))), bend = -1.0)
}

/** Where a knee goes by itself, seen from the pelvis: ahead under a standing man, and up as the leg along [aim] comes forward. */
private fun kneeBy(side: Side, aim: Vec3) = (if (aim.length < 1e-6) -Vec3.UP else aim.unit()).let { Vec3(0.08 * side.sign, -it.z, it.y - 0.05) }

/**
 * Points the upper arm, given its attitude against the chest, and lets the shoulder girdle follow as it does in life:
 * a third of any lift past 30 degrees comes from the clavicle, and reaching forward draws the shoulder forward.
 */
fun Pose.raiseArm(side: Side, attitude: Quat) {
    this[clavicle(side)] = girdle(side, attitude * -Vec3.UP)
    this[upperArm(side)] = this[clavicle(side)].inverse() * attitude
    clamp(upperArm(side))
}

/** The turn of the clavicle that goes with an arm pointing along [arm] from the chest. */
private fun girdle(side: Side, arm: Vec3): Quat {
    val lift = Math.toDegrees(acos((-arm.y).coerceIn(-1.0, 1.0)))
    return turnZ(((lift - 30) / 3).coerceIn(0.0, 40.0) * side.sign) * turnY(15 * max(0.0, -arm.z) * side.sign)
}

/**
 * Brings the palm to a handle: its grip frame lands on [grip]. The forearm takes the roll and the wrist takes the rest.
 * Where the wrist cannot bend that far the arm shifts to keep the palm on the handle and lets the angle go. It does not always succeed,
 * so look at the [Miss]. The answer depends on the trunk and the grip alone: asking again changes nothing.
 */
fun Pose.reachHand(side: Side, grip: Frame, pole: Vec3? = null): Miss {
    val chest = frame(Bone.CHEST)
    val palm = palm(side).local
    val wanted = grip.turn * palm.turn.inverse()
    var held = wanted
    var sought = wanted
    var way = pole
    var gap = 0.0
    for (round in 1..8) {
        // The shoulder settles once. After that only the last centimetres are left to the arm.
        val lower = arm(chest, side, grip.at - sought * palm.at, way, settle = round == 1)
        // The elbow keeps to the side it chose first, or it would lead the wrist a dance.
        if (round == 1 && way == null) way = lower.at - lower.turn * hand(side).offset - mix(frame(upperArm(side)).at, lower.at, 0.5)
        val hinge = this[forearm(side)]
        val turn = lower.turn.inverse() * wanted
        val roll = turn.twistAbout(Vec3.UP)
        this[forearm(side)] = hinge * roll
        this[hand(side)] = roll.inverse() * turn
        clamp(forearm(side))
        clamp(hand(side))
        val before = held
        held = lower.turn * hinge.inverse() * this[forearm(side)] * this[hand(side)]
        // A wrist that has to give way pulls the arm to and fro. Halving the step after a while calms it.
        sought = if (round < 3) held else slerp(sought, held, 0.5)
        gap = (lower.at + held * palm.at - grip.at).length
        if (gap < 5e-4 || before.same(held) && sought.same(held)) break
    }
    return Miss(gap, held.degreesTo(wanted))
}

/**
 * Stands the boot in a footprint. [sole] is the point under the ankle of a flat boot and the way it lies, model axes meaning flat and straight ahead.
 * [heelUp] lifts the heel by so many degrees while the toes stay in the print, so the boot pivots on its forefoot.
 * If the ankle cannot bend far enough the toes still lie flat as well as they can.
 */
fun Pose.plantFoot(side: Side, sole: Frame, heelUp: Double = 0.0, pole: Vec3? = null): Miss {
    val foot = foot(side)
    val toe = toe(side)
    val turn = sole.turn * turnX(-heelUp)
    val ball = sole * (toe.offset + Vec3(0.0, foot.rest.y, 0.0))
    val wanted = Frame(ball - turn * toe.offset, turn)
    val shin = leg(side, wanted.at, pole)
    this[foot] = shin.turn.inverse() * turn
    clamp(foot)
    val boot = Frame(shin.at, shin.turn * this[foot])
    this[toe] = boot.turn.inverse() * sole.turn
    clamp(toe)
    val toes = Frame(boot * toe.offset, boot.turn * this[toe])
    return Miss(
        max((boot * heel(side).local.at - wanted * heel(side).local.at).length, (toes * toeTip(side).local.at - Frame(ball, sole.turn) * toeTip(side).local.at).length),
        max(boot.turn.degreesTo(turn), toes.turn.degreesTo(sole.turn)),
    )
}

/** Folds the arm onto a wrist target and returns the wrist with the attitude of the forearm. The shoulder blade follows the arm, so it is set once from the aim and once from the elbow. */
private fun Pose.arm(chest: Frame, side: Side, target: Vec3, pole: Vec3?, settle: Boolean = true): Frame {
    val clavicle = clavicle(side)
    val limits = upperArm(side).limits as Shoulder
    val way = chest.turn.inverse() * (target - chest.at) - (upperArm(side).rest - Bone.CHEST.rest)
    // A hand near its own shoulder does not shrug, or the shoulder would rise into the hand and turn the arm over.
    fun follow(arm: Vec3) = slerp(Quat.IDENTITY, girdle(side, arm), smooth(0.12, 0.26, way.length))
    if (settle) this[clavicle] = follow(if (way.length < 1e-6) -Vec3.UP else way.unit())
    var again = settle
    while (true) {
        val shoulder = Frame(chest * clavicle.offset, chest.turn * this[clavicle])
        val aim = chest.turn.inverse() * (target - shoulder * upperArm(side).offset)
        val own = chest.turn * elbowBy(limits, aim, side)
        val elbow = if (pole == null) own else mix(own, pole, smooth(0.02, 0.15, sineBetween(pole, chest.turn * aim)))
        val wrist = fold(shoulder, hand(side), target, elbow, bend = 1.0)
        if (!again) return wrist
        // Once more with the shoulder blade that goes with this elbow.
        this[clavicle] = follow(this[clavicle] * (this[upperArm(side)] * -Vec3.UP))
        again = false
    }
}

/**
 * Where an elbow goes by itself for a hand that lies along [aim] from the shoulder: back when the arm hangs, down when it reaches ahead,
 * outward when it reaches up. It follows the middle of the shoulder's roll, so it changes smoothly wherever the hand goes.
 */
private fun elbowBy(shoulder: Shoulder, aim: Vec3, side: Side): Vec3 {
    val arm = if (aim.length < 1e-6) -Vec3.UP else aim.unit()
    val hangs = max(0.0, -arm.y)
    val out = -40 * (1 - hangs * hangs) + 25 * smooth(0.0, 0.6, arm.y)
    // A hand that goes over its own shoulder to the back takes the elbow up beside the head, little by little all the way.
    val over = 130 * smooth(0.20, 0.70, arm.z) * smooth(0.1, 0.5, arm.y) * smooth(-0.15, 0.30, -arm.x * side.sign)
    val own = shoulder.unrolled(arm) * (turnY((out - over) * side.sign) * -Vec3.FORWARD)
    // A hand across the front swings the elbow out and ahead, round the belly and whatever is worn on it.
    val round = smooth(-0.05, 0.35, -arm.x * side.sign) * smooth(0.0, 0.3, -arm.z) * smooth(0.5, 0.1, arm.y)
    return mix(own, Vec3(side.sign * 1.0, -0.6, -0.8).unit(), round)
}

/** A pole along the limb says nothing about where the joint should go. */
private fun sineBetween(a: Vec3, b: Vec3) = (a.length * b.length).let { if (it < 1e-9) 0.0 else (a cross b).length / it }

/** Two bones and a hinge about X. The hinge angle fixes the distance, then the upper bone swings the end onto the target. [base] is the bone they hang from. */
private fun Pose.fold(base: Frame, end: Bone, target: Vec3, pole: Vec3, bend: Double): Frame {
    val lower = end.parent!!
    val upper = lower.parent!!
    val root = base * upper.offset
    val aim = target - root
    this[lower] = turnX((lower.limits as Swing).x.hold(Math.toDegrees(hinge(lower.offset, end.offset, aim.length, bend))))
    val tip = lower.offset + this[lower] * end.offset
    if (aim.length > 1e-6) {
        val out = Vec3(0.0, 0.0, bend)
        val side = if (sineBetween(pole, aim) > 1e-3) pole else (base.turn * out).let { if (sineBetween(it, aim) > 1e-3) it else base.turn * Vec3.UP }
        this[upper] = base.turn.inverse() * Quat.aligning(tip, out, aim, side)
        clamp(upper)
    }
    val turn = base.turn * this[upper]
    return Frame(root + turn * tip, turn * this[lower])
}

/** The turn about X that leaves the far end of [second] at [distance] from the start of [first], or as near as the lengths allow. */
private fun hinge(first: Vec3, second: Vec3, distance: Double, bend: Double): Double {
    // |first + R second|² = distance² reads fixed + even·cos + odd·sin = 0 once the squares are moved across.
    val even = first.y * second.y + first.z * second.z
    val odd = first.z * second.y - first.y * second.z
    val wanted = (distance * distance - (first dot first) - (second dot second)) / 2 - first.x * second.x
    return atan2(odd, even) + bend * acos((wanted / hypot(even, odd)).coerceIn(-1.0, 1.0))
}

/** Within a tenth of a degree. */
private fun Quat.same(o: Quat) = abs(this dot o) > 1 - 4e-7

package app.sherdil.actors.walk

import app.sherdil.actors.rig.AT_EASE
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Digit
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.bend
import app.sherdil.actors.rig.clamp
import app.sherdil.actors.rig.foot
import app.sherdil.actors.rig.forearm
import app.sherdil.actors.rig.hand
import app.sherdil.actors.rig.heel
import app.sherdil.actors.rig.knuckle
import app.sherdil.actors.rig.palm
import app.sherdil.actors.rig.plantFoot
import app.sherdil.actors.rig.reachWrist
import app.sherdil.actors.rig.shin
import app.sherdil.actors.rig.slerp
import app.sherdil.actors.rig.smooth
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.thigh
import app.sherdil.actors.rig.toe
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.upperArm
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max

private val THIGH = Bone.SHIN_R.offset.length
private val SHIN = Bone.FOOT_R.offset.length
private val UPPER_ARM = Bone.FOREARM_R.offset.length

/** The joint of the toes, seen from the ground under the ankle of a flat boot. A boot that lifts its heel pivots about it. */
private val BALL = Bone.TOE_R.rest - Bone.FOOT_R.rest.copy(y = 0.0)

/** With the heel this many degrees over, the boot has fallen over and carries nothing. */
internal const val LAID = 138.0

/** Toes bend this far under a raised heel, and are straight again on a boot that has fallen over. */
private const val TOES_BEND = 65.0

/**
 * A leg. The places are in the world. [print] is the ground under the ankle if the boot stood flat, lying as [turn] says.
 * The held shares say how firmly toe and knee keep their places: 1 carries, 0 is free, and in between he puts it down or takes it up.
 */
internal data class LowLeg(val print: Vec3, val turn: Quat, val heelUp: Double, val knee: Vec3, val toeHeld: Double, val kneeHeld: Double) {
    val ball get() = print + turn * BALL
    val ankle get() = ball - turn * (turnX(-heelUp) * Bone.TOE_R.offset)

    /** The same boot, moved so that its ankle is there. */
    fun ankleAt(place: Vec3) = copy(print = print + place - ankle)

    /** True while only its heel is down. */
    val toesUp get() = (turn * Vec3.FORWARD).y > 1e-3

    /** The same boot of the right leg, put down flat about the part of it that is down. */
    fun flat(): LowLeg {
        val ahead = turn * Vec3.FORWARD
        val level = Quat.about(Vec3.UP, -atan2(ahead.x, -ahead.z))
        val heel = heel(Side.RIGHT).local.at
        val down = ankle + turn * (turnX(-heelUp) * heel) - level * (heel + Vec3(0.0, Bone.FOOT_R.rest.y, 0.0))
        return copy(print = if (toesUp) down else print, turn = level, heelUp = 0.0)
    }

    /** The same leg with its ankle exactly a shin away from the knee it kneels on. */
    fun kneeling() = if (held(kneeHeld)) ankleAt(knee + (ankle - knee).unit() * SHIN) else this

    /** The leg of a man who stands in [frame], seen from outside. */
    fun from(frame: Frame) = copy(print = frame * print, turn = frame.turn * turn, knee = frame * knee)
}

/** An arm. [wrist] and [elbow] are joints in the world, and [hand] is how the hand lies there. */
internal data class LowArm(val wrist: Vec3, val hand: Quat, val elbow: Vec3, val palmHeld: Double, val elbowHeld: Double) {
    fun from(frame: Frame) = copy(wrist = frame * wrist, hand = frame.turn * hand, elbow = frame * elbow)
}

/** A man near the ground at one moment: where his trunk wants to be and what his limbs hold on to. */
internal class Low(
    val root: Vec3,
    /** The way his body points, clockwise from north in radians. */
    val axis: Double,
    /** The pelvis from the root, in model axes. */
    val hips: Frame,
    /** The turn of each of the three joints of the back, and of neck and head. */
    val back: Quat,
    val neck: Quat,
    val legs: Map<Side, LowLeg>,
    val arms: Map<Side, LowArm>,
)

/** A man whose every number comes from [of], which gets the way to read that number. */
internal fun low(like: Low, of: ((Low) -> Double) -> Double): Low {
    fun place(at: (Low) -> Vec3) = Vec3(of { at(it).x }, of { at(it).y }, of { at(it).z })
    // The nearer of the two ways to write a turn.
    fun turn(at: (Low) -> Quat): Quat {
        val near = at(like)
        fun part(axis: (Quat) -> Double) = of { low -> at(low).let { if (it dot near < 0) -axis(it) else axis(it) } }
        return Quat(part { it.x }, part { it.y }, part { it.z }, part { it.w }).unit()
    }
    return Low(
        place { it.root }, of { it.axis }, Frame(place { it.hips.at }, turn { it.hips.turn }), turn { it.back }, turn { it.neck },
        Side.entries.associateWith { side ->
            fun leg(low: Low) = low.legs.getValue(side)
            LowLeg(
                place { leg(it).print }, turn { leg(it).turn }, of { leg(it).heelUp }, place { leg(it).knee },
                of { leg(it).toeHeld }, of { leg(it).kneeHeld },
            )
        },
        Side.entries.associateWith { side ->
            fun arm(low: Low) = low.arms.getValue(side)
            LowArm(place { arm(it).wrist }, turn { arm(it).hand }, place { arm(it).elbow }, of { arm(it).palmHeld }, of { arm(it).elbowHeld })
        },
    )
}

internal fun held(share: Double) = share > 1 - 1e-9

/** Puts the man on the rig. What he holds on to stays where it is, and the trunk gives way to it. If he is not [loaded], he names nothing that carries him. */
internal fun Low.solve(loaded: Boolean = true): Moment {
    val placement = Placement(root, axis)
    val model = placement.frame.inverse()
    val pose = AT_EASE.copy()
    pose.pelvis = hips.at - Bone.PELVIS.rest
    pose[Bone.PELVIS] = hips.turn
    pose[Bone.NECK] = neck
    pose[Bone.HEAD] = neck
    pose.restOnLegs(this, model)
    pose.bendBack(back)
    for ((side, leg) in legs) pose.place(side, leg, model)
    pose.restOnArms(this, model)
    return Moment(pose, placement, legs.getValue(Side.LEFT).soles(), legs.getValue(Side.RIGHT).soles(), props = if (loaded) props() else emptyMap())
}

/** Moves the pelvis until each held knee is a thigh away from its hip and each held boot is within reach. */
private fun Pose.restOnLegs(low: Low, model: Frame) = repeat(40) {
    for ((side, leg) in low.legs) {
        val hip = frame(thigh(side)).at
        val toKnee = model * leg.knee - hip
        val toAnkle = model * leg.ankle - hip
        pelvis += toKnee * (smooth(0.0, 1.0, leg.kneeHeld) * (1 - THIGH / toKnee.length)) + toAnkle * (smooth(0.0, 1.0, leg.toeHeld) * max(0.0, 1 - REACH / toAnkle.length))
    }
}

private fun Pose.bendBack(each: Quat) {
    for (bone in listOf(Bone.WAIST, Bone.SPINE, Bone.CHEST)) this[bone] = each
}

private fun Pose.place(side: Side, leg: LowLeg, model: Frame) {
    plantFoot(side, model * Frame(leg.print, leg.turn), leg.heelUp, pole = model * leg.knee - frame(thigh(side)).at)
    bend(toe(side), flex = leg.heelUp.coerceAtMost(TOES_BEND) * ((LAID - leg.heelUp) / (LAID - TOES_BEND)).coerceIn(0.0, 1.0))
}

/** Lays each hand down and bends the back until each held elbow is an upper arm away from its shoulder. */
private fun Pose.restOnArms(low: Low, model: Frame) {
    var more = 0.0
    for (round in 1..8) {
        var rise = 0.0
        for ((side, arm) in low.arms) {
            place(side, arm, model)
            val off = frame(upperArm(side)).at - model * arm.elbow
            rise += smooth(0.5, 1.0, arm.elbowHeld) * (UPPER_ARM - off.length) * off.length / off.y / 2
        }
        // The shoulder gives a little when the arm reaches, so the first round is never the last.
        if (round > 2 && abs(rise) < 1e-5) return
        more += Math.toDegrees(rise / 0.55)
        bendBack(low.back * turnX(more))
    }
}

private fun Pose.place(side: Side, arm: LowArm, model: Frame) {
    reachWrist(side, model * arm.wrist, pole = model * arm.elbow - frame(upperArm(side)).at)
    fun turn() = frame(forearm(side)).turn.inverse() * model.turn * arm.hand
    this[forearm(side)] = this[forearm(side)] * turn().twistAbout(Vec3.UP)
    clamp(forearm(side))
    this[hand(side)] = turn()
    clamp(hand(side))
    // On the ground the fingers lie flat.
    for (digit in Digit.entries) for (joint in 1..3) knuckle(side, digit, joint).let { this[it] = slerp(AT_EASE[it], Quat.IDENTITY, arm.palmHeld) }
}

private fun LowLeg.soles() = when {
    !held(toeHeld) -> emptySet()
    toesUp -> setOf(Sole.HEEL)
    heelUp < 0.01 -> setOf(Sole.HEEL, Sole.BALL, Sole.TOE)
    else -> setOf(Sole.BALL, Sole.TOE)
}

private fun Low.props() = buildMap {
    fun rest(prop: Prop, side: Side, share: Double, at: Vec3) { if (held(share)) put(Load(prop, side), at.copy(y = root.y)) }
    for ((side, leg) in legs) rest(Prop.KNEE, side, leg.kneeHeld, leg.knee)
    for ((side, arm) in arms) {
        rest(Prop.PALM, side, arm.palmHeld, arm.wrist + arm.hand * palm(side).local.at)
        rest(Prop.ELBOW, side, arm.elbowHeld, arm.elbow)
    }
}

/** Reads a drawn man back in the axes of [frame], so that he can go on from there. */
internal fun Moment.low(frame: Frame): Low {
    val man = solve(pose, placement)
    val local = frame.inverse()
    return Low(
        Vec3.ZERO, 0.0, local * man[Bone.PELVIS], pose[Bone.SPINE], pose[Bone.NECK],
        Side.entries.associateWith { side ->
            val toes = local * man[toe(side)]
            val bent = Math.toDegrees(pose[toe(side)].toRotationVector().x)
            LowLeg(Vec3.ZERO, toes.turn, bent, (local * man[shin(side)]).at, if (loaded(side).isEmpty()) 0.0 else 1.0, 0.0).ankleAt((local * man[foot(side)]).at)
        },
        Side.entries.associateWith { side ->
            val hand = local * man[hand(side)]
            LowArm(hand.at, hand.turn, (local * man[forearm(side)]).at, 0.0, 0.0)
        },
    )
}

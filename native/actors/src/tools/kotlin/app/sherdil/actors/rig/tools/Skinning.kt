package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.BIND
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Digit
import app.sherdil.actors.rig.Helper
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.clavicle
import app.sherdil.actors.rig.foot
import app.sherdil.actors.rig.forearm
import app.sherdil.actors.rig.hand
import app.sherdil.actors.rig.joint
import app.sherdil.actors.rig.knuckle
import app.sherdil.actors.rig.shin
import app.sherdil.actors.rig.smooth
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.thigh
import app.sherdil.actors.rig.toe
import app.sherdil.actors.rig.upperArm
import kotlin.math.abs
import kotlin.math.hypot

/** The skeleton inside the sculpture. */
val BOUND = solve(BIND)

/** Which limbs a piece may follow. A jacket hem gives way to a rising thigh but never follows it all the way. */
enum class Follows { TRUNK, ARMS, LEGS, HANDS }

/** One rule for every garment: the weights depend only on the place in the sculpted body, so touching cloths move alike. */
fun skinAt(p: Vec3, follows: Follows): List<Pair<Int, Double>> {
    val skin = Weights()
    val side = if (p.x >= 0) Side.RIGHT else Side.LEFT
    when (follows) {
        Follows.TRUNK -> trunk(p, 1.0, skin)
        Follows.HANDS -> arm(p, side, 1.0, skin)
        Follows.ARMS -> {
            val shoulder = local(p, upperArm(side))
            val share = smooth(-0.055, 0.05, -shoulder.y) * (1 - smooth(0.075, 0.125, hypot(shoulder.x, shoulder.z)))
            val hem = 0.85 * smooth(0.98, 0.80, p.y) * (1 - share) * (1 - share)
            val toRight = smooth(-0.07, 0.07, p.x)
            trunk(p, (1 - share) * (1 - share) - hem, skin)
            skin.add(Helper.HIP_R, Side.RIGHT, hem * toRight)
            skin.add(Helper.HIP_R, Side.LEFT, hem * (1 - toRight))
            skin.add(Helper.SHOULDER_R, side, 2 * share * (1 - share))
            arm(p, side, share * share, skin)
        }
        Follows.LEGS -> {
            val toRight = smooth(-0.02, 0.02, p.x)
            for (each in Side.entries) {
                val half = if (each == Side.RIGHT) toRight else 1 - toRight
                val share = smooth(-0.08, 0.075, (p - BOUND[thigh(each)].at) dot Vec3(0.3 * each.sign, -0.95, 0.0))
                trunk(p, half * (1 - share) * (1 - share), skin)
                skin.add(Helper.HIP_R, each, half * 2 * share * (1 - share))
                leg(p, each, half * share * share, skin)
            }
        }
    }
    return skin.strongest()
}

private fun local(p: Vec3, bone: Bone) = BOUND[bone].inverse() * p

private val TRUNK = listOf(Bone.WAIST to 0.05, Bone.SPINE to 0.055, Bone.CHEST to 0.055, Bone.NECK to 0.04, Bone.HEAD to 0.03)

private fun trunk(p: Vec3, share: Double, skin: Weights) {
    var left = share
    for ((bone, band) in TRUNK) {
        val above = smooth(-band, band, p.y - bone.rest.y)
        val girdle = if (bone == Bone.NECK) smooth(0.03, 0.13, abs(p.x)) * smooth(1.27, 1.40, p.y) else 0.0
        val here = left * (1 - above)
        skin.add(bone.parent!!.joint, here * (1 - girdle))
        skin.add(clavicle(if (p.x >= 0) Side.RIGHT else Side.LEFT).joint, here * girdle)
        left *= above
    }
    skin.add(Bone.HEAD.joint, left)
}

private fun arm(p: Vec3, side: Side, share: Double, skin: Weights) {
    val down = -local(p, upperArm(side)).y
    val elbow = -forearm(side).offset.y
    val wrist = elbow - hand(side).offset.y
    val below = smooth(-0.055, 0.055, down - elbow)
    twist(share * (1 - below) * (1 - below), down / (elbow - 0.04), Helper.UPPER_ARM_TOP_R, Helper.UPPER_ARM_MIDDLE_R, upperArm(side), side, skin)
    skin.add(Helper.ELBOW_R, side, share * 2 * below * (1 - below))
    val held = smooth(-0.022, 0.022, down - wrist)
    twist(share * below * below * (1 - held), (down - elbow - 0.03) / 0.18, Helper.FOREARM_TOP_R, Helper.FOREARM_MIDDLE_R, forearm(side), side, skin)
    if (held > 0) fingers(p, side, share * held, skin)
}

/** A limb twists little by little from its top to its end. */
private fun twist(share: Double, along: Double, top: Helper, middle: Helper, end: Bone, side: Side, skin: Weights) {
    val t = along.coerceIn(0.0, 1.0)
    skin.add(top, side, share * (1 - t) * (1 - t))
    skin.add(middle, side, share * 2 * t * (1 - t))
    skin.add(end.joint, share * t * t)
}

private fun fingers(p: Vec3, side: Side, share: Double, skin: Weights) {
    val near = Digit.entries.map { it to minOf(cone(p, it, side, 1), cone(p, it, side, 2), cone(p, it, side, 3)) }.sortedBy { it.second }
    val second = 0.5 * (1 - smooth(0.0, 0.008, near[1].second - near[0].second))
    for ((digit, part) in listOf(near[0].first to 1 - second, near[1].first to second)) {
        var left = share * part
        var parent = hand(side)
        for (number in 1..3) {
            val bone = knuckle(side, digit, number)
            val axis = if (number < 3) knuckle(side, digit, number + 1).offset else bone.offset
            val beyond = smooth(-0.009, 0.009, local(p, bone) dot axis.unit())
            skin.add(parent.joint, left * (1 - beyond))
            left *= beyond
            parent = bone
        }
        skin.add(parent.joint, left)
    }
}

private fun cone(p: Vec3, digit: Digit, side: Side, number: Int): Double {
    val from = BOUND[knuckle(side, digit, number)].at
    return cone(p, from, if (number < 3) BOUND[knuckle(side, digit, number + 1)].at else fingertip(side, digit), 0.0, 0.0)
}

/** The middle of the ball of a fingertip in the sculpture. */
fun fingertip(side: Side, digit: Digit): Vec3 = BOUND[knuckle(side, digit, 3)] * (knuckle(side, digit, 3).offset * 0.6)

private fun leg(p: Vec3, side: Side, share: Double, skin: Weights) {
    val knee = smooth(-0.065, 0.065, -local(p, shin(side)).y)
    skin.add(thigh(side).joint, share * (1 - knee) * (1 - knee))
    skin.add(Helper.KNEE_R, side, share * 2 * knee * (1 - knee))
    val ankle = local(p, foot(side))
    val boot = share * knee * knee * smooth(-0.03, 0.05, -ankle.y)
    skin.add(shin(side).joint, share * knee * knee - boot)
    val ball = smooth(-0.022, 0.022, toe(side).offset.z - ankle.z)
    skin.add(foot(side).joint, boot * (1 - ball))
    skin.add(toe(side).joint, boot * ball)
}

private class Weights {
    private val shares = HashMap<Int, Double>()

    fun add(joint: Int, share: Double) { if (share > 0) shares.merge(joint, share, Double::plus) }

    fun add(right: Helper, side: Side, share: Double) =
        add(if (side == Side.RIGHT) right.joint else right.joint + Helper.entries.size / 2, share)

    /** A phone blends four joints a vertex. */
    fun strongest(): List<Pair<Int, Double>> {
        val four = shares.entries.sortedWith(compareByDescending<Map.Entry<Int, Double>> { it.value }.thenBy { it.key }).take(4)
        val sum = four.sumOf { it.value }
        return four.map { it.key to it.value / sum }
    }
}

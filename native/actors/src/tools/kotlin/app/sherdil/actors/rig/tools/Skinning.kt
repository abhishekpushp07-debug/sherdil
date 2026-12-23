package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*
import kotlin.math.abs
import kotlin.math.hypot

/** The skeleton inside the sculpture. */
val BOUND = solve(BIND)

/** Which joints a piece may follow. A helmet rides on the head alone. The gaiter and the skin of the neck give way between head and chest. */
enum class Follows { JACKET, SKIRT, LEGS, HANDS, NECK, HEAD, PELVIS }

/** One rule for every garment: the weights depend only on the place in the sculpted body, so touching cloths move alike. */
fun skinAt(p: Vec3, follows: Follows): List<Pair<Int, Double>> {
    val skin = Weights()
    when (follows) {
        Follows.HEAD -> skin.add(Bone.HEAD.joint, 1.0)
        Follows.NECK -> {
            // Where the gaiter lies on the collar it moves with the collar.
            val lies = smooth(0.030, 0.013, JACKET.at(p))
            trunk(p, 1 - lies, skin, nods = true)
            if (lies > 0) for ((joint, share) in skinAt(p - JACKET.slope(p) * JACKET.at(p).coerceIn(-0.02, 0.02), Follows.JACKET)) skin.add(joint, share * lies)
        }
        Follows.PELVIS -> skin.add(Bone.PELVIS.joint, 1.0)
        Follows.HANDS -> arm(p, sideOf(p), 1.0, skin)
        Follows.LEGS -> {
            // Trousers that reach under the jacket move with the cloth lying over them.
            val under = if (p.y < 0.84) 0.0 else smooth(0.850, 0.882, p.y)
            hips(if (under == 0.0) p else p - JACKET.slope(p) * (under * JACKET.at(p)), 1.0, skin)
        }
        Follows.JACKET, Follows.SKIRT -> {
            val side = sideOf(p)
            val shoulder = local(p, upperArm(side))
            // The deltoid turns by halves and stays round. The armpit is drawn straight between ribs and sleeve and takes cloth from both.
            val top = smooth(-0.045, 0.030, shoulder.x * side.sign)
            val share = smooth(-0.060, mix(0.130, 0.095, top), -shoulder.y) * (1 - smooth(mix(0.055, 0.080, top), mix(0.162, 0.130, top), hypot(shoulder.x, shoulder.z)))
            val round = share * (1 - share) * top
            hips(p, 1 - share - round, skin, long = follows == Follows.SKIRT)
            skin.add(Helper.SHOULDER_R, side, 2 * round)
            arm(p, side, share - round, skin)
        }
    }
    return skin.strongest()
}

private fun sideOf(p: Vec3) = if (p.x >= 0) Side.RIGHT else Side.LEFT

private fun local(p: Vec3, bone: Bone) = BOUND[bone].inverse() * p

/** The seat, the hem of a jacket and the legs below them. */
private fun hips(p: Vec3, share: Double, skin: Weights, long: Boolean = false) {
    // The legs part sharply. Over the lap the hem spans both and gives between them.
    // A long skirt is slit in front, where each half lies on its own thigh. At the sides it hangs between thigh and hips.
    val behind = smooth(-0.3, 0.8, p.z / hypot(p.x / 1.3, p.z).coerceAtLeast(0.01))
    val band = if (long) mix(0.03, 0.12, behind) else mix(0.02, 0.06, smooth(0.86, 0.90, p.y))
    // Behind, cloth hangs from the hips. A jacket ends there, and the seat of the trousers gives below its hem.
    val follow = if (long) 1 - 0.88 * behind else 1 - 0.95 * smooth(0.0, 0.08, p.z) * smooth(0.77, 0.885, p.y)
    val toRight = smooth(-band, band, p.x)
    for (side in Side.entries) {
        val half = share * (if (side == Side.RIGHT) toRight else 1 - toRight)
        val below = follow * smooth(-0.08, 0.075, (p - BOUND[thigh(side)].at) dot Vec3(0.3 * side.sign, -0.95, 0.0))
        trunk(p, half * (1 - below) * (1 - below), skin)
        skin.add(Helper.HIP_R, side, half * 2 * below * (1 - below))
        if (long) skin.add(thigh(side).joint, half * below * below) else leg(p, side, half * below * below, skin)
    }
}

private val TRUNK = listOf(Bone.WAIST to 0.05, Bone.SPINE to 0.055, Bone.CHEST to 0.055, Bone.NECK to 0.04)

private fun trunk(p: Vec3, share: Double, skin: Weights, nods: Boolean = false) {
    var left = share
    for ((bone, band) in TRUNK) {
        val above = smooth(-band, band, p.y - bone.rest.y)
        val girdle = if (bone == Bone.NECK) smooth(0.03, 0.13, abs(p.x)) * smooth(1.27, 1.40, p.y) else 0.0
        val here = left * (1 - above)
        skin.add(bone.parent!!.joint, here * (1 - girdle))
        skin.add(clavicle(sideOf(p)).joint, here * girdle)
        left *= above
    }
    // The chin hangs lower than the joint it turns with, so the border between head and neck slopes from the nape to the throat.
    val nod = if (nods) smooth(-0.03, 0.03, p.y - 1.535 + 0.9 * (0.02 - p.z)) * smooth(1.47, 1.505, p.y) else 0.0
    skin.add(Bone.NECK.joint, left * (1 - nod))
    skin.add(Bone.HEAD.joint, left * nod)
}

private fun arm(p: Vec3, side: Side, share: Double, skin: Weights) {
    val down = -local(p, upperArm(side)).y
    val elbow = -forearm(side).offset.y
    val wrist = elbow - hand(side).offset.y
    val (above, half, below) = hinge(smooth(-0.055, 0.055, down - elbow), smooth(-0.030, 0.030, local(p, forearm(side)).z))
    twist(share * above, down / (elbow - 0.04), Helper.UPPER_ARM_TOP_R, Helper.UPPER_ARM_MIDDLE_R, upperArm(side), side, skin)
    skin.add(Helper.ELBOW_R, side, share * half)
    val held = smooth(-0.022, 0.022, down - wrist)
    twist(share * below * (1 - held), (down - elbow - 0.03) / 0.18, Helper.FOREARM_TOP_R, Helper.FOREARM_MIDDLE_R, forearm(side), side, skin)
    if (held > 0) fingers(p, side, share * held, skin)
}

/**
 * How much of the cloth at a hinge follows the bone above, the joint that bends by halves and the bone below, going [down] past it from 0 to 1.
 * On the [outside] of the bend the cap rides wholly on the middle joint, or it would sink. In the hollow the three run softly into each other.
 */
private fun hinge(down: Double, outside: Double): Triple<Double, Double, Double> {
    val up = 1 - down
    val half = 2 * (1 + outside) * down * up
    val above = (1 - half) * up * up / (up * up + down * down)
    return Triple(above, half, 1 - half - above)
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
    val knee = local(p, shin(side))
    val (above, half, below) = hinge(smooth(-0.075, 0.075, -knee.y), smooth(-0.050, 0.100, -knee.z))
    skin.add(thigh(side).joint, share * above)
    skin.add(Helper.KNEE_R, side, share * half)
    val ankle = local(p, foot(side))
    val boot = share * below * smooth(-0.03, 0.05, -ankle.y)
    skin.add(shin(side).joint, share * below - boot)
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

package app.sherdil.actors.hold.tools

import app.sherdil.actors.hold.Hold
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Digit
import app.sherdil.actors.rig.JOINT_FLOATS
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.hand
import app.sherdil.actors.rig.joint
import app.sherdil.actors.rig.knuckle
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.tools.BODY
import app.sherdil.actors.rig.tools.posed

/** One point of the drawn man's surface and the way it faces. */
class SkinPoint(val at: Vec3, val out: Vec3)

/** The surface that hangs mostly on these bones, where the pose puts it. */
fun skinOf(pose: Pose, bones: Set<Bone>): List<SkinPoint> {
    val palette = BODY.posed(pose).palette
    val joints = bones.map { it.joint }.toSet()
    fun move(v: FloatArray, i: Int, place: Float): Vec3 {
        val out = DoubleArray(3)
        for (k in 0..3) {
            val m = BODY.joints[i * 4 + k] * JOINT_FLOATS
            val w = BODY.weights[i * 4 + k].toDouble()
            for (a in 0..2) out[a] += w * (palette[m + a] * v[i * 3] + palette[m + 4 + a] * v[i * 3 + 1] + palette[m + 8 + a] * v[i * 3 + 2] + palette[m + 12 + a] * place)
        }
        return Vec3(out[0], out[1], out[2])
    }
    return (0 until BODY.vertices).filter { i ->
        (0..3).sumOf { k -> if (BODY.joints[i * 4 + k] in joints) BODY.weights[i * 4 + k].toDouble() else 0.0 } > 0.5
    }.map { SkinPoint(move(BODY.places, it, 1f), move(BODY.normals, it, 0f).unit()) }
}

/** How two gloves lie on each other, in millimetres. */
class Gloves(hold: Hold) {
    private val right = skinOf(hold.pose, gloveOf(Side.RIGHT))

    /** From each point of the left palm to the right glove. Below 0 it is inside. */
    private val palm = skinOf(hold.pose, setOf(Bone.HAND_L)).filter { it.out dot palmOut(hold.pose) > 0.5 }.map { depth(it.at) }
    private val fingers = skinOf(hold.pose, gloveOf(Side.LEFT) - Bone.HAND_L).map { depth(it.at) }

    /** The share of the left palm that lies within 5 mm of the right glove. */
    val touching = palm.count { it < 5.0 }.toDouble() / palm.size
    val palmDeep = -palm.min()
    val fingersDeep = -fingers.min()
    val fingersTouching = fingers.count { it < 5.0 }.toDouble() / fingers.size

    private fun depth(at: Vec3): Double {
        val near = right.minBy { (it.at - at).length }
        val gap = (at - near.at).length * 1000
        return if ((at - near.at) dot near.out < 0) -gap else gap
    }

    override fun toString() = "%.0f%% of the palm and %.0f%% of the fingers touch, at most %.1f and %.1f mm deep".format(touching * 100, fingersTouching * 100, palmDeep, fingersDeep)
}

private fun gloveOf(side: Side) = setOf(hand(side)) + Digit.entries.flatMap { digit -> (1..3).map { knuckle(side, digit, it) } }

/** The way the left palm faces. */
private fun palmOut(pose: Pose) = solve(pose)[Bone.HAND_L].turn * Vec3.RIGHT

package app.sherdil.actors.hold.tools

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.JOINT_FLOATS
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.joint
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

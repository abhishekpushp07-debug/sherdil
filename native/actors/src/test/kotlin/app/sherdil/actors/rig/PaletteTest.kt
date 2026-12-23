package app.sherdil.actors.rig

import kotlin.test.Test
import kotlin.test.assertEquals

/** A transposed palette and helpers that carry the wrong share all pass while the only checks are the bind pose and one knee. */
class PaletteTest {
    private fun carry(out: FloatArray, joint: Int, p: Vec3): Vec3 {
        val m = DoubleArray(16) { out[joint * JOINT_FLOATS + it].toDouble() }
        return Vec3(m[0] * p.x + m[4] * p.y + m[8] * p.z + m[12], m[1] * p.x + m[5] * p.y + m[9] * p.z + m[13], m[2] * p.x + m[6] * p.y + m[10] * p.z + m[14])
    }

    @Test
    fun `every bone carries a point beside its sculpted joint to the same place beside its posed joint`() {
        val pose = Pose().apply {
            pelvis = Vec3(0.05, -0.1, 0.02)
            for (bone in Bone.entries) this[bone] = turnX(3.0 + bone.ordinal) * turnY(20.0 - bone.ordinal) * turnZ(5.0)
        }
        val placed = Placement(Vec3(12.0, 3.0, 8.0), 0.7)
        val out = palette(pose, placed)
        val bind = solve(BIND)
        val man = solve(pose, placed)
        for (bone in Bone.entries) for (beside in listOf(Vec3.ZERO, Vec3(0.1, 0.0, 0.0), Vec3(0.0, 0.1, 0.0), Vec3(0.0, 0.0, 0.1))) {
            assertNear(man[bone] * beside, carry(out, bone.joint, bind[bone] * beside), 1e-5)
        }
        for (i in 0 until JOINTS) for ((k, last) in listOf(3 to 0f, 7 to 0f, 11 to 0f, 15 to 1f)) assertEquals(last, out[i * JOINT_FLOATS + k])
    }

    /** How far a helper has turned past the bone above it, in degrees, read from the palette alone. */
    private fun turned(pose: Pose, helper: Helper): Double {
        val out = palette(pose)
        fun turn(joint: Int) = listOf(Vec3.RIGHT, Vec3.UP, -Vec3.FORWARD).map { carry(out, joint, it) - carry(out, joint, Vec3.ZERO) }.let { (x, y, z) -> Quat.ofAxes(x, y, z) }
        return turn(helper.at.parent!!.joint).degreesTo(turn(helper.joint))
    }

    @Test
    fun `each helper takes its own share of a bend and of a twist`() {
        // Name without the side, then the share of a pure bend and of a pure twist.
        val shares = mapOf(
            "SHOULDER" to (0.5 to 0.0), "UPPER_ARM_TOP" to (1.0 to 1 / 3.0), "UPPER_ARM_MIDDLE" to (1.0 to 2 / 3.0),
            "ELBOW" to (0.5 to 0.0), "FOREARM_TOP" to (1.0 to 0.0), "FOREARM_MIDDLE" to (1.0 to 0.5),
            "HIP" to (0.5 to 0.5), "KNEE" to (0.5 to 0.5),
        )
        for (helper in Helper.entries) {
            val (bend, twist) = shares.getValue(helper.name.dropLast(2))
            val bind = BIND[helper.at]
            val along = bind * Vec3.UP
            // Across the limb, so nothing of it is a twist.
            val across = (along cross Vec3(0.3, 0.2, 1.0)).unit()
            val bent = BIND.copy().apply { this[helper.at] = Quat.about(across, Math.toRadians(80.0)) * bind }
            val spun = BIND.copy().apply { this[helper.at] = Quat.about(along, Math.toRadians(60.0)) * bind }
            assertEquals(80 * bend, turned(bent, helper), 0.01, "$helper in a bend")
            assertEquals(60 * twist, turned(spun, helper), 0.01, "$helper in a twist")
        }
    }
}

package app.sherdil.actors.rig

import app.sherdil.actors.rig.tools.BODY
import kotlin.math.abs
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The palette check at the sculpted attitude never touches a vertex, and both of its sides come from BIND. This one starts from the finished mesh.
 */
class SkinTest {
    private val bind = solve(BIND)

    private class Slice(val name: String, val bone: Bone, val from: Vec3, val to: Vec3, val radius: Double, val slack: Double) {
        val middle = (from + to) * 0.5
        val along = (to - from).unit()
    }

    private val slices = Side.entries.flatMap { side ->
        fun limb(bone: Bone, end: Bone, radius: Double, slack: Double) = Slice(bone.name, bone, bind[bone].at, bind[end].at, radius, slack)
        listOf(
            limb(upperArm(side), forearm(side), 0.10, 0.015), limb(forearm(side), hand(side), 0.09, 0.015),
            limb(thigh(side), shin(side), 0.13, 0.02), limb(shin(side), foot(side), 0.12, 0.02),
        ) + Digit.entries.map {
            // The root of the thumb is buried in the palm.
            val first = if (it == Digit.THUMB) 2 else 1
            limb(knuckle(side, it, first), knuckle(side, it, first + 1), 0.014, 0.005)
        }
    }

    private fun place(v: Int) = Vec3(BODY.places[v * 3].toDouble(), BODY.places[v * 3 + 1].toDouble(), BODY.places[v * 3 + 2].toDouble())
    private fun List<Vec3>.middle() = reduce(Vec3::plus) * (1.0 / size)

    /** The cloth round the middle of a limb. */
    private fun Slice.vertices() = (0 until BODY.vertices).filter {
        val p = place(it) - middle
        val up = p dot along
        // The cloth between the thighs belongs to both legs.
        place(it).x * bone.side!!.sign > 0.025 && abs(up) < max(0.012, (to - from).length * 0.12) && (p - along * up).length < radius
    }.also { assertTrue(it.size >= 12, "$name has only ${it.size} vertices round the middle of its bone") }

    @Test
    fun `the sculpted limbs lie round their own bones`() {
        for (slice in slices) {
            val off = slice.vertices().map(::place).middle() - slice.middle
            val aside = (off - slice.along * (off dot slice.along)).length
            assertTrue(aside < slice.slack, "${slice.name} lies ${"%.1f".format(aside * 1000)} mm beside its bone")
        }
    }

    @Test
    fun `cloth round a limb goes where its bone goes and never follows the other side`() {
        // Every joint differs from its twin, or a swap would hide.
        val pose = BIND.copy().apply {
            pelvis = Vec3(0.03, -0.1, 0.0)
            this[Bone.UPPER_ARM_R] = turnX(70.0) * BIND[Bone.UPPER_ARM_R]
            this[Bone.UPPER_ARM_L] = turnX(-45.0) * BIND[Bone.UPPER_ARM_L]
            this[Bone.FOREARM_R] = turnX(80.0)
            this[Bone.FOREARM_L] = turnX(110.0)
            this[Bone.THIGH_R] = turnX(60.0) * BIND[Bone.THIGH_R]
            this[Bone.THIGH_L] = turnX(-10.0) * BIND[Bone.THIGH_L]
            this[Bone.SHIN_R] = turnX(-80.0)
            this[Bone.SHIN_L] = turnX(-20.0)
        }
        val man = solve(pose)
        val out = palette(pose)
        for (slice in slices) {
            val chosen = slice.vertices()
            for (v in chosen) for (k in 0..3) if (BODY.weights[v * 4 + k] > 0) {
                val joint = BODY.joints[v * 4 + k]
                val side = (if (joint < Bone.entries.size) Bone.entries[joint] else Helper.entries[joint - Bone.entries.size].at).side
                assertTrue(side == null || side == slice.bone.side, "${slice.name} follows joint $joint of the other side")
            }
            val carried = chosen.map { v ->
                val p = place(v)
                (0..3).map { k ->
                    val o = BODY.joints[v * 4 + k] * JOINT_FLOATS
                    Vec3(
                        out[o] * p.x + out[o + 4] * p.y + out[o + 8] * p.z + out[o + 12],
                        out[o + 1] * p.x + out[o + 5] * p.y + out[o + 9] * p.z + out[o + 13],
                        out[o + 2] * p.x + out[o + 6] * p.y + out[o + 10] * p.z + out[o + 14],
                    ) * BODY.weights[v * 4 + k].toDouble()
                }.reduce(Vec3::plus)
            }.middle()
            val rigid = man[slice.bone] * (bind[slice.bone].inverse() * chosen.map(::place).middle())
            assertEquals(0.0, (carried - rigid).length, 0.005, "${slice.name} is left behind")
        }
    }
}

package app.sherdil.actors.rig

import app.sherdil.actors.rig.tools.PARTS
import kotlin.math.abs
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The contact sockets against the tread the phone will draw. */
class BootTest {
    private fun Shape.points(chosen: IntArray = indices) = chosen.distinct().map { Vec3(positions[it * 3].toDouble(), positions[it * 3 + 1].toDouble(), positions[it * 3 + 2].toDouble()) }
    private fun rubber(side: Side, pose: Pose) = PARTS.getValue("boot " + side.name.lowercase()).let { it.shape(pose).points(it.parts.getValue(Surface.RUBBER)) }

    /** How far a marker is from the lowest tread, up or down, and from the end of what touches the ground. */
    private fun off(marker: Vec3, tread: List<Vec3>, end: Double) = max(abs(marker.y - tread.minOf { it.y }) / 0.003, abs(marker.z - end) / 0.015)

    @Test
    fun `heel and toe markers lie on the tread`() {
        for (side in Side.entries) {
            val man = solve(Pose())
            val tread = rubber(side, Pose())
            val touching = tread.filter { it.y < 0.002 }
            val (front, back) = touching.minOf { it.z } to touching.maxOf { it.z }
            println("Boot $side touches from %.0f mm behind the ankle to %.0f mm ahead. Markers at %.0f and %.0f".format(back * 1000, -front * 1000, man[heel(side)].at.z * 1000, -man[toeTip(side)].at.z * 1000))
            assertTrue(off(man[heel(side)].at, tread, back) <= 1.0 && off(man[toeTip(side)].at, tread, front) <= 1.0)
            assertTrue(off(man[foot(side)].at, tread, back) > 1.0, "a marker at the ankle must fail")
            val ball = (back - man[toe(side)].at.z) / (tread.maxOf { it.z } - tread.minOf { it.z })
            assertTrue(ball in 0.62..0.75, "the toes bend at $ball of the sole")
        }
    }

    @Test
    fun `the forefoot stays flat while the heel comes up`() {
        for (up in listOf(0.0, 15.0, 30.0, 50.0)) {
            val pose = Pose().apply { pelvis = Vec3(0.0, -0.05, 0.0) }
            val miss = pose.plantFoot(Side.RIGHT, Frame(Vec3(0.09, 0.0, 0.0)), heelUp = up)
            val man = solve(pose)
            val tread = rubber(Side.RIGHT, pose)
            val toes = tread.filter { it.z < man[Bone.TOE_R].at.z - 0.03 }
            println("Heel up %.0f: heel %.0f mm high, toes from %.1f mm, lowest rubber %.1f mm".format(up, man[Socket.HEEL_R].at.y * 1000, toes.minOf { it.y } * 1000, tread.minOf { it.y } * 1000))
            assertTrue(miss.metres < 0.003, "$miss")
            assertEquals(0.0, toes.minOf { it.y }, 0.003)
            assertTrue(tread.minOf { it.y } > -0.008, "the tread sinks into the ground")
            assertEquals(0.0, man[Socket.TOE_R].at.y, 0.003)
            assertTrue(man[Socket.HEEL_R].at.y >= 0.19 * kotlin.math.sin(Math.toRadians(up)) - 0.01)
        }
    }
}

package app.sherdil.actors.rig

import kotlin.math.ceil
import kotlin.test.Test
import kotlin.test.assertTrue

/** What a player would see: a knee, a lifted boot and an elbow that went astray at c3eee17. */
class ReachDefectTest {
    @Test
    fun `a man lying down can straighten and draw up his leg without being told where the knee goes`() {
        for (side in Side.entries) for (lie in listOf(-90.0, 90.0)) for (far in listOf(0.80, 0.65)) {
            val pose = Pose().apply { pelvis = Vec3(0.0, -0.8, 0.0); this[Bone.PELVIS] = turnX(lie) }
            val ankle = pose.frame(Bone.PELVIS) * (thigh(side).offset - Vec3.UP * far)
            // The same leg finds it when the pole turns with the pelvis, so the mark is within its travel.
            assertTrue(pose.copy().reachAnkle(side, ankle, turnX(lie) * kneePole(side)) < 0.002)
            val gap = pose.reachAnkle(side, ankle)
            assertTrue(gap < 0.002, "$side, lying at $lie, ankle $far away: %.1f mm short".format(gap * 1000))
        }
    }

    @Test
    fun `a boot lifted ahead to just under the hip keeps its knee up`() {
        for (side in Side.entries) {
            val ankle = thigh(side).rest + Vec3(0.0, -0.05, -0.65)
            assertTrue(Pose().reachAnkle(side, ankle, Vec3.UP) < 0.002, "within travel with the knee up")
            val gap = Pose().reachAnkle(side, ankle)
            assertTrue(gap < 0.002, "$side: %.1f mm short".format(gap * 1000))
        }
    }

    @Test
    fun `an elbow keeps pace with a hand going over the shoulder to the pack`() {
        for (side in Side.entries) {
            val way = listOf(Vec3(0.25, 1.62, -0.12), Vec3(0.18, 1.62, 0.05), Vec3(0.10, 1.52, 0.17)).map { Vec3(it.x * side.sign, it.y, it.z) }
            for ((from, to) in way.zipWithNext()) {
                val steps = ceil((to - from).length * 1000).toInt()
                var last: Vec3? = null
                var most = 0.0
                for (i in 0..steps) {
                    val pose = Pose()
                    pose.reachWrist(side, mix(from, to, i.toDouble() / steps))
                    val elbow = solve(pose)[forearm(side)].at
                    last?.let { most = maxOf(most, (elbow - it).length); assertTrue((elbow - it).length < 0.010, "$side: %.1f mm of elbow for 1 mm of hand, step $i of $steps".format((elbow - it).length * 1000)) }
                    last = elbow
                }
                println("Over the shoulder, $side: %.1f mm of elbow for 1 mm of hand at most".format(most * 1000))
            }
        }
    }
}

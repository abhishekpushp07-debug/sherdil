package app.sherdil.actors.rig

import app.sherdil.actors.rig.tools.GAITER_FIELD
import app.sherdil.actors.rig.tools.JACKET
import kotlin.math.ceil
import kotlin.math.min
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
    fun `an elbow keeps pace with a wrist that passes close by its own shoulder`() {
        var most = 0.0
        var where = ""
        for (side in Side.entries) {
            val shoulder = upperArm(side).rest
            for (near in listOf(0.06, 0.09, 0.12, 0.15)) for (across in listOf(Vec3.RIGHT, Vec3.UP, Vec3.FORWARD, Vec3(0.6, 0.0, -0.8), Vec3(0.0, 0.7, -0.7))) for (off in listOf(Vec3(0.0, 0.0, -1.0), Vec3(-side.sign * 1.0, 0.0, 0.0), Vec3(-side.sign * 0.6, 0.5, -0.6))) {
                val away = (off - across * ((off dot across) / (across dot across))).let { if (it.length < 0.1) return@let null else it.unit() } ?: continue
                var last: Vec3? = null
                for (i in -400..400) {
                    val wrist = shoulder + away * near + across.unit() * (i * 0.0005)
                    // Inside his own chest or neck no wrist can be, and there the aim has to turn over somewhere.
                    if (min(JACKET.at(wrist), GAITER_FIELD.at(wrist)) < 0.02) { last = null; continue }
                    val pose = Pose()
                    pose.reachWrist(side, wrist)
                    val elbow = solve(pose)[forearm(side)].at
                    last?.let { val far = (elbow - it).length; if (far > most) { most = far; where = "$side, $near m from the joint, moving along $across beside $off, at ${i * 0.5} mm" } }
                    last = elbow
                }
            }
        }
        println("Near the shoulder: %.1f mm of elbow for half a millimetre, $where".format(most * 1000))
        assertTrue(most < 0.006, "%.1f mm of elbow for half a millimetre of wrist".format(most * 1000))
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

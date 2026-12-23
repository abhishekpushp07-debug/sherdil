package app.sherdil.game.night

import app.sherdil.actors.rig.JOINT_FLOATS
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.joint
import app.sherdil.firstnight.STAIR_FOOT
import java.io.DataOutputStream
import java.io.File
import java.nio.FloatBuffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SignalDescentPoseTest {
    private fun capture(record: (DataOutputStream, DataOutputStream) -> Unit) {
        val report = File("build/reports/signal-descent.bin")
        requireNotNull(report.parentFile).mkdirs()
        val flight = report.resolveSibling("signal-flight.bin")
        DataOutputStream(report.outputStream().buffered()).use { exit ->
            DataOutputStream(flight.outputStream().buffered()).use { steps -> record(exit, steps) }
        }
    }

    private fun FloatBuffer.boot(socket: Socket): Vec3 {
        val point = socket.rest.at
        fun axis(i: Int): Double {
            val j = socket.bone.joint * JOINT_FLOATS + i
            return point.x * get(j) + point.y * get(j + 4) + point.z * get(j + 8) + get(j + 12)
        }
        return Vec3(axis(0), axis(1), axis(2))
    }

    @Test fun stepOntoSnowWithoutPullingEitherFootBackUnderTheStairs() {
        val boots = listOf(Socket.HEEL_L, Socket.TOE_L, Socket.HEEL_R, Socket.TOE_R)
        var largest = .0
        var frame = 0
        var descending = 0
        capture { out, steps ->
            // Leave the roof at both paces, with and without a pause. Each
            // arrives at the last tread on a different walking phase.
            for (pause in listOf(0, 20)) for (speed in listOf(.50, .85)) {
                val game = NightSession()
                val world = game.world
                val man = world.soldier
                man.pos = STAIR_FOOT
                val patrol = PatrolStart(game)
                val camera = ChaseCamera().apply { resize(960, 540) }
                val recorder = NightRouteRecorder(patrol)
                fun tick() {
                    val rise = man.raised
                    assertTrue("Blocked at ${man.pos}", world.tick < 300)
                    assertEquals(1, game.frame((world.tick + 1) * 33_333_334L))
                    camera.follow(world)
                    if (man.raised < rise) recorder.write(steps, camera, ++descending, climbing = true)
                }
                game.frame(0L)
                game.move(-.85, .0, .0)
                while (man.pos.x > 84.08) tick()
                assertEquals(3.0, man.raised, .0)
                game.move(.0, .0, .0)
                repeat(pause) { tick() }
                game.move(speed, .0, .0)
                while (man.raised > .15) tick()
                var previous = emptyList<Vec3>()
                var arrived = false
                repeat(18) {
                    val draw = patrol.pose(man.id).matrices(world)
                    val feet = boots.map { draw.boot(it) }
                    if (man.raised == .0 && !arrived) {
                        largest = maxOf(largest, feet.indices.maxOf { (feet[it] - previous[it]).length })
                        arrived = true
                    }
                    recorder.write(out, camera, ++frame, climbing = true)
                    previous = feet
                    tick()
                }
                assertTrue("Did not reach snow", arrived)
            }
        }
        assertEquals("Four full descents", 4 * 60, descending)
        assertTrue("Boot moved $largest m in the landing tick", largest < .20)
    }
}

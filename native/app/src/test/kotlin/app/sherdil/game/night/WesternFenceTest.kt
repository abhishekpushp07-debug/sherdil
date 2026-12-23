package app.sherdil.game.night

import app.sherdil.firstnight.ChowkiId
import app.sherdil.rules.*
import java.io.DataOutputStream
import java.io.File
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.*
import org.junit.Test

/** N040.20. Reach the attackers' side from the real spawn. Follow the closed
 * ridge around its southern end and look back at the same posts from inside. */
class WesternFenceTest {
    private val patrol = PatrolStart()
    private val game = patrol.session
    private val world = game.world
    private val man = world.soldier
    private val camera = ChaseCamera().apply { resize(960, 540) }
    private val recorder = NightRouteRecorder(patrol)
    private var tape: DataOutputStream? = null
    private var frame = 0

    @Test fun roundTheSouthEndWithoutOpeningOrCuttingAwayTheGate() {
        val file = File("build/reports/fence.bin")
        requireNotNull(file.parentFile).mkdirs()
        game.frame(0)
        walk(2.5, 138.0)
        walk(2.5, 120.2)
        camera.turn(heading() - camera.yawDegrees, .0)
        repeat(15) { tick() }
        DataOutputStream(file.outputStream().buffered()).use { out ->
            tape = out
            repeat(25) { tick() }
            posts(approach = true)
            walk(2.5, 138.0)
            walk(10.1, 138.0)
            walk(10.1, 120.2)
            assertTrue("No time to settle after frame $frame", frame <= 345)
            while (frame < 360) tick()
            posts(approach = false)
            tape = null
        }
        // Only the original three-metre opening becomes passable on burnout.
        // Keep this adverse comparison off the recorded world.
        val open = world.copy().also { it.removeCover(ChowkiId.WEST_FENCE) }
        for (z in listOf(116.0, 117.0, 118.0, 119.0, 120.0)) {
            val start = Vec2(3.0, z)
            val step = Vec2(4.0, .0)
            assertTrue(slide(world, start, step).bumped)
            assertEquals(z !in 117.0..119.0, slide(open, start, step).bumped)
        }
    }

    private fun walk(x: Double, z: Double) {
        // A new push latches the current camera basis until the stick is centred.
        val goal = Vec2(x, z)
        val start = world.tick
        val yaw = Math.toRadians(camera.yawDegrees)
        while (distance(man.pos, goal) > .08) {
            assertTrue("Blocked at ${man.pos} toward $goal", world.tick - start < 580)
            val move = (goal - man.pos) * (.85 / distance(man.pos, goal))
            game.move(move.x * cos(yaw) + move.y * sin(yaw),
                move.x * sin(yaw) - move.y * cos(yaw), camera.yawDegrees)
            tick()
        }
        game.move(.0, .0, camera.yawDegrees)
    }

    // Swing through north at the tip. Keep the eye on the same side as the
    // player, centred between the two end posts at either observation point.
    private fun heading(): Double {
        val across = ((man.pos.x - 2.5) / 7.6).coerceIn(.0, 1.0)
        val side = 1 - 2 * across * across * (3 - 2 * across)
        val near = ((138.0 - man.pos.y) / 17.8).coerceIn(.0, 1.0)
        return side * (15 + 89 * near * near)
    }

    private fun tick() {
        val before = man.pos
        assertEquals(1, game.frame((world.tick + 1) * 33_333_334L))
        assertEquals(Status.PLAYING, world.status)
        val out = tape ?: return
        frame++
        val swing = Math.IEEEremainder(heading() - camera.yawDegrees, 360.0)
        assertTrue("Jump at $frame", abs(swing) < 2 && distance(before, man.pos) <= .141)
        camera.turn(swing, .0)
        camera.follow(world)
        for (id in listOf(204L, 205L, ChowkiId.WEST_FENCE)) {
            assertTrue("Missing $id at $frame", camera.showPiece(id, world))
        }
        recorder.write(out, camera, frame)
    }

    private fun posts(approach: Boolean) {
        assertEquals(Gait.STILL, man.gait)
        assertEquals(approach, man.pos.x < 5.0)
        assertTrue(abs(camera.eyeZ - 118.0) < .25)
        val lane = if (approach) 160f..420f else 540f..800f
        for (index in 0..7) {
            val z = 116.64 + index * 2.72 / 7
            for (height in listOf(.10, .88)) {
                val point = camera.project(5.7, snowHeight(z) + height, z)
                assertTrue("Post $index at $point on $frame",
                    point.depth > 0 && point.x in lane && point.y in 240f..420f)
            }
        }
        println("Fence frame=$frame tick=${world.tick} at=${man.pos} bearing=${camera.yawDegrees}")
    }
}

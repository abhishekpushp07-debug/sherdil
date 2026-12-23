package app.sherdil.game.night

import app.sherdil.firstnight.Floor
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.STAIR_FOOT
import app.sherdil.rules.Event
import app.sherdil.rules.Status
import app.sherdil.rules.Surface
import app.sherdil.rules.fingerprint
import java.io.DataOutputStream
import java.io.File
import kotlin.math.asin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RailTurnTest {
    @Test fun turnOnTheSixthTreadThenFinishTheFlight() {
        val game = NightSession()
        val world = game.world
        val man = world.soldier
        man.pos = STAIR_FOOT // Fixture before tick zero. Walk the entire ascent.
        val recorder = NightRouteRecorder(PatrolStart(game))
        var time = 0L
        game.frame(time)
        fun tick(right: Double) {
            game.move(right, 0.0, 0.0)
            time += 33_333_334L
            assertEquals(1, game.frame(time))
            assertEquals(Status.PLAYING, world.status)
        }
        repeat(30) { tick(-.85) }
        val contact = world.events.filterIsInstance<Event.Step>().single { it.who == man.id }
        assertEquals(Surface.WOOD, contact.surface)
        assertEquals(1.5, contact.raised, .00001)
        repeat(6) {
            tick(.0)
            assertEquals(Floor.OUTSIDE, Night.of(world).floor)
            assertEquals(87.60, man.pos.x, .00001)
            assertEquals(98.05, man.pos.y, .00001)
            assertEquals(1.5, man.raised, .00001)
            assertTrue(world.events.none { it is Event.Step && it.who == man.id })
        }

        game.pause()
        val paused = world.fingerprint()
        val camera = ChaseCamera().apply {
            resize(960, 540)
            turn(253.0 - yawDegrees, -25.0 + 180.0 / 19.0)
        }
        val tape = File("build/reports/rail.bin")
        requireNotNull(tape.parentFile).mkdirs()
        DataOutputStream(tape.outputStream().buffered()).use { out ->
            for (frame in 1..40) {
                camera.turn(252.0 + frame - camera.yawDegrees, .0)
                camera.follow(world)
                assertEquals(-25.0, Math.toDegrees(asin(camera.forwardY)), .0001)
                assertTrue(camera.showPiece(-1L, world))
                // Frame both exposed ends of the same five boards. The renderer
                // separately probes their visible pixels against scene depth.
                for (level in 5..9) for (side in listOf(-.4, .4)) {
                    val p = camera.project(88.2 - (level - .5) * .1, 4.0 + .25 * level, 98.05 + side)
                    assertTrue("Tread $level, view $frame: $p", p.depth > 0 && p.y in 15f..525f &&
                        (p.x - 480) * side < -12 && p.x in 15f..945f)
                }
                recorder.write(out, camera, frame, climbing = true)
                assertEquals(paused, world.fingerprint())
            }
        }
        time += 2_000_000_000L
        assertEquals(0, game.frame(time))
        assertEquals(paused, world.fingerprint())
        repeat(30) { tick(-.85) }
        assertEquals(Floor.ROOF, Night.of(world).floor)
        assertEquals(3.0, man.raised, .00001)
        assertEquals(87.0, man.pos.x, .00001)
    }
}

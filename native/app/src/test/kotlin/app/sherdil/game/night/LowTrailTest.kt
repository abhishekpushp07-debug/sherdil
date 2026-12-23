package app.sherdil.game.night

import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.distance
import java.io.DataOutputStream
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class LowTrailTest {
    @Test fun crawlUphillAndStandAgainOnTheFirstPatrol() {
        val game = NightSession()
        val patrol = PatrolStart(game)
        val camera = ChaseCamera().apply { resize(960, 540) }
        val recorder = NightRouteRecorder(patrol)
        val world = game.world
        val man = world.soldier
        val file = File("build/reports/low-trail.bin")
        requireNotNull(file.parentFile).mkdirs()
        var crawl = .0
        var steps = 0
        val rounds = requireNotNull(man.gun).rounds
        game.frame(0L)
        DataOutputStream(file.outputStream().buffered()).use { tape ->
            for (frame in 1..330) {
                val time = frame * 33_333_334L
                when (frame) {
                    23, 122, 170 -> game.pressStance(3, time / 1_000_000L)
                    39, 125, 173 -> game.releaseStance(3, time / 1_000_000L, true)
                }
                val was = man.pos
                val approaching = was.y > 116.42
                if (approaching) game.move(.185, 1.0, .0) else {
                    game.move(.0, .0, .0)
                    game.cover(frame < 295)
                }
                assertEquals(1, game.frame(time))
                assertEquals(Status.PLAYING, world.status)
                if (frame in 55..124) {
                    assertEquals(Stance.PRONE, man.stance)
                    crawl += distance(man.pos, was)
                    steps++
                }
                if (frame in 150..170) assertEquals(Stance.CROUCH, man.stance)
                if (frame in 188..205) assertEquals(Stance.STAND, man.stance)
                fun ease(at: Int, span: Int) = ((frame - at).toDouble() / span).coerceIn(.0, 1.0).let {
                    it * it * (3 - 2 * it)
                }
                val yaw = -25.0 - 48 * ease(5, 84) + 57 * ease(92, 115) - 15 * ease(228, 80)
                camera.turn(yaw - camera.yawDegrees, .0)
                camera.follow(world)
                recorder.write(tape, camera, frame)
            }
        }
        assertEquals(70, steps)
        assertTrue("Crawled $crawl m", crawl > 1.2)
        assertTrue("Reached ${man.pos}", man.pos.y in 116.1..116.5)
        assertTrue(game.playerShots > 0)
        assertEquals(game.playerShots, rounds - requireNotNull(man.gun).rounds)
    }
}

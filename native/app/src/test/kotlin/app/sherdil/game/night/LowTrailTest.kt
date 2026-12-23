package app.sherdil.game.night

import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import java.io.DataOutputStream
import java.io.File
import java.io.OutputStream
import org.junit.Assert.*
import org.junit.Test

class LowTrailTest {
    @Test fun crawlUphillAndStandAgainOnTheFirstPatrol() {
        val game = NightSession()
        val patrol = PatrolStart(game)
        val camera = ChaseCamera().apply { resize(960, 540) }
        val recorder = NightRouteRecorder(patrol)
        val reverse = NightSession()
        val rear = ChaseCamera().apply { resize(960, 540) }
        val second = NightRouteRecorder(PatrolStart(reverse))
        val discard = DataOutputStream(OutputStream.nullOutputStream())
        var differentCutaways = 0
        val world = game.world
        val man = world.soldier
        val file = File("build/reports/low-trail.bin")
        requireNotNull(file.parentFile).mkdirs()
        var crawl = .0
        var steps = 0
        val rounds = requireNotNull(man.gun).rounds
        game.frame(0L)
        reverse.frame(0L)
        DataOutputStream(file.outputStream().buffered()).use { tape ->
            for (frame in 1..330) {
                val time = frame * 33_333_334L
                val was = man.pos
                val approaching = was.y > 116.42
                // The same world-space tape goes to both sessions. Only the
                // rendering and cover cutaways see the opposing look angles.
                fun step(session: NightSession) {
                    when (frame) {
                        23, 122, 170 -> session.pressStance(3, time / 1_000_000L)
                        39, 125, 173 -> session.releaseStance(3, time / 1_000_000L, true)
                    }
                    if (approaching) session.move(.185, 1.0, .0) else {
                        session.move(.0, .0, .0)
                        session.cover(frame < 295)
                    }
                    assertEquals(1, session.frame(time))
                }
                step(game)
                step(reverse)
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
                rear.turn(yaw + 180.0 - rear.yawDegrees, .0)
                rear.follow(reverse.world)
                second.write(discard, rear, frame)
                assertEquals(180.0, (rear.yawDegrees - camera.yawDegrees).mod(360.0), 1e-8)
                if (world.cover.any { camera.showPiece(it.id, world) != rear.showPiece(it.id, reverse.world) }) {
                    differentCutaways++
                }
                assertEquals("Position on $frame", man.pos, reverse.world.soldier.pos)
                assertEquals("Ammunition on $frame", man.gun?.rounds, reverse.world.soldier.gun?.rounds)
                assertEquals("Shots on $frame", game.lastShot, reverse.lastShot)
                assertEquals("Combat state on $frame", world.fingerprint(), reverse.world.fingerprint())
            }
        }
        assertEquals(70, steps)
        assertTrue("Both lenses saw the same cover for the entire take", differentCutaways > 0)
        assertTrue("Crawled $crawl m", crawl > 1.2)
        assertTrue("Reached ${man.pos}", man.pos.y in 116.1..116.5)
        assertTrue(game.playerShots > 0)
        assertEquals(game.playerShots, reverse.playerShots)
        assertEquals(game.enemyShots, reverse.enemyShots)
        assertEquals(game.playerShots, rounds - requireNotNull(man.gun).rounds)
        println("Opposite views differ on $differentCutaways ticks, shots=${game.playerShots}, " +
            "rounds=${man.gun?.rounds}, fingerprint=${world.fingerprint()}")
    }
}

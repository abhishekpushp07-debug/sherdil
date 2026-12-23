package app.sherdil.game.night

import app.sherdil.rules.*
import java.io.DataOutputStream
import java.io.File
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

/** A 12-second view of the one-shot cover hold in YardExposureTest. */
class YardPassTest {
    private fun step(game: NightSession, tick: Int) {
        val time = tick * 33_333_334L
        when (tick) {
            23, 122, 170 -> game.pressStance(3, time / 1_000_000L)
            39, 125, 173 -> game.releaseStance(3, time / 1_000_000L, true)
        }
        if (game.playerShots > 0 && game.autoFire) game.toggleAutoFire()
        if (game.world.soldier.pos.y > 116.42) game.move(.185, 1.0, .0) else {
            game.move(.0, .0, .0)
            game.cover(tick < 295 || game.playerShots > 0)
        }
        assertEquals(1, game.frame(time))
    }

    @Test fun oneContinuousLookDragFollowsTheGuardPastTheMiddleSandbags() {
        val game = NightSession()
        val reference = NightSession()
        val world = game.world
        val man = world.soldier
        val recorder = NightRouteRecorder(PatrolStart(game))
        val camera = ChaseCamera().apply { resize(960, 540) }
        // FieldControls uses the HUD's 720-unit short side. Each coordinate is .75 display pixels.
        val controls = FieldControls(1280f, 720f)
        val finger = FieldTouch(Control.LOOK, 861f, 115f, null, .75f)
        val file = File("build/reports/yard-pass.bin")
        requireNotNull(file.parentFile).mkdirs()
        var closest = Double.POSITIVE_INFINITY
        var narrowest = Double.POSITIVE_INFINITY
        var viewCount = 0
        game.frame(0L)
        reference.frame(0L)
        DataOutputStream(file.outputStream().buffered()).use { out ->
            for (tick in 1..1117) {
                step(game, tick)
                step(reference, tick)
                if (tick == 310) {
                    assertEquals(1, game.playerShots)
                    assertEquals(102L, game.lastShot?.target)
                }
                if (tick in 716..1106) {
                    fun ease(start: Int, end: Int): Float {
                        val t = ((tick - start).toFloat() / (end - start)).coerceIn(0f, 1f)
                        return t * t * (3 - 2 * t)
                    }
                    val x = finger.x + 325f * ease(716, 934) - 540f * ease(936, 1106)
                    val y = finger.y + 305f * (ease(806, 977) - ease(1008, 1106))
                    assertTrue(x in 640f..1280f && y in 0f..720f)
                    if (tick == 716) assertEquals(Control.LOOK, controls.controlAt(x, y, game))
                    if (tick == 1106) assertFalse(controls.release(finger, x, y, game, camera))
                    else controls.look(finger, x, y, camera)
                }
                camera.follow(world)
                if (tick < 758) continue
                assertEquals(tick.toLong(), world.tick)
                assertEquals(Status.PLAYING, world.status)
                assertEquals(Guard.DUCKED, man.guard)
                assertEquals(201L, man.shelter?.cover)
                assertEquals(1, game.playerShots)
                assertEquals(0, game.enemyShots)
                assertTrue(abs(man.pos.x - 84.0) < .01 && abs(man.pos.y - 116.36) < .01)
                val near = requireNotNull(world.foe(101L))
                val far = requireNotNull(world.foe(102L))
                for (guard in world.foes) {
                    if (guard == far && tick !in 915..945) continue
                    val point = camera.projectFigure(guard)
                    assertTrue("Hidden guard ${guard.id} at $tick", guard.hostile && guard.id in world.visible)
                    assertTrue("Clipped guard ${guard.id} at $tick", point.depth > 0 &&
                        point.x in 18f..942f && point.y in 70.5f..477f)
                }
                closest = minOf(closest, distance(man.pos, near.pos))
                narrowest = minOf(narrowest, distance(near.pos, far.pos))
                if (tick % 30 == 0) assertEquals(reference.world.fingerprint(), world.fingerprint())
                recorder.write(out, camera, tick)
                viewCount++
            }
        }
        assertEquals(360, viewCount)
        assertTrue(closest in 2 * BODY_RADIUS..1.5 && narrowest in 2 * BODY_RADIUS..1.5)
        assertEquals(reference.world.fingerprint(), world.fingerprint())
        println("758–1117, closest guard $closest m, pair $narrowest m, ${world.fingerprint()}")
    }
}

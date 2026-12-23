package app.sherdil.game.night

import app.sherdil.ai.fight.BlindShot
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.*
import java.io.DataOutputStream
import java.io.File
import org.junit.Assert.*
import org.junit.Test

/** N040.07. Natural reactions to the same opening sound. No authored shots or world edits. */
class YardExposureTest {
    private class GuardHistory {
        var warned = 0
        var watched = 0
        var firstShot = 0
        var aimed = 0
        var blind = 0
    }

    private class Take {
        val guards = mapOf(101L to GuardHistory(), 102L to GuardHistory())
        var noise = 0
        var firstHit = 0
        var damage = .0
    }

    private fun approach(duck: Boolean, tape: DataOutputStream? = null): Take {
        val game = NightSession()
        val world = game.world
        val man = world.soldier
        val start = man.hp
        val take = Take()
        val recorder = NightRouteRecorder(PatrolStart(game))
        val camera = ChaseCamera().apply { resize(960, 540) }
        game.frame(0L)
        for (tick in 1..1800) {
            if (world.status != Status.PLAYING) break
            val time = tick * 33_333_334L
            // LowTrailTest up to first fire. Then tap fire off and either stay up or hold cover.
            when (tick) {
                23, 122, 170 -> game.pressStance(3, time / 1_000_000L)
                39, 125, 173 -> game.releaseStance(3, time / 1_000_000L, true)
            }
            if (game.playerShots > 0 && game.autoFire) game.toggleAutoFire()
            if (man.pos.y > 116.42) game.move(.185, 1.0, .0) else {
                game.move(.0, .0, .0)
                game.cover(tick < 295 || duck && game.playerShots > 0)
            }
            assertEquals(1, game.frame(time))
            if (tick >= 330) {
                assertEquals(201L, man.shelter?.cover)
                assertEquals(if (duck) Guard.DUCKED else Guard.PEEKING, man.guard)
            }
            if (tape != null) {
                fun ease(at: Int, span: Int) = ((tick - at).toDouble() / span).coerceIn(.0, 1.0).let {
                    it * it * (3 - 2 * it)
                }
                val yaw = -25.0 - 48 * ease(5, 84) + 57 * ease(92, 115) - 15 * ease(228, 80)
                camera.turn(yaw - camera.yawDegrees, .0)
                camera.follow(world)
                // Retain both original crossings and any close pass shifted by contact resolution.
                val close = world.foes.any { a -> a.hostile && (distance(a.pos, man.pos) < 1.5 ||
                    world.foes.any { b -> b.id > a.id && b.hostile && distance(a.pos, b.pos) < 1.5 }) }
                if (tick == 310 || tick == 315 || tick in 915..945 || tick in 979..991 || close) {
                    recorder.write(tape, camera, tick)
                }
            }
            // Read a copy, as looking up a newly spawned sentry can allocate a memory.
            val senses = world.parts.values.filterIsInstance<Senses>().single().copy()
            for ((id, guard) in take.guards) {
                if (id in game.warnings && guard.warned == 0) guard.warned = tick
                if (senses[id].seesNow && guard.watched == 0) guard.watched = tick
            }
            for (shot in world.events.filterIsInstance<Event.Shot>()) {
                if (shot.who == man.id) {
                    assertEquals(102L, shot.target)
                    take.noise = tick
                    for (id in take.guards.keys) {
                        assertNotNull(senses[id].heard)
                        assertTrue(id in game.warnings)
                    }
                } else {
                    assertEquals(man.id, shot.target)
                    val guard = take.guards.getValue(shot.who)
                    if (guard.firstShot == 0) guard.firstShot = tick
                    assertTrue("No warning for ${shot.who} at $tick", shot.who in game.warnings)
                    if (world.events.any { it is BlindShot && it.who == shot.who }) guard.blind++ else guard.aimed++
                }
            }
            if (take.firstHit == 0 && man.hp < start) take.firstHit = tick
        }
        assertEquals(1, game.playerShots)
        assertEquals(game.enemyShots, take.guards.values.sumOf { it.aimed + it.blind })
        take.damage = start - man.hp
        for ((id, guard) in take.guards) {
            println("Duck $duck, guard $id, warning ${guard.warned}, sight ${guard.watched}, first shot " +
                "${guard.firstShot}, aimed ${guard.aimed}, blind ${guard.blind}, first loss ${take.firstHit}")
            assertEquals(take.noise, guard.warned)
            assertTrue(guard.watched > guard.warned)
        }
        return take
    }

    @Test fun oneShotDrawsThePatrolAndCoverDelaysDetection() {
        val exposed = approach(duck = false)
        val file = File("build/reports/yard-exposure.bin")
        requireNotNull(file.parentFile).mkdirs()
        val low = DataOutputStream(file.outputStream().buffered()).use { approach(duck = true, tape = it) }
        assertEquals(310, exposed.noise)
        assertEquals(exposed.noise, low.noise)
        for ((id, guard) in low.guards) {
            val open = exposed.guards.getValue(id)
            assertTrue(guard.watched > open.watched)
            assertTrue(open.firstShot == 0 || open.firstShot > open.warned)
        }
        val first = exposed.guards.values.map { it.firstShot }.filter { it > 0 }.min()
        assertTrue(first < low.guards.values.minOf { it.watched })
        assertTrue(exposed.guards.values.any { it.aimed > 0 })
        assertTrue(exposed.firstHit >= first && exposed.damage > .0)
        assertTrue(low.firstHit == 0 || low.firstHit > first)
    }
}

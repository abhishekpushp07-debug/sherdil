package app.sherdil.game.night

import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class SentryPassTest {
    @Test fun theRespondingGuardGetsPastTheOccupiedSandbagsWithoutCrossingTheSoldier() {
        val game = NightSession()
        val world = game.world
        val man = world.soldier
        val guard = requireNotNull(world.foe(101L))
        val partner = requireNotNull(world.foe(102L))
        var nearestPair = Double.POSITIVE_INFINITY
        var closest = Double.POSITIVE_INFINITY
        var near = 0
        var cleared = false
        var approach = false
        var previous = guard.pos
        game.frame(0L)
        for (frame in 1..1200) {
            val time = frame * 33_333_334L
            when (frame) {
                23, 122, 170 -> game.pressStance(3, time / 1_000_000L)
                39, 125, 173 -> game.releaseStance(3, time / 1_000_000L, true)
            }
            if (game.playerShots > 0 && game.autoFire) game.toggleAutoFire()
            if (man.pos.y > 116.42) game.move(.185, 1.0, .0) else {
                game.move(.0, .0, .0)
                game.cover(frame < 295 || game.playerShots > 0)
            }
            assertEquals(1, game.frame(time))
            val gap = distance(guard.pos, man.pos)
            if (guard.hostile && partner.hostile) nearestPair = minOf(nearestPair, distance(guard.pos, partner.pos))
            if (frame > 900) {
                assertTrue(guard.hostile)
                assertEquals(Guard.DUCKED, man.guard)
                assertEquals(201L, man.shelter?.cover)
                if (gap < 1.6) {
                    near++
                    if (guard.pos.x > man.pos.x + .9) approach = true
                    assertTrue("Unnatural step at $frame", distance(previous, guard.pos) <= .121)
                    assertEquals(distance(previous, guard.pos), guard.velocity.length * DT, 1e-7)
                }
                if (approach && guard.pos.x < man.pos.x - 1.4) cleared = true
                closest = minOf(gap, closest)
            }
            previous = guard.pos
        }
        println("Sentry within 1.6 m for $near ticks, closest $closest m, pair $nearestPair m, end ${guard.pos}")
        assertTrue("The two sentries crossed at $nearestPair m", nearestPair >= 2 * BODY_RADIUS - 1e-6)
        assertEquals(1, game.playerShots)
        assertTrue("No close pass", approach && near >= 5)
        assertTrue("Walked through soldier at $closest m", closest >= 2 * BODY_RADIUS - 1e-6)
        assertTrue("Guard stuck at the soldier", cleared)
    }
}

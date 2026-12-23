package app.sherdil.game.campaign

import app.sherdil.game.night.BurstKind
import app.sherdil.game.night.PatrolStart
import kotlin.math.hypot
import org.junit.Assert.*
import org.junit.Test

class CrossingTest {
    private fun Baaz.walk(xGoal: Double, yGoal: Double) {
        repeat(165) {
            val delta = hypot(xGoal - x, yGoal - y)
            if (delta < .25) return
            assertEquals(cue, Result.LIVE, result)
            tick(Orders((xGoal - x) / delta, (yGoal - y) / delta))
        }
        error("Blocked near $x, $y")
    }

    private fun duel(): Baaz = Baaz().apply {
        walk(.0, 38.0)
        walk(goalX, goalY)
        tick(Orders(act = true))
        assertEquals(2, step)
        repeat(3) {
            walk(goalX, goalY)
            repeat(18) { tick(Orders(act = true)) }
        }
        assertEquals(3, step)
    }

    private fun Baaz.has(feature: Feature): Boolean {
        var found = false
        scene { f, _, _, _ -> if (f == feature) found = true }
        return found
    }

    @Test fun lampIsHitBeforeTheRopeAndTheFirstDuelShotIsSeparate() {
        val game = duel()
        val hp = game.hp
        val last = game.lastReport
        for (tick in 0..67) {
            assertEquals("Lamp tick $tick", tick < 16, game.has(Feature.SIGNAL))
            assertEquals("Deck tick $tick", tick < 39, game.has(Feature.BRIDGE))
            assertEquals("Gap tick $tick", tick >= 39, game.has(Feature.DANGER))
            assertEquals(hp, game.hp)
            assertSame(last, game.lastReport)
            game.tick(Orders(low = true))
        }
        repeat(70) { game.tick(Orders(low = true)) }
        assertNotSame(last, game.lastReport)
        assertEquals(hp, game.hp)
    }

    @Test fun separateShotsFinishAtTheLampAndTheRopeEvenIfThePlayerHasMoved() {
        val game = duel()
        val cast = ChapterCast(PatrolStart())
        val effects = cast.patrol.session.bursts.effects
        repeat(64) { age ->
            val low = Orders(east = if (age in 21..34) -1.0 else .0, low = true)
            cast.sync(game, low)
            val tracers = effects.filter { it.kind == BurstKind.TRACER && it.age == 0 }
            if (age == 16 || age == 39) {
                val trace = tracers.single().to
                assertEquals(if (age == 16) 80.0 else 81.32, trace.x, 1e-6)
                assertEquals(if (age == 16) 2.2 else 1.04, trace.y, 1e-6)
                assertEquals(if (age == 16) 373.0 else 369.5, trace.z, 1e-6)
                assertTrue(effects.any { it.kind == BurstKind.MISS && it.from == trace })
            } else assertTrue(tracers.isEmpty())
            assertFalse(effects.any { it.kind == BurstKind.HIT })
            game.tick(low)
        }
    }

    @Test fun crossingTheIntactDeckLiftsTheSoldierAbovePlankLevelAndBackToTheBank() {
        val game = Baaz()
        game.walk(.0, 38.0)
        game.walk(.0, 60.5)
        val cast = ChapterCast(PatrolStart())
        cast.sync(game, Orders())
        assertEquals(.27, cast.world.soldier.raised, .01)
        game.walk(.0, 64.0)
        cast.sync(game, Orders())
        assertEquals(.0, cast.world.soldier.raised, 1e-5)
    }

    @Test fun aPlayerTryingTheBrokenDeckStopsAtTheBankAndCanWalkAround() {
        val game = duel()
        repeat(42) { game.tick(Orders(low = true)) }
        game.walk(.0, 55.0)
        repeat(26) { game.tick(Orders(north = 1.0)) }
        assertTrue(game.y in 58.1..58.5)
        game.walk(-6.5, game.y)
        game.walk(-6.5, 65.0)
        assertTrue(game.y > 64.5)
        assertEquals(Result.LIVE, game.result)
    }
}

package app.sherdil.game.campaign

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

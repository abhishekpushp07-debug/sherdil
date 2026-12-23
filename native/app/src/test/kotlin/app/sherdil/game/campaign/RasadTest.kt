package app.sherdil.game.campaign

import kotlin.math.hypot
import org.junit.Assert.*
import org.junit.Test

class RasadTest {
    private fun Rasad.walkTo(east: Double, north: Double) {
        repeat(700) {
            val dx = east - x
            val dy = north - y
            val distance = hypot(dx, dy)
            if (distance < .3) return
            tick(Orders(east = dx / distance, north = dy / distance))
        }
        error("Cannot reach ($east, $north) from ($x, $y)")
    }

    private fun Rasad.waitFor(step: Int, limit: Int = 900, orders: () -> Orders = { Orders() }) {
        repeat(limit) {
            if (this.step == step) return
            assertEquals(Result.LIVE, result)
            tick(orders())
        }
        error("Still at step ${this.step}, expected $step")
    }

    private fun Rasad.escortAndClearSlide() {
        walkTo(0.0, 31.0)
        waitFor(1)
        repeat(80) { tick(Orders(act = true, low = true)) }
        assertEquals(1, step)
        walkTo(-8.0, 32.0)
        repeat(15) { tick(Orders(act = true)) }
        walkTo(0.0, 36.0)
        repeat(48) { tick(Orders(act = true, low = true)) }
        walkTo(-9.0, 35.0)
        waitFor(2)
    }

    @Test fun timelyDefenseAndLedgeApproachBringTheEntireColumnToTheDepot() {
        val game = Rasad()
        game.walkTo(-10.0, 13.0)
        repeat(25) { game.tick(Orders(act = true)) }
        game.escortAndClearSlide()
        game.walkTo(-4.0, 59.0)
        val start = game.step
        repeat(55 * 30) { game.tick(Orders(act = game.cue.startsWith("Rush"), low = true)) }
        assertEquals(start, game.step)
        game.waitFor(3, 6 * 30) { Orders(act = game.cue.startsWith("Rush"), low = true) }
        game.walkTo(10.0, 77.0)
        repeat(25) { game.tick(Orders(act = true, low = true)) }
        game.walkTo(9.0, 85.0)
        game.waitFor(4) { Orders(act = true, low = true) }
        game.walkTo(0.0, 114.0)
        assertEquals(Result.LIVE, game.result)
        repeat(35 * 30) { game.tick(Orders()) }
        assertEquals(Result.WON, game.result)
        assertEquals(3, game.stars)
        assertTrue(game.cue.contains("route card", ignoreCase = true))
    }

    @Test fun holdingTheTriggerThroughQuietWaterSpendsTheBeltBeforeTheLastRush() {
        val game = Rasad()
        game.escortAndClearSlide()
        game.walkTo(-4.0, 59.0)
        var flashes = 0
        repeat(60 * 30) {
            game.tick(Orders(act = true))
            game.scene { kind, _, _, _ -> if (kind == Feature.FIRING_GUN) flashes++ }
        }
        assertEquals(game.roundsFired, flashes)
        assertEquals(Result.LOST, game.result)
        assertEquals(2, game.step)
        assertEquals(204, game.roundsFired)
        assertTrue(game.cue.contains("mules"))
    }

    @Test fun warningsPrecedeLosingTheColumnWhenTheFordIsLeftUndefended() {
        val game = Rasad()
        game.escortAndClearSlide()
        game.walkTo(-4.0, 59.0)
        var warned = false
        repeat(60 * 30) {
            if (game.risk > 0f && game.cue.startsWith("Rush")) warned = true
            game.tick(Orders(low = true))
        }
        assertTrue(warned)
        assertEquals(Result.LOST, game.result)
        assertEquals(2, game.step)
        assertTrue(game.cue.contains("mules"))
        assertEquals(0, game.stars)
    }
}

package app.sherdil.game.campaign

import kotlin.math.hypot
import org.junit.Assert.*
import org.junit.Test

class GaonTest {
    private fun Gaon.walk(toX: Double, toY: Double, low: Boolean = true) {
        repeat(650) {
            val dx = toX - x
            val dy = toY - y
            val gap = hypot(dx, dy)
            if (gap < .18) return
            assertEquals(cue, Result.LIVE, result)
            tick(Orders(east = dx / gap, north = dy / gap, low = low))
        }
        fail("Could not reach $toX, $toY from $x, $y")
    }

    private fun Gaon.rescue() {
        for ((destinationX, destinationY) in listOf(-9.0 to 18.0, 8.0 to 26.0, -7.0 to 34.0)) {
            walk(destinationX, destinationY - 1.2)
            repeat(100) { tick(Orders(act = true, low = true)) }
        }
        assertEquals(2, step)
    }

    private fun Gaon.escort() {
        walk(-8.0, 43.0)
        walk(0.0, 52.0)
        repeat(220) { tick(Orders(low = true)) }
        assertEquals(3, step)
    }

    @Test fun quietRescueAndTimedGateDefenseBoardAllSixVillagers() {
        val chapter = Gaon()
        chapter.walk(-10.0, 5.0)
        chapter.tick(Orders(act = true, low = true))
        assertEquals(3, chapter.stars)
        chapter.walk(-9.0, 17.0)
        assertEquals(1, chapter.step)
        chapter.rescue()
        chapter.escort()
        repeat(6) {
            chapter.walk(chapter.goalX, chapter.goalY, low = false)
            val defendedAt = chapter.goalX
            repeat(450) tick@{
                if (chapter.step != 3 || chapter.goalX != defendedAt) return@tick
                chapter.tick(Orders(act = true, low = true))
            }
        }
        assertEquals(4, chapter.step)
        assertEquals(Result.LIVE, chapter.result)
        chapter.walk(chapter.goalX, chapter.goalY)
        repeat(360) {
            if (chapter.result == Result.LIVE) chapter.tick(Orders(act = true, low = true))
        }
        assertEquals(chapter.cue, Result.WON, chapter.result)
        assertEquals(3, chapter.stars)
        assertTrue(chapter.cue.contains("phones"))
    }

    @Test fun abandoningAnAttackedSideLosesTheGateBeforeTheTruckArrives() {
        val chapter = Gaon()
        chapter.walk(-10.0, 5.0)
        chapter.walk(-9.0, 17.0)
        chapter.rescue()
        chapter.escort()
        var warning = false
        repeat(600) {
            chapter.tick(Orders())
            if (chapter.result == Result.LIVE && chapter.risk > .4f) warning = true
        }
        assertTrue(warning)
        assertEquals(Result.LOST, chapter.result)
        assertTrue(chapter.cue.contains("gate", ignoreCase = true))
    }
}

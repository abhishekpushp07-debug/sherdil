package app.sherdil.game.campaign

import app.sherdil.game.words.GameLanguage
import app.sherdil.game.words.Words
import kotlin.math.hypot
import org.junit.Assert.*
import org.junit.Test

class GaonRadioTest {
    @Test fun stepCallsAndReactiveLinesFollowAnActualRescueAndGateDefense() {
        val play = Play()
        val run = play.run
        assertSame(GaonRadio.FAIR, run.radio)
        play.walk(-10.0, 5.0)
        assertFalse(GaonRadio.SPOOL.key in play.heard)
        play.tick(Orders(act = true, low = true))
        assertSame(GaonRadio.SPOOL, run.radio)

        play.walk(-9.0, 16.8)
        assertSame(GaonRadio.RESCUE, run.radio)
        val hold = Orders(act = true, low = true)
        repeat(29) { play.tick(hold) }
        assertFalse(GaonRadio.DOOR.key in play.heard)
        play.tick(hold)
        assertSame(GaonRadio.DOOR, run.radio)
        repeat(59) { play.tick(hold) }
        assertFalse(GaonRadio.PAIR.key in play.heard)
        assertEquals("0/6 villagers freed", run.status)
        play.tick(hold)
        assertSame(GaonRadio.PAIR, run.radio)
        assertEquals("2/6 villagers freed", run.status)

        play.walk(8.0, 24.8)
        repeat(100) { play.tick(hold) }
        play.walk(-7.0, 32.8)
        repeat(100) { play.tick(hold) }
        assertSame(GaonRadio.ESCORT, run.radio)
        for ((x, y) in listOf(-10.4 to 33.5, -10.4 to 40.0, -8.0 to 43.0, 0.0 to 52.0)) {
            play.walk(x, y)
        }
        repeat(220) { if (run.step == 2) play.tick(Orders(low = true)) }
        assertEquals(3, run.step)
        assertSame(GaonRadio.SCHOOL, run.radio)
        repeat(35) { play.tick(hold) }
        assertFalse("The school entrance is outside the marked post", GaonRadio.POST.key in play.heard)
        assertFalse(GaonRadio.REPELLED.key in play.heard)

        repeat(6) {
            if (run.step == 3) {
                play.walk(run.goalX, run.goalY, low = false)
                val post = run.goalX
                repeat(450) { if (run.step == 3 && run.goalX == post) play.tick(hold) }
            }
        }
        assertEquals(4, run.step)
        assertSame(GaonRadio.TRUCK, run.radio)
        assertEquals(GaonRadio.STEPS, play.heard.values.filter { it in GaonRadio.STEPS })
        assertTrue(play.heard.values.containsAll(listOf(GaonRadio.SPOOL, GaonRadio.DOOR, GaonRadio.PAIR,
            GaonRadio.POST, GaonRadio.REPELLED)))
        assertFalse(GaonRadio.ALARM.key in play.heard)
        assertTrue(GaonRadio.REPELLED.key in play.reflectedByCue)
        assertEquals(setOf("Guru", "Meera"), play.heard.values.map {
            it[GameLanguage.ENGLISH].substringBefore(':')
        }.toSet())
        for (line in play.heard.values) assertEquals(3, GameLanguage.entries.map { line[it] }.distinct().size)
    }

    @Test fun callsExpireOnSimulationTicksWithoutRepeatingOnIdleOrPrematureActions() {
        val run = Gaon()
        repeat(GaonRadio.TICKS - 1) {
            assertSame(GaonRadio.FAIR, run.radio)
            run.tick(Orders(act = true))
        }
        assertSame(GaonRadio.FAIR, run.radio)
        run.tick(Orders(act = true))
        assertNull(run.radio)
        repeat(100) { run.tick(Orders(act = true)) }
        assertNull(run.radio)
    }

    private class Play {
        val run = Gaon()
        val heard = linkedMapOf(GaonRadio.FAIR.key to requireNotNull(run.radio))
        val reflectedByCue = mutableSetOf<String>()

        fun tick(orders: Orders) {
            run.tick(orders)
            run.radio?.let {
                heard[it.key] = it
                if (run.cue.startsWith("They fell back")) reflectedByCue += it.key
            }
        }

        fun walk(x: Double, y: Double, low: Boolean = true) {
            repeat(650) {
                val dx = x - run.x
                val dy = y - run.y
                val gap = hypot(dx, dy)
                if (gap < .18) return
                assertEquals(run.cue, Result.LIVE, run.result)
                tick(Orders(east = dx / gap, north = dy / gap, low = low))
            }
            fail("Could not reach ($x, $y) from (${run.x}, ${run.y})")
        }
    }
}

package app.sherdil.game.campaign

import app.sherdil.game.words.GameLanguage
import app.sherdil.game.words.Words
import kotlin.math.hypot
import org.junit.Assert.*
import org.junit.Test

class RasadRadioTest {
    @Test fun aSuccessfulEscortHearsAllFiveStepsAndActionSpecificLines() {
        val play = Play()
        val run = play.run
        assertSame(RasadRadio.ESCORT, run.radio)
        play.walk(-10.0, 13.0)
        repeat(19) { play.tick(Orders(act = true)) }
        assertFalse(RasadRadio.CACHE.key in play.heard)
        play.tick(Orders(act = true))
        assertSame(RasadRadio.CACHE, run.radio)

        play.approachFord()
        play.until(300) { run.canMarkRush }
        play.until(65, { Orders(act = true) }) { run.radio === RasadRadio.REPELLED }
        assertEquals(14, run.roundsFired)
        assertTrue(run.cue.contains("Hold your fire"))
        play.until(1800, { Orders(act = run.canMarkRush, low = true) }) { run.step == 3 }
        assertSame(RasadRadio.LEDGE, run.radio)

        play.walk(9.0, 85.0)
        play.until(100, { Orders(act = true, low = true) }) { run.step == 4 }
        assertSame(RasadRadio.DEPOT, run.radio)
        play.walk(.0, 114.0)
        play.until(1100) { run.result == Result.WON }
        assertNull(run.radio)

        assertEquals(play.heard.keys, play.printed)
        val lines = play.heard.values.toList()
        assertEquals(RasadRadio.STEPS, lines.filter { it in RasadRadio.STEPS })
        assertTrue(lines.containsAll(listOf(RasadRadio.CACHE, RasadRadio.CHARGE, RasadRadio.FUSE, RasadRadio.REPELLED)))
        assertFalse(RasadRadio.MULE_LOSS.key in play.heard)
        val speakers = mutableSetOf<String>()
        for (line in lines) {
            val english = line[GameLanguage.ENGLISH]
            val speaker = english.substringBefore(':')
            speakers += speaker
            assertTrue(line[GameLanguage.HINGLISH].startsWith("$speaker:"))
            val hindi = if (speaker == "Guru") "गुरु:" else "भोला:"
            assertTrue(line[GameLanguage.HINDI].startsWith(hindi))
            assertEquals(3, GameLanguage.entries.map { line[it] }.distinct().size)
        }
        assertEquals(setOf("Bhola", "Guru"), speakers)
    }

    @Test fun firingOutsideTheCrossingDoesNotTriggerTheSuccessCall() {
        val play = Play()
        play.approachFord()
        play.until(300) { play.run.canMarkRush }
        repeat(65) { play.tick(Orders(act = true, aimX = 16.0, aimY = 70.0)) }
        assertTrue(play.run.roundsFired >= 14)
        assertFalse(RasadRadio.REPELLED.key in play.heard)
        play.until(30) { play.run.radio === RasadRadio.MULE_LOSS }
        var mules = 0
        play.run.scene { kind, _, _, _ -> if (kind == Feature.MULE) mules++ }
        assertEquals(10, mules)
        assertTrue(RasadRadio.MULE_LOSS.key in play.printed)
    }

    @Test fun idleRadioExpiresOnFixedTicksAndReadingDoesNotConsumeIt() {
        val play = Play()
        repeat(80) { assertSame(RasadRadio.ESCORT, play.run.radio) }
        repeat(107) { play.tick() }
        assertSame(RasadRadio.ESCORT, play.run.radio)
        play.tick()
        assertNull(play.run.radio)
        repeat(12) { play.tick(Orders(act = true)) }
        assertNull(play.run.radio)
    }

    private class Play {
        val run = Rasad()
        val heard = linkedMapOf(RasadRadio.ESCORT.key to requireNotNull(run.radio))
        val printed = mutableSetOf<String>()

        init {
            assertEquals(GaonRadio.FAIR[GameLanguage.HINDI], Gaon().subtitle(GameLanguage.HINDI))
            assertNotNull(Baaz().subtitle(GameLanguage.ENGLISH))
            capture()
        }

        fun tick(input: Orders = Orders()) {
            run.tick(input)
            capture()
        }

        private fun capture() {
            val message = run.radio
            if (message != null) heard[message.key] = message
            for (language in GameLanguage.entries) {
                val text = run.subtitle(language)
                if (run.canMarkRush || run.risk > 0f && message !== RasadRadio.FUSE) {
                    assertNull("Radio hides an urgent cue", text)
                } else {
                    assertEquals(message?.get(language), text)
                    if (message != null) printed += message.key
                }
            }
        }

        fun until(limit: Int, orders: () -> Orders = { Orders() }, ready: () -> Boolean) {
            repeat(limit) {
                if (ready()) return
                assertEquals(run.cue, Result.LIVE, run.result)
                tick(orders())
            }
            assertTrue("Step ${run.step}: ${run.cue}, ${run.radio?.key}", ready())
        }

        fun walk(x: Double, y: Double) {
            repeat(630) {
                val dx = x - run.x
                val dy = y - run.y
                val gap = hypot(dx, dy)
                if (gap <= .23) return
                assertEquals(run.cue, Result.LIVE, run.result)
                tick(Orders(east = dx / gap, north = dy / gap))
            }
            fail("Couldn't reach $x, $y")
        }

        fun approachFord() {
            walk(.0, 31.0)
            until(550) { run.step == 1 }
            assertSame(RasadRadio.SLIDE, run.radio)
            walk(-8.0, 32.0)
            until(16, { Orders(act = true) }) { run.radio === RasadRadio.CHARGE }
            walk(.0, 36.0)
            until(40, { Orders(act = true, low = true) }) { run.radio === RasadRadio.FUSE }
            assertTrue(run.cue.startsWith("Fuse lit."))
            assertTrue(run.risk > 0f || run.status.contains("fuse 3s"))
            walk(-9.0, 35.0)
            until(92) { run.step == 2 }
            assertSame(RasadRadio.FORD, run.radio)
            walk(-4.0, 59.0)
        }
    }
}

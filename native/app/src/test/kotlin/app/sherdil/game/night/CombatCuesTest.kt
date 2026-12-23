package app.sherdil.game.night

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class CombatCuesTest {
    private val bank = CombatCues()

    private fun energy(samples: FloatArray, startMs: Int, endMs: Int = samples.size / 48): Double {
        var amount = 0.0
        for (i in startMs * 48 until minOf(samples.size, endMs * 48)) amount += samples[i] * samples[i]
        return amount
    }

    // Energy of a first difference, independent of the peak level.
    private fun treble(samples: FloatArray, startMs: Int, endMs: Int): Double {
        var amount = 0.0
        for (i in maxOf(1, startMs * 48) until minOf(samples.size, endMs * 48)) {
            val jump = samples[i] - samples[i - 1]
            amount += jump * jump
        }
        return amount / energy(samples, startMs, endMs)
    }

    @Test fun everyLocalCueIsAudibleRepeatableAndCachedBeforePlayback() {
        val content = mutableSetOf<Int>()
        var bytes = 0
        for (id in CombatCue.entries) {
            val cue = bank[id]
            assertSame(cue, bank[id])
            val rebuilt = CombatCues.synthesize(id)
            assertNotSame(cue, rebuilt)
            assertArrayEquals(cue, rebuilt, 0f)
            assertTrue("duplicate $id", content.add(cue.contentHashCode()))
            assertTrue("$id out of range", cue.all { it.isFinite() && abs(it) <= 1f })
            assertTrue("$id silent onset", energy(cue, 0, 5) > .005)
            assertTrue("$id inaudible", cue.maxOf { abs(it) } in .1f.. .98f)
            assertEquals(0f, cue.last(), 0f)
            assertTrue("$id abrupt end", energy(cue, cue.size / 48 - 5) < .0005 * energy(cue, 0))
            bytes += cue.size * 4
        }
        assertEquals(27, content.size)
        assertTrue("bank occupies $bytes bytes", bytes <= 1600 * 1024)
    }

    @Test fun mechanicalContactsHaveDistinctSecondaryMovements() {
        fun tail(id: CombatCue, at: Int): Double = energy(bank[id], at) / energy(bank[id], 0)
        assertTrue("box removal should scrape longer than its seat",
            tail(CombatCue.MAG_OUT, 55) > tail(CombatCue.MAG_IN, 55) + .04)
        assertTrue("open bolt should carry more slide than close",
            tail(CombatCue.BOLT_OPEN, 40) > tail(CombatCue.BOLT_CLOSE, 40) + .04)
        assertTrue("lid should ring longer than shell",
            tail(CombatCue.BELT_CLOSE, 45) > tail(CombatCue.SHELL_IN, 45) + .025)
        assertTrue("opening cover needs a trailing belt",
            tail(CombatCue.BELT_OPEN, 90) > .02)
        assertTrue(energy(bank[CombatCue.SHELL_IN], 20, 42) > .02)
    }

    @Test fun pistolRifleAndBeltHaveDistinctAttacksAndTailsEvenAfterMatchingGain() {
        val pistol = bank[CombatCue.PISTOL]
        val rifle = bank[CombatCue.INSAS]
        val belt = bank[CombatCue.LMG]
        fun late(x: FloatArray) = energy(x, 90) / energy(x, 0)
        fun attack(x: FloatArray) = treble(x, 0, 12)
        assertTrue("sidearm must be brightest", attack(pistol) > attack(rifle) * 1.15)
        assertTrue("belt needs a heavier report", attack(rifle) > attack(belt) * 1.15)
        assertTrue("rifle lacks a tail", late(rifle) > late(pistol) * 1.25)
        assertTrue("belt lacks sustained body", late(belt) > late(rifle) * 1.25)
    }

    @Test fun footstepsDistinguishCrunchScrapeBoardAndGrass() {
        fun detail(id: CombatCue) = treble(bank[id], 45, 110)
        val timber = detail(CombatCue.STEP_WOOD)
        val snow = detail(CombatCue.STEP_SNOW)
        val ice = detail(CombatCue.STEP_ICE)
        val grass = detail(CombatCue.STEP_GRASS)
        assertTrue("board lacks hollow resonance", timber < grass)
        assertTrue("crunch lacks grain", snow > grass * 1.25)
        assertTrue("ice lacks a bright scrape", ice > snow * 1.15)
    }
}

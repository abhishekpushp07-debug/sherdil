package app.sherdil.trial

import org.junit.Assert.assertEquals
import org.junit.Test

class TrialClockTest {
    @Test
    fun tenSecondsAtThirtyAndSixtyHertzEachProduceThreeHundredTicks() {
        for (hz in listOf(30, 60)) {
            val clock = TrialClock()
            for (frame in 0..10 * hz) {
                clock.advance(14_000_000_000L + frame * 1_000_000_000L / hz)
            }
            assertEquals("$hz Hz", 10_000_000_000L, clock.elapsedNanos)
            assertEquals("$hz Hz", 300L, clock.ticks)
        }
    }

    @Test
    fun ticksWaitForTheExactBoundaryWhileMotionContinuesBetweenTicks() {
        val clock = TrialClock()
        clock.advance(0L)
        clock.advance(33_333_333L)
        assertEquals(33_333_333L, clock.elapsedNanos)
        assertEquals(0L, clock.ticks)
        clock.advance(33_333_334L)
        assertEquals(1L, clock.ticks)
    }

    @Test
    fun staleAndRepeatedFramesDoNotRewindOrDoubleCountTimeAfterSkippedFrames() {
        val clock = TrialClock()
        clock.advance(0L)
        clock.advance(9_999_999_999L)
        clock.advance(9_999_999_999L)
        clock.advance(2_000_000_000L)
        assertEquals(9_999_999_999L, clock.elapsedNanos)
        assertEquals(299L, clock.ticks)
        clock.advance(10_000_000_000L)
        assertEquals(300L, clock.ticks)
    }

    @Test
    fun resumeKeepsTheLastAngleAndPartialTickWithoutCountingThePausedGap() {
        val clock = TrialClock()
        clock.advance(10L)
        clock.advance(2_020_000_010L)
        clock.pause()
        clock.advance(80_000_000_000L)
        assertEquals(2_020_000_000L, clock.elapsedNanos)
        assertEquals(60L, clock.ticks)
        clock.advance(80_020_000_000L)
        assertEquals(2_040_000_000L, clock.elapsedNanos)
        assertEquals(61L, clock.ticks)
    }
}

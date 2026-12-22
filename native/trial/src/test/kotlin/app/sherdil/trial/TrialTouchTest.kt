package app.sherdil.trial

import app.sherdil.trial.TrialTouch.Action
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrialTouchTest {
    private val events = mutableListOf<String>()
    private val touch = TrialTouch { action, id, x, y -> events.add("$action $id $x $y") }

    @Test
    fun oppositeInsetCornersReachTheFirstAndLastDrawablePixels() {
        // The window places the 960x540 view at (48, 24). Android already applied that offset.
        val left = 48
        val top = 24
        touch.resize(480, 270)
        assertTrue(touch.send(Action.DOWN, 7, 48f - left, 24f - top, 960, 540))
        touch.send(Action.UP, 7, 1007f - left, 563f - top, 960, 540)
        assertEquals(listOf("DOWN 7 0 0", "UP 7 479 269"), events)
    }

    @Test
    fun invalidDimensionsAndOutsideOrNonFinitePositionsCannotStartATouch() {
        assertFalse(touch.send(Action.DOWN, 0, 0f, 0f, 20, 10))
        touch.resize(40, 20)
        assertFalse(touch.send(Action.DOWN, 0, 0f, 0f, 0, 10))
        assertFalse(touch.send(Action.DOWN, 0, 0f, 0f, 20, -1))
        for (x in listOf(-0.1f, 20f, Float.NaN, Float.POSITIVE_INFINITY)) {
            assertFalse(touch.send(Action.DOWN, 0, x, 0f, 20, 10))
        }
        assertFalse(touch.send(Action.DOWN, 0, 0f, 10f, 20, 10))
        assertTrue(events.isEmpty())
    }

    @Test
    fun resizeCancelsAnOldPressAndNewEventsUseTheNewScale() {
        touch.resize(640, 360)
        touch.send(Action.DOWN, 4, 40f, 20f, 320, 180)
        touch.resize(640, 360)
        touch.send(Action.MOVE, 4, 80f, 50f, 320, 180)
        touch.resize(480, 480)
        touch.send(Action.UP, 4, 80f, 50f, 240, 240)
        touch.send(Action.DOWN, 4, 239.9f, 239.9f, 240, 240)
        assertEquals(listOf("DOWN 4 80 40", "MOVE 4 160 100", "CANCEL 4 -1 -1", "DOWN 4 479 479"), events)
    }

    @Test
    fun leavingTheViewCancelsOnlyThatPointerAndPauseCancelsTheRestOnce() {
        touch.resize(100, 100)
        touch.send(Action.DOWN, 31, 10f, 10f, 100, 100)
        touch.send(Action.DOWN, 2, 50f, 60f, 100, 100)
        touch.send(Action.MOVE, 31, -1f, 10f, 100, 100)
        touch.send(Action.MOVE, 31, 0f, 10f, 100, 100)
        touch.send(Action.MOVE, 2, 51f, 61f, 100, 100)
        touch.cancelAll()
        touch.cancelAll()
        assertEquals(listOf("DOWN 31 10 10", "DOWN 2 50 60", "CANCEL 31 -1 -1",
            "MOVE 2 51 61", "CANCEL 2 -1 -1"), events)
    }
}

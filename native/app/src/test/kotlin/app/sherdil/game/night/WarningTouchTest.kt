package app.sherdil.game.night

import org.junit.Assert.*
import org.junit.Test

class WarningTouchTest {
    @Test fun anotherPointerCanTapEitherEdgeWithoutTakingTheHeldStickOrLook() {
        for (area in listOf(Control.MOVE, Control.LOOK)) {
            val other = requireNotNull(pressControl(area, busy = true, warning = 101L))
            assertEquals(Control.WARNING, other)
            assertTrue(other.releasesOn(area))
            assertFalse(other.releasesOn(Control.RELOAD))
            assertFalse(other.releasesOn(null))
            assertEquals(area, pressControl(area, busy = false, warning = 101L))
            assertNull(pressControl(area, busy = true, warning = null))
            assertEquals(area, pressControl(area, busy = false, warning = null))
        }
    }

    @Test fun buttonsStillOwnTheirTouchesAndRejectDuplicatePresses() {
        for (button in listOf(Control.USE, Control.FIRE, Control.RELOAD, Control.RETRY)) {
            assertEquals(button, pressControl(button, busy = false, warning = 101L))
            assertNull(pressControl(button, busy = true, warning = 101L))
        }
    }
}

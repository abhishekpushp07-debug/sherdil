package app.sherdil.game

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionSourceTest {
    @Test fun standaloneLaunchStaysAtTheTitle() {
        repeat(3) { assertTrue(NoSession.showTitle()) }
    }

    @Test fun tickZeroIsAlreadyAFrame() {
        var tick: Long? = null
        val session = SessionSource { tick }
        assertTrue(session.showTitle())
        tick = 0
        assertFalse(session.showTitle())
        tick = 30
        assertFalse(session.showTitle())
        tick = null
        assertTrue(session.showTitle())
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeTickCannotStandInForAnAbsentFrame() {
        SessionSource { -1L }.showTitle()
    }
}

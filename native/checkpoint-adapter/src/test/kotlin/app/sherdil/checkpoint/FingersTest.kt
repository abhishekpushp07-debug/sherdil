package app.sherdil.checkpoint

import app.sherdil.checkpoint.SmallNight.place
import app.sherdil.checkpoint.SmallNight.play
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.SpotState
import app.sherdil.firstnight.devices
import app.sherdil.rules.Input
import app.sherdil.save.forgetFingers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The mission is the real one, and only its codec stands in. */
class FingersTest {
    @Test
    fun `Fingers · a device that he was still placing is not placed after loading without his finger`() {
        val live = SmallNight.start()
        live.play(59, Input(take = SmallNight.SPOT))
        val resumed = savedAndOpened(SmallNight.scenario, live).also { it.forgetFingers() }
        resumed.play(100)
        assertEquals(SpotState.EMPTY, Night.of(resumed).spots[0])
        assertEquals(2, resumed.soldier.devices)
    }

    @Test
    fun `Fingers · a finger that was on the radio does not take it after loading, and a new press does`() {
        val live = SmallNight.start()
        for (spot in listOf(SmallNight.SPOT, SmallNight.OTHER_SPOT)) live.place(spot)
        live.play(200)
        assertEquals("collect", Night.of(live).step?.id)
        live.play(5, Input(take = SmallNight.RADIO))

        val resumed = savedAndOpened(SmallNight.scenario, live)
        assertEquals(SmallNight.RADIO, resumed.lastControls.take)
        resumed.forgetFingers()
        assertNull(resumed.lastControls.take)
        resumed.play(5)
        assertFalse(Night.of(resumed).radioHeld)
        resumed.play(1, Input(take = SmallNight.RADIO))
        resumed.play(1)
        assertTrue(Night.of(resumed).radioHeld)
    }
}

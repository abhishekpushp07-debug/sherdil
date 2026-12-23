package app.sherdil.firstnight

import app.sherdil.rules.REACH
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RadioFragmentTest {
    @Test
    fun `Fragment · the radio is silent during the fight and speaks from the tick the post is safe until he takes it`() {
        val night = collecting { assertNull(it.world.fragment(), "The scout has fallen, but the fight goes on") }
        val began = night.ticksOf(NightEvent.StepDone("chowki7_defend")).single()
        assertEquals(began + 1, night.world.tick)
        assertNotNull(night.world.fragment())
        night.hold(ChowkiId.RADIO, 5)
        assertNotNull(night.world.fragment(), "He has not let go yet")
        night.step()
        assertTrue(night.night.radioHeld)
        assertNull(night.world.fragment())
    }

    @Test
    fun `Fragment · it grows louder all the way to the radio, and stays there when he backs away`() {
        val night = collecting()
        val at = checkNotNull(night.night.radioAt)
        fun loudness(metres: Double): Double {
            night.man.pos = at + Vec2(metres, 0.0)
            return night.world.fragment()!!.also { assertEquals(at, it.at) }.loudness
        }
        val coming = (200 downTo 4).map { loudness(it / 2.0) }
        assertEquals(coming.sorted(), coming)
        assertTrue(coming.first() >= 0.1, "It can be heard from anywhere on the map")
        assertTrue(loudness(10.0) < loudness(5.0) && loudness(5.0) < loudness(REACH))
        assertEquals(1.0, loudness(REACH))
        assertEquals(1.0, loudness(0.0))
        assertEquals(coming, (4..200).map { loudness(it / 2.0) }.reversed())
    }

    @Test
    fun `Fragment · it stops when he falls and is there again after the retry`() {
        val night = collecting()
        night.man.hp = 0.0
        night.step()
        assertEquals(Status.LOST, night.world.status)
        assertNull(night.world.fragment())
        night.attempt.retry()
        assertNotNull(night.world.fragment())
    }
}

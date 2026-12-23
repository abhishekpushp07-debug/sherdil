package app.sherdil.firstnight

import app.sherdil.rules.REACH
import app.sherdil.rules.Size
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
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
    fun `Fragment · every step towards the radio makes it clearer, from the farthest corner on, and it stays there when he backs away`() {
        val size = Played().world.size
        // The scout falls in the north-west or in the south-east.
        for (share in listOf(0.2, 0.8)) louderAllTheWay(Vec2(size.w * share, size.h * share), size)
    }

    private fun louderAllTheWay(at: Vec2, size: Size) {
        val night = Played().collecting(scout = {
            it.pos = at
            it.hp = 0.0
        })
        val corner = listOf(Vec2(0.0, 0.0), Vec2(size.w, 0.0), Vec2(0.0, size.h), Vec2(size.w, size.h)).maxBy { distance(it, at) }
        val farthest = distance(corner, at)
        fun loudness(metres: Double): Double {
            night.man.pos = at + (corner - at) * (metres / farthest)
            return night.world.fragment()!!.also { assertEquals(at, it.at) }.loudness
        }
        val metres = generateSequence(farthest) { it - 0.5 }.takeWhile { it > REACH } + REACH
        val coming = metres.map(::loudness).toList()
        for ((before, after) in coming.zipWithNext()) assertTrue(after > before, "$before, then $after")
        assertEquals(0.1, coming.first(), 1e-9, "It is never silent")
        assertEquals(1.0, coming.last(), 1e-9)
        assertEquals(1.0, loudness(0.0))
        assertEquals(coming.reversed(), metres.toList().reversed().map(::loudness))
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

package app.sherdil.actors.hold

import app.sherdil.rules.Input
import app.sherdil.rules.Slot
import app.sherdil.rules.Weapon.*
import app.sherdil.rules.World
import app.sherdil.rules.reloadTicks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The slide runs from behind the hand to the muzzle. Its underside is 2 cm below the line he pulls it by. */
private const val SLIDE_HALF_HEIGHT = 0.02
private const val PALM_HALF_THICKNESS = 0.02

class PistolTest {
    private val slide = SOCKETS.getValue(PISTOL).bolt!!
    private val well = SOCKETS.getValue(PISTOL).feed!!

    private fun withPistol(rounds: Int): Pair<World, (World) -> Unit> = alone().also { it.soldier.hand = Slot.SIDE } to { it.soldier.gun!!.rounds = rounds }

    private fun film(rounds: Int, ticks: Int = 60, input: (Int) -> Input = { Input(reload = it == 1) }): Film {
        val (world, empty) = withPistol(rounds)
        return Film(world, ticks, before = empty, input = input)
    }

    @Test
    fun `Pistol · the new magazine meets the grip on tick 48 and lets the slide go`() {
        val film = film(rounds = 0)
        assertEquals(48, film.ticks.first { film[it].newBox == well })
        assertTrue((1..47).all { film[it].bolt == 1.0 }, "An empty pistol stands open")
        assertTrue((48..60).all { film[it].bolt == 0.0 })
    }

    @Test
    fun `Pistol · with rounds left the slide stays shut, and an empty one given up stays open`() {
        assertTrue(film(rounds = 5).run { ticks.all { this[it].bolt == 0.0 } })
        val given = film(rounds = 0, ticks = 40) { if (it == 40) Input(swap = Slot.LONG0) else Input(reload = it == 1) }
        assertEquals(1.0, given[40].bolt)
    }

    @Test
    fun `Pistol · the left hand never comes near the slide's travel`() {
        for (cut in listOf(null) + (2..47)) {
            val film = film(rounds = 0) { if (it == cut) Input(swap = Slot.LONG0) else Input(reload = it == 1) }
            for (tick in if (cut == null) 0..60 else 0..cut + 10) {
                val room = slide.y - SLIDE_HALF_HEIGHT - (film[tick].left.y + PALM_HALF_THICKNESS)
                assertTrue(room > 0.01, "Given up on $cut, $room m of room on tick $tick")
            }
            assertTrue(film.fastest(if (cut == null) 1..60 else 1..cut + 10).first <= PALM_LIMIT)
        }
    }

    @Test
    fun `Pistol · it is a shorter reach than a rifle's`() {
        fun Film.way(total: Int) = (1..total).sumOf { gap(this[it].left, this[it - 1].left) }
        val rifle = Film(alone().also { it.arm(INSAS) }, 80, before = { it.soldier.gun!!.rounds = 0 }) { Input(reload = it == 1) }
        val (pistol, long) = film(rounds = 0).way(48) to rifle.way(reloadTicks(INSAS))
        assertTrue(pistol < long * 0.8, "$pistol m against $long m")
    }
}

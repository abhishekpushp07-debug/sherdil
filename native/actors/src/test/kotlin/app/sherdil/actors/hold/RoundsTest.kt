package app.sherdil.actors.hold

import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Weapon
import app.sherdil.rules.Weapon.LMG
import app.sherdil.rules.Weapon.SHOTGUN
import app.sherdil.rules.Weapon.SNIPER
import app.sherdil.rules.Weapon.UBGL
import app.sherdil.rules.reloadTicks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Shells, cartridges and belts. Ticks count completed ticks, and tick 1 carries the request. */
class RoundsTest {
    private fun film(weapon: Weapon, rounds: Int, reserve: Int, ticks: Int, input: (Int) -> Input = { Input(reload = it == 1) }) =
        Film(alone().also { it.arm(weapon) }, ticks, pouch = pouchFrom(weapon), input = input, before = {
            it.soldier.gun!!.rounds = rounds
            it.soldier.ammo.take(weapon.calibre!!, it.soldier.ammo[weapon.calibre!!] - reserve)
        })

    private fun feed(weapon: Weapon) = SOCKETS.getValue(weapon).feed!!
    private fun support(weapon: Weapon) = SOCKETS.getValue(weapon).support!!.at

    /** The ticks on which a round is seen that was not there a tick before. */
    private fun Film.appear() = ticks.filter { this[it].box != null && this[it - 1].box == null }

    @Test
    fun `Shell · each one comes from the pouch and reaches the port on the tick of its round`() {
        val film = film(SHOTGUN, rounds = 0, reserve = 2, ticks = 60)
        val seats = film.ticks.filter { film[it].box?.let { shell -> gap(shell.at, feed(SHOTGUN)) < 1e-9 } == true }
        assertEquals(listOf(17, 34), seats)
        assertEquals(2, film.appear().size, "One shell for each round")
        for (tick in film.appear()) assertTrue(gap(film[tick].left.at, pouchFrom(SHOTGUN)) < 0.03, "It appears at tick $tick away from the pouch")
        assertTrue((35..60).all { film[it].box == null })
        assertEquals(support(SHOTGUN), film[60].left.at)
    }

    @Test
    fun `Cartridge · the bolt is open for each one and closes over it on the tick of its round`() {
        val film = film(SNIPER, rounds = 0, reserve = 2, ticks = 90)
        assertEquals(2, film.appear().size, "One cartridge for each cycle")
        val closed = film.ticks.filter { film[it].bolt == 0.0 && film[it - 1].bolt > 0.0 }
        assertEquals(listOf(27, 54), closed)
        for (tick in film.ticks) for (frame in film.during(tick)) {
            val round = frame.box ?: continue
            if (gap(round.at, feed(SNIPER)) < 0.03) assertTrue(frame.bolt > 0.0, "It goes into a closed action on tick $tick")
        }
        for (tick in closed) {
            assertNull(film[tick].box, "The bolt is over it")
            assertNotNull(film[tick - 1].box, "It lies in the action until the bolt is over it")
        }
        // The hand is on the knob whenever the bolt moves.
        for (tick in film.ticks) if (film[tick].bolt != film[tick - 1].bolt) {
            val knob = SOCKETS.getValue(SNIPER).bolt!! + Vec3(0.0, 0.0, BOLT_TRAVEL * film[tick].bolt)
            assertTrue(gap(film[tick].right, knob) < 0.02, "The bolt moves by itself on tick $tick")
        }
        assertEquals(Vec3.ZERO, film[90].right)
        assertEquals(support(SNIPER), film[90].left.at)
    }

    @Test
    fun `Belt · the new one goes in once, under an open cover that closes on the tick of the rounds`() {
        for (left in listOf(0, 40)) {
            val film = film(LMG, rounds = left, reserve = 100, ticks = 200)
            fun fresh(tick: Int) = film[tick].box?.fresh == true
            val laid = film.ticks.filter { fresh(it) && gap(film[it].box!!.at, feed(LMG)) < 1e-9 && !(fresh(it - 1) && gap(film[it - 1].box!!.at, feed(LMG)) < 1e-9) }
            assertEquals(1, laid.size, "$laid with $left rounds")
            assertTrue(film[laid[0]].lid == 1.0)
            assertEquals(180, reloadTicks(LMG))
            assertTrue(film[179].lid > 0.02, "The cover is still open a tick before")
            assertEquals(0.0, film[180].lid)
            for (tick in film.ticks) film[tick].box?.let { belt ->
                if (tick < 180 && belt.at != feed(LMG)) assertTrue(film[tick].lid == 1.0, "A belt goes through the closed cover on tick $tick")
            }
            assertEquals(left > 0, film[1..90].all { it.box != null }, "What is left of the old belt stays in until the middle")
            assertEquals(support(LMG), film[200].left.at)
        }
    }

    private operator fun Film.get(range: IntRange) = range.map { this[it] }

    @Test
    fun `Belt · a cover that was open when he gave up does not close by itself`() {
        for (cut in listOf(40, 60, 90)) {
            val film = film(LMG, rounds = 40, reserve = 100, ticks = cut + 12) { if (it == cut) Input(swap = Slot.SIDE) else Input(reload = it == 1) }
            val lid = film[cut - 1].lid
            assertTrue(lid > 0.0)
            assertTrue((cut..cut + 10).all { film[it].lid == lid }, "Given up on $cut")
            assertEquals(support(LMG), film[cut + 8].left.at)
        }
    }

    @Test
    fun `Rounds · no hand jumps, whenever he stops`() {
        for (weapon in listOf(SHOTGUN, SNIPER, UBGL, LMG)) {
            val rounds = if (weapon.magazine == 1) 0 else 1
            for (cut in listOf(null) + (2..minOf(100, reloadTicks(weapon) * 2)).toList()) {
                val film = film(weapon, rounds, reserve = minOf(3, weapon.magazine), ticks = (cut ?: (reloadTicks(weapon) * 3)) + 10) {
                    if (it == cut) Input(swap = Slot.SIDE) else Input(reload = it == 1)
                }
                val (fastest, on) = film.fastest()
                assertTrue(fastest < PALM_LIMIT, "$weapon stopped on $cut: a palm goes $fastest m on tick $on")
            }
        }
    }
}

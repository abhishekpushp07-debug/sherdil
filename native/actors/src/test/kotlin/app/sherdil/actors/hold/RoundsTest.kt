package app.sherdil.actors.hold

import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Weapon
import app.sherdil.rules.Weapon.SHOTGUN
import app.sherdil.rules.Weapon.UBGL
import app.sherdil.rules.reloadTicks
import kotlin.test.Test
import kotlin.test.assertEquals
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
    fun `Rounds · no hand jumps, whenever he stops`() {
        for (weapon in listOf(SHOTGUN, UBGL)) {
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

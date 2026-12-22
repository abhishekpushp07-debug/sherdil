package app.sherdil.actors.hold

import app.sherdil.rules.Input
import app.sherdil.rules.ReloadStage
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Weapon
import app.sherdil.rules.Weapon.*
import app.sherdil.rules.reloadStage
import app.sherdil.rules.reloadTicks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Ticks count completed ticks, and tick 1 carries the request. */
class BoxTest {
    private val boxed = listOf(INSAS, AK, CARBINE, SMG, DMR)

    private fun film(weapon: Weapon, rounds: Int, ticks: Int = reloadTicks(weapon) + 20, input: (Int) -> Input = { Input(reload = it == 1) }) =
        // Hands start on a full gun, so the reload is the one that the first tick asks for.
        Film(alone().also { it.arm(weapon) }, ticks, input = input, before = { it.soldier.gun!!.rounds = rounds })

    private fun Weapon.well() = SOCKETS.getValue(this).feed!!
    private fun Weapon.end() = reloadTicks(this).let { total -> (1..total).first { reloadStage(total, total - it) == ReloadStage.END } }

    @Test
    fun `Box · one box leaves for the pouch and one comes back to seat as the rounds arrive`() {
        for (weapon in boxed) for (left in listOf(0, 5)) {
            val film = film(weapon, left)
            val total = reloadTicks(weapon)
            val well = weapon.well()
            val out = film.ticks.first { film[it].oldBox != well }
            val fetched = film.ticks.first { film[it].newBox != null }
            val seated = film.ticks.first { film[it].newBox == well }
            assertEquals(total, seated, "$weapon")
            assertTrue(out < fetched && fetched < weapon.end(), "$weapon")
            for (tick in 0..total) {
                val frame = film[tick]
                assertEquals(1, listOfNotNull(frame.oldBox, frame.newBox).size, "$weapon shows one box on tick $tick")
            }
            assertTrue((out until fetched).all { film[it].newBox == null && film[it].oldBox != well }, "$weapon")
            assertTrue(gap(film[fetched - 1].oldBox!!, film[fetched].newBox!!) < PALM_LIMIT, "$weapon changes them at the pouch")
            assertTrue(gap(film[total - 1].newBox!!, well) > 0.005, "$weapon is still open a tick before")
            assertEquals(film[0], film[total + 20], "$weapon ends as it began")
        }
    }

    @Test
    fun `Box · a box out of the gun is always in his left hand`() {
        for (weapon in boxed) {
            val film = film(weapon, 5)
            val grabs = film.ticks.mapNotNull { tick ->
                val box = film[tick].run { oldBox ?: newBox }!!
                if (box == weapon.well()) null else film[tick].left - box
            }
            assertTrue(grabs.size > 20, "$weapon")
            assertTrue(grabs.all { gap(it, grabs[0]) < 1e-9 }, "$weapon")
            assertTrue(film.ticks.all { film[it].right == film[0].right }, "$weapon stays in his right hand")
        }
    }

    @Test
    fun `Box · his palm never moves faster than a quick reach`() {
        for (weapon in boxed) for (cut in listOf(null) + (2..reloadTicks(weapon))) {
            val film = film(weapon, 5) { if (it == cut) Input(swap = Slot.SIDE) else Input(reload = it == 1) }
            val upTo = if (cut == null) film.ticks else 1..cut + 10
            val (metres, tick) = film.fastest(upTo)
            assertTrue(metres <= PALM_LIMIT, "$weapon given up on $cut goes $metres m on tick $tick")
        }
    }

    @Test
    fun `Box · a reload given up at any time puts one box back before the gun leaves his hand`() {
        for (weapon in boxed) for (cut in 2..reloadTicks(weapon)) {
            val film = film(weapon, 5) { if (it == cut) Input(swap = Slot.SIDE) else Input(reload = it == 1) }
            for (tick in cut..cut + 10) {
                val boxes = film[tick].run { listOfNotNull(oldBox, newBox) }
                assertEquals(1, boxes.size, "$weapon given up on $cut, tick $tick")
                val last = film[tick - 1].run { assertNotNull(oldBox ?: newBox) }
                assertTrue(gap(boxes[0], last) <= PALM_LIMIT, "$weapon given up on $cut jumps on $tick")
            }
            assertEquals(film[0], film[cut + 10], "$weapon given up on $cut")
        }
    }

    @Test
    fun `Box · it slides straight in and out of the well, however the reload ends`() {
        for (weapon in boxed) for (cut in listOf(null) + (2..reloadTicks(weapon))) {
            val film = film(weapon, 5) { if (it == cut) Input(swap = Slot.SIDE) else Input(reload = it == 1) }
            film.checkBoxPath(weapon, depth = 0.06, if (cut == null) film.ticks else 1..cut + 10, "$weapon given up on $cut")
        }
    }

    @Test
    fun `Box · frames between two ticks lie on the way`() {
        val world = alone().also { it.arm(INSAS, 5) }
        val recent = Recent(world.soldier.id)
        var last: Handling? = null
        repeat(90) {
            Rules.BASE.step(world, Input(reload = it == 0))
            recent.observe(world, POUCH)
            last?.let { before -> assertEquals(before, recent.hands(0.0), "A new tick starts where the last one ended") }
            val (from, half, to) = listOf(0.0, 0.5, 1.0).map { fraction -> assertNotNull(recent.hands(fraction)) }
            assertEquals(gap(from.left, to.left) / 2, gap(from.left, half.left), 1e-9)
            last = recent.hands()
        }
    }

    @Test
    fun `Box · the khukri has no hands on a gun`() {
        val world = alone()
        val recent = Recent(world.soldier.id)
        world.stepUntil(Input(swap = Slot.KHUKRI)) {
            recent.observe(this, POUCH)
            soldier.gun == null
        }
        assertNull(recent.hands())
    }
}

package app.sherdil.actors.hold

import app.sherdil.actors.rig.Vec3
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
    private val boxed = listOf(INSAS, AK, CARBINE, SMG, DMR, PISTOL)

    private fun film(weapon: Weapon, rounds: Int, ticks: Int = reloadTicks(weapon) + 20, pouch: Vec3 = pouchFrom(weapon), input: (Int) -> Input = { Input(reload = it == 1) }) =
        // Hands start on a full gun, so the reload is the one that the first tick asks for.
        Film(alone().also { it.arm(weapon) }, ticks, pouch = pouch, input = input, before = { it.soldier.gun!!.rounds = rounds })

    /** The slot he turns to when he gives the reload up. */
    private fun Weapon.other() = if (this == PISTOL) Slot.LONG0 else Slot.SIDE
    /** A pistol's box is 95 mm tall and stands in the grip. */
    private fun Weapon.depth() = if (this == PISTOL) 0.10 else 0.06
    private fun Weapon.well() = SOCKETS.getValue(this).feed!!
    private fun Weapon.end() = reloadTicks(this).let { total -> (1..total).first { reloadStage(total, total - it) == ReloadStage.END } }

    @Test
    fun `Box · one box leaves for the pouch and one comes back to seat as the rounds arrive`() {
        for (weapon in boxed) for (left in listOf(0, 5)) {
            val film = film(weapon, left)
            val total = reloadTicks(weapon)
            val well = weapon.well()
            val out = film.ticks.first { film[it].box!!.at != well }
            val fetched = film.ticks.first { film[it].box!!.fresh }
            val seated = film.ticks.first { film[it].box!!.fresh && film[it].box!!.at == well }
            assertEquals(total, seated, "$weapon")
            assertTrue(out < fetched && fetched < weapon.end(), "$weapon")
            assertTrue((fetched..total).all { film[it].box!!.fresh }, "$weapon")
            assertTrue((1 until fetched).all { film[it].box!!.empty == (left == 0) }, "$weapon takes away what was in it")
            assertTrue((fetched..total + 20).none { film[it].box!!.empty }, "$weapon brings a full one")
            assertTrue(gap(film[total - 1].box!!.at, well) > 0.005, "$weapon is still open a tick before")
            assertEquals(film[0].left, film[total + 20].left, "$weapon ends as it began")
            assertEquals(well, film[total + 20].box!!.at, "$weapon")
        }
    }

    @Test
    fun `Box · he changes boxes with his palm at the pouch, wherever that is`() {
        for (weapon in boxed) for (pouch in listOf(POUCH, Vec3(-0.18, -0.30, 0.10))) {
            val film = film(weapon, 5, pouch = pouch)
            val fetched = film.ticks.first { film[it].box!!.fresh }
            for (tick in fetched - 1..fetched) assertTrue(gap(film[tick].left.at, pouch) < 0.02, "$weapon")
        }
    }

    @Test
    fun `Box · a box out of the gun is always in his left hand, also between ticks and after he gives up`() {
        for (weapon in boxed) for (cut in listOf(null) + (2..reloadTicks(weapon))) {
            val film = film(weapon, 5) { if (it == cut) Input(swap = weapon.other()) else Input(reload = it == 1) }
            val upTo = if (cut == null) film.ticks else 1..cut + 10
            film.checkBoxInHand(weapon, upTo, "$weapon given up on $cut")
            assertTrue(upTo.all { film[it].right == film[0].right }, "$weapon stays in his right hand")
        }
    }

    @Test
    fun `Box · his palm never moves faster than a quick reach`() {
        for (weapon in boxed) for (cut in listOf(null) + (2..reloadTicks(weapon))) {
            val film = film(weapon, 5) { if (it == cut) Input(swap = weapon.other()) else Input(reload = it == 1) }
            val upTo = if (cut == null) film.ticks else 1..cut + 10
            val (metres, tick) = film.fastest(upTo)
            assertTrue(metres <= PALM_LIMIT, "$weapon given up on $cut goes $metres m on tick $tick")
        }
    }

    @Test
    fun `Box · a reload given up at any time puts one box back before the gun leaves his hand`() {
        for (weapon in boxed) for (cut in 2..reloadTicks(weapon)) {
            val film = film(weapon, 5) { if (it == cut) Input(swap = weapon.other()) else Input(reload = it == 1) }
            for (tick in cut..cut + 10) {
                val (box, last) = listOf(tick, tick - 1).map { assertNotNull(film[it].box, "$weapon given up on $cut, tick $it").at }
                assertTrue(gap(box, last) <= PALM_LIMIT, "$weapon given up on $cut jumps on $tick")
            }
            assertEquals(film[0], film[cut + 10], "$weapon given up on $cut")
        }
    }

    @Test
    fun `Box · it slides straight in and out of the well, however the reload ends`() {
        for (weapon in boxed) for (cut in listOf(null) + (2..reloadTicks(weapon))) {
            val film = film(weapon, 5) { if (it == cut) Input(swap = weapon.other()) else Input(reload = it == 1) }
            film.checkBoxPath(weapon, depth = weapon.depth(), if (cut == null) film.ticks else 1..cut + 10, "$weapon given up on $cut")
        }
    }

    @Test
    fun `Box · frames between two ticks lie on the way`() {
        val world = alone().also { it.arm(INSAS, 5) }
        val recent = Recent(world.soldier.id)
        var last: Handling? = null
        repeat(90) {
            Rules.BASE.step(world, Input(reload = it == 0))
            recent.observe(world)
            last?.let { before -> assertEquals(before, recent.hands(POUCH, 0.0), "A new tick starts where the last one ended") }
            val (from, half, to) = listOf(0.0, 0.5, 1.0).map { fraction -> assertNotNull(recent.hands(POUCH, fraction)) }
            assertEquals(gap(from.left.at, to.left.at) / 2, gap(from.left.at, half.left.at), 0.001)
            assertEquals(gap(from.box!!.at, to.box!!.at) / 2, gap(from.box!!.at, half.box!!.at), 0.001)
            last = recent.hands(POUCH)
        }
    }

    @Test
    fun `Box · the khukri has no hands on a gun`() {
        val world = alone()
        val recent = Recent(world.soldier.id)
        world.stepUntil(Input(swap = Slot.KHUKRI)) {
            recent.observe(this)
            soldier.gun == null
        }
        assertNull(recent.hands(POUCH))
    }
}

package app.sherdil.firstnight.loss

import app.sherdil.firstnight.ARMOURY
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.Floor
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.NightEvent
import app.sherdil.firstnight.SpotState
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.nightView
import app.sherdil.rules.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private const val GUARD = 102L
private const val HELMET = 302L
private const val PACK = 300L
private const val RIFLE = 316L
private const val HIDDEN = 310L
private val HUT_ROOM = Vec2(84.0, 96.0)
private val quiet = Input(holdFire = true)

private fun night(difficulty: Difficulty = Difficulty.JAWAN) = Attempt(chowki7(), Rules.BASE, 7, Options(difficulty))
private val Attempt.night get() = Night.of(world)
private val Attempt.stepId get() = night.step?.id?.removePrefix("chowki7_")

private fun Attempt.at(place: Vec2, input: Input = quiet) {
    world.soldier.pos = place
    step(input)
}

private fun Attempt.pickUp(id: Long) {
    val place = world.items.first { it.id == id }.pos
    at(place)
    at(place, quiet.copy(take = id))
    step(quiet)
    assertTrue(world.items.none { it.id == id }, "$id was not taken")
}

private fun Attempt.place(spot: Long) {
    val index = night.plant.spots.indexOfFirst { it.id == spot }
    while (night.spots[index] == SpotState.EMPTY) at(night.plant.spots[index].at, quiet.copy(take = spot))
}

/** Loses twice, each time after this change, and must find the boundary both times. */
private fun Attempt.mustReturnHere(fact: String, change: Attempt.() -> Unit = {}) {
    val boundary = world.fingerprint()
    repeat(2) {
        change()
        fall()
        retry()
        assertEquals(boundary, world.fingerprint(), fact)
    }
}

class LossRetryBreakerTest {
    /** One fact that is not as it was when the night began, and what he does to it after the boundary. */
    private class Fact(val name: String, val before: Attempt.() -> Unit = {}, val after: Attempt.() -> Unit = {})

    private val facts = listOf(
        Fact("The luck so far", before = { world.rng.next() }),
        Fact("The bandages in one stack", after = { world.soldier.bag[0].count = 1 }),
        Fact("The gun in his hand", before = { world.soldier.hand = Slot.SIDE }),
        Fact("The rounds of a gun on the ground", after = { world.items.first { it.id == RIFLE }.gun!!.rounds = 2 }),
        Fact("The wear of a jacket on the ground", before = { world.addItem("vest1", Vec2(20.0, 20.0), left = 10.0) }),
        Fact("A thing he has just put down", before = { world.items.first { it.id == RIFLE }.let { it.pos = ARMOURY; it.held = true } }),
        Fact("The helmet he wears", before = { pickUp(HELMET) }),
        Fact("The pack he wears", before = { pickUp(PACK) }),
        Fact("A crate that was hit before", before = { damageCover(world, ChowkiId.CACHE, 5.0) }),
        Fact("A crate that is hit later", after = { damageCover(world, ChowkiId.CACHE, 5.0) }),
        Fact("A guard who takes aim", before = { world.foe(GUARD)!!.aiming = true }),
        Fact("A guard who gave himself up", before = { world.foe(GUARD)!!.surrendered = true }),
    )

    @Test
    fun `Loss retry · each single fact comes back as it was on the boundary`() {
        for (fact in facts) {
            val attempt = night()
            val untouched = night().apply { at(ARMOURY) }.world
            fact.before(attempt)
            attempt.at(ARMOURY)
            assertEquals("plant", attempt.stepId)
            // The change must be one that the fingerprint sees, or this case proves nothing.
            val twin = attempt.world.fingerprint()
            attempt.also(fact.after)
            assertTrue(twin != untouched.fingerprint() || attempt.world.fingerprint() != twin, fact.name)
            attempt.fall()
            attempt.retry()
            assertEquals(twin, attempt.world.fingerprint(), fact.name)
            attempt.mustReturnHere(fact.name, fact.after)
        }
    }

    @Test
    fun `Loss retry · a hold that the attack interrupts goes on after a retry`() {
        val attempt = night()
        attempt.at(ARMOURY)
        attempt.pickUp(303)
        val spot = attempt.night.plant.spots.first { it.id == ChowkiId.SOUTH_SPOT }
        val last = attempt.night.arrived!! + 60 * TICKS_PER_SECOND
        while (attempt.world.tick < last - 30) attempt.at(spot.at)
        while (attempt.stepId == "plant") attempt.at(spot.at, quiet.copy(take = spot.id))
        assertTrue(attempt.night.heldTicks in 25..35 && attempt.night.holding == spot.id)
        attempt.mustReturnHere("The hold")
    }

    @Test
    fun `Loss retry · he is still in the hut when the attack found him there`() {
        val attempt = night()
        attempt.at(ARMOURY)
        while (attempt.stepId == "plant") attempt.at(HUT_ROOM)
        assertEquals(Floor.ROOM, attempt.night.floor)
        attempt.mustReturnHere("The floor") { at(ARMOURY) }
    }

    @Test
    fun `Loss retry · a device that went off before the attack stays spent, and a clue he saw stays seen`() {
        val attempt = night()
        attempt.at(ARMOURY)
        attempt.pickUp(303)
        attempt.pickUp(304)
        attempt.place(ChowkiId.SOUTH_SPOT)
        val device = attempt.night.plant.spots.first { it.id == ChowkiId.SOUTH_SPOT }
        attempt.world.foe(GUARD)!!.pos = device.at + forward(device.heading) * 4.0
        attempt.step(quiet)
        assertEquals(SpotState.SPENT, attempt.night.spots[0])
        attempt.place(ChowkiId.EAST_SPOT)
        assertEquals("defend", attempt.stepId)
        attempt.mustReturnHere("The spent device")

        val scout = assertNotNull(attempt.world.foe(ChowkiId.SCOUT)).also { it.hp = 0.0 }
        attempt.at(scout.pos)
        attempt.at(scout.pos, quiet.copy(take = ChowkiId.RADIO))
        assertTrue(attempt.night.clueSeen)
        // A man who is gone from the field does not come again.
        attempt.world.foes.removeAll { it.id == 103L }
        while (attempt.stepId == "defend") attempt.at(ARMOURY)
        assertTrue(attempt.world.foes.none { it.id == 103L })
        attempt.mustReturnHere("The clue")
    }

    @Test
    fun `Loss retry · a crate he had found and a wound that has healed count after a retry`() {
        val attempt = night()
        attempt.at(Vec2(112.5, 119.4)) // Beside the hidden crate.
        attempt.at(Vec2(112.5, 119.4), quiet.copy(take = HIDDEN))
        applyHit(attempt.world, Hit(attempt.world.soldier.id, 40.0, Cause.BLADE, Vec2(112.5, 119.0), by = null))
        attempt.step(quiet)
        val worst = attempt.world.soldier.hp
        attempt.world.soldier.hp = 100.0
        attempt.at(ARMOURY)
        val goals = attempt.world.nightView().goals
        assertTrue(goals.cacheFound && goals.lowestHealth == worst && worst < 100.0)
        attempt.mustReturnHere("The goals")
        assertEquals(goals, attempt.world.nightView().goals)
    }

    @Test
    fun `Loss retry · a man felled by another hand is not his kill from cover`() {
        val shot = Rules.BASE.with(Stage.AI) { if (it.tick == 2L) applyHit(it, Hit(GUARD, 1000.0, Cause.BULLET, it.soldier.pos, by = null)) }
        val attempt = Attempt(chowki7(), shot, 7)
        repeat(3) { attempt.at(Vec2(73.0, 114.5), quiet.copy(aad = true)) }
        assertEquals(0.0, attempt.world.foe(GUARD)!!.hp)
        assertNotNull(attempt.world.soldier.shelter)
        assertEquals(0, attempt.world.nightView().goals.coverKills)
    }

    @Test
    fun `Loss retry · every level but Sherdil goes back to the step`() {
        for (difficulty in Difficulty.entries) {
            val attempt = night(difficulty)
            attempt.at(ARMOURY)
            attempt.fall()
            attempt.retry()
            assertEquals(if (difficulty == Difficulty.SHERDIL) "reach" else "plant", attempt.stepId, "$difficulty")
            assertEquals(difficulty, attempt.world.options.difficulty)
        }
    }

    @Test
    fun `Loss retry · a new night has the luck of its own seed`() {
        fun begun(seed: Long) = Attempt(chowki7(), Rules.BASE, seed).world.fingerprint()
        assertEquals(chowki7().start(8).fingerprint(), begun(8))
        assertNotEquals(begun(7), begun(8))
    }

    @Test
    fun `Loss retry · the first tick after a retry does not repeat what happened on the boundary`() {
        val attempt = night()
        attempt.at(ARMOURY)
        assertTrue(attempt.world.events.any { it is NightEvent.StepDone })
        attempt.fall()
        attempt.retry()
        attempt.step(quiet)
        assertEquals(emptyList(), attempt.world.events.filterIsInstance<NightEvent>())
    }
}

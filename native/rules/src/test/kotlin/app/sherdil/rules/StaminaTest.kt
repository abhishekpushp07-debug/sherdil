package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StaminaTest {
    private val player = Design.table("player").asJsonObject
    private val open = SCENARIOS.getValue("range")().copy(cover = emptyList(), foes = emptyList())
    private val rules = Rules.BASE
    private val sprint = Input(my = -1.0, sprint = true)

    private fun World.play(input: Input, ticks: Int): Double {
        repeat(ticks) { rules.step(this, input) }
        return soldier.stamina
    }

    @Test
    fun `Stamina · sprint drains and rest refills`() {
        val full = player.number("stamina")
        val refill = player.number("refill")
        val world = open.world(seed = 7)
        assertEquals(full, world.soldier.stamina)
        assertEquals(full - player.number("sprint_cost"), world.play(sprint, 30), 1e-9)
        assertEquals(88.0, world.soldier.stamina, 1e-9)
        assertEquals(95.0, world.play(Input(my = 0.4), 15), 1e-9)
        assertEquals(95.0 + refill / 30 * 10, world.play(Input(), 10), 1e-9)
        assertEquals(full, world.play(Input(), 1), "It never goes above full")
        assertEquals(full, world.play(Input(), 30))

        for (rest in listOf(Input(), Input(my = 0.4), Input(my = 1.0), Input(my = 1.0, stance = Stance.CROUCH), Input(my = 0.4, sprint = true))) {
            world.soldier.stamina = 50.0
            assertEquals(50.0 + refill, world.play(rest, 30), 1e-9, "$rest")
        }
    }

    // No rule starts a roll or a climb yet, so these tests set the action themselves.

    @Test
    fun `Stamina · rolling and climbing spend it`() {
        val cost = player.number("roll_cost")
        val world = open.world(seed = 7)
        val soldier = world.soldier
        assertTrue(payForRoll(world))
        assertEquals(100.0 - cost, soldier.stamina)
        soldier.action = Action.Roll(heading = 0.0, ticksLeft = 15)
        assertEquals(65.0, world.play(Input(), 15), "He pays once and does not rest while he rolls")

        soldier.action = Action.Climb(ticksLeft = 30)
        assertEquals(59.0, world.play(Input(), 30), 1e-9)
        assertEquals(53.0, world.play(sprint, 30), 1e-9, "Climbing costs the same whatever the stick says")
        soldier.action = null
        assertEquals(53.0 + 14.0, world.play(Input(), 30), 1e-9)

        soldier.stamina = cost - 0.001
        assertFalse(payForRoll(world))
        assertEquals(cost - 0.001, soldier.stamina, "A refused roll is free")
        soldier.stamina = cost
        assertTrue(payForRoll(world))
        assertEquals(0.0, soldier.stamina)
    }

    /** Plays one tick and answers with the gait. */
    private fun World.gait(input: Input): Gait {
        rules.step(this, input)
        return soldier.gait
    }

    private fun World.sprintUntilEmpty() {
        while (gait(sprint) == Gait.SPRINT && soldier.stamina > 0.0) check(tick < 300)
        assertEquals(0.0, soldier.stamina)
    }

    private val lockThenSprint = List(45) { Gait.RUN } + Gait.SPRINT

    @Test
    fun `Stamina · empty means no sprint for 1,5 s`() {
        val held = open.world(seed = 7)
        held.sprintUntilEmpty()
        assertEquals(250, held.tick)
        assertEquals(lockThenSprint, List(46) { held.gait(sprint) }, "Button held")

        // A roll needs the same wait, and then enough stamina to pay for it.
        val roller = open.world(seed = 7)
        roller.sprintUntilEmpty()
        repeat(45) {
            assertFalse(roller.soldier.copy().also { rested -> rested.stamina = 100.0 }.canRoll, "Refused tick ${it + 1}")
            rules.step(roller, Input())
        }
        assertEquals(21.0, roller.soldier.stamina, 1e-9)
        assertFalse(roller.soldier.canRoll)
        roller.soldier.stamina = 35.0
        assertTrue(roller.soldier.canRoll)

        // The last roll in him locks him just as long, counting the tick on which he pays.
        val last = open.world(seed = 7)
        last.soldier.stamina = 35.0
        assertTrue(payForRoll(last))
        assertEquals(lockThenSprint, List(46) { last.gait(sprint) }, "After a roll")
    }

    @Test
    fun `Stamina · a double push counts only after the wait`() {
        val full = Input(my = -1.0)
        /** Rests until this many ticks after he ran out, then pushes full, lets go and pushes full again. */
        fun doublePush(rest: Int): World {
            val world = open.world(seed = 7)
            world.sprintUntilEmpty()
            world.play(Input(), rest)
            assertEquals(Gait.RUN, world.gait(full))
            world.play(Input(), 1)
            return world
        }
        val early = doublePush(rest = 44)
        assertEquals(List(30) { Gait.RUN }, List(30) { early.gait(full) }, "The first push came on the last locked tick")
        val during = doublePush(rest = 20)
        assertEquals(List(60) { Gait.RUN }, List(60) { during.gait(full) }, "Holding on past the end does not start a sprint")
        assertEquals(Gait.SPRINT, doublePush(rest = 45).gait(full))

        // His last sprint ends for good, whether he keeps the stick full or lets go for a moment.
        for (released in listOf(0, 1, 9)) {
            val world = open.world(seed = 7)
            world.play(full, 1)
            world.play(Input(), 1)
            while (world.soldier.stamina > 0.0) assertEquals(Gait.SPRINT, world.gait(full))
            world.play(Input(), released)
            assertEquals(List(60) { Gait.RUN }, List(60) { world.gait(full) }, "Released for $released ticks")
        }
    }

    @Test
    fun `Stamina · running out again starts the wait again`() {
        val world = open.world(seed = 7)
        world.sprintUntilEmpty()
        world.play(Input(), 10)
        world.soldier.action = Action.Climb(ticksLeft = 60)
        while (world.soldier.stamina > 0.0) rules.step(world, Input())
        assertTrue(Event.Tired in world.events)
        world.soldier.action = null
        assertEquals(lockThenSprint, List(46) { world.gait(sprint) })
    }
}

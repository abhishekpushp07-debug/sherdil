package app.sherdil.firstnight

import app.sherdil.ai.fight.withFighting
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What players and other machines found wrong in the whole night. */
class NightFaultsTest {
    private val spots = (chowki7().steps[1] as Step.Plant).spots

    private fun night(rules: Rules = NIGHT_RULES) = Attempt(chowki7(), rules, seed = 5)

    private fun Attempt.wait(ticks: Int) = repeat(ticks) { step(Input(holdFire = true)) }

    @Test
    fun `Marker · without a device it leads to the nearest one on the ground, also when the clock waits for him`() {
        val attempt = night(Rules.BASE)
        attempt.world.soldier.pos = ARMOURY
        attempt.wait(1)
        fun leadsToDevice() {
            val nearest = attempt.world.items.filter { it.itemId == DEVICE }.minBy { distance(it.pos, attempt.world.soldier.pos) }
            assertEquals(nearest.pos, attempt.view().target)
        }
        leadsToDevice()
        repeat(ticks(60) + 6400) {
            attempt.wait(1)
            // One of them still attacks, or the post would be safe.
            for (foe in attempt.world.foes) if (foe.id != ChowkiId.SCOUT) foe.hp = 0.0
        }
        assertEquals("chowki7_defend", attempt.view().step?.id)
        assertEquals(0, attempt.view().secondsLeft)
        // First it sends him to the trench once.
        attempt.world.soldier.pos = checkNotNull(attempt.view().target)
        attempt.wait(1)
        leadsToDevice()
        attempt.step(Input(take = attempt.world.items.first { it.itemId == DEVICE }.id, holdFire = true))
    }

    /** The minute runs out. The guards are calm, and he is far from both. */
    private fun flare() = night().apply {
        world.soldier.pos = Vec2(20.0, 20.0)
        with(Night.of(world)) { arrived = 0 }
        wait(ticks(60) - 1)
    }

    @Test
    fun `Flare · it wakes the guards, who learn nothing about him, and stops nobody on his way to the hut`() {
        val attempt = flare()
        val guards = listOf(101L, 102L)
        fun state(id: Long) = mindOf(attempt.world, attempt.world.foe(id)!!).state
        for (id in guards) assertEquals<State>(State.Routine, state(id))
        attempt.wait(4)
        for (id in guards) {
            assertTrue(state(id) is State.Suspicious, "Guard $id is ${state(id)}")
            val clue = Senses.of(attempt.world)[id].clue!!
            assertTrue(distance(clue, attempt.world.foe(id)!!.pos) < 1.0, "He suspects his own place and no other")
        }
        for (id in 103L..106L) assertEquals<State>(State.Routine, state(id))
        attempt.world.soldier.hp = 0.0
        attempt.wait(1)
        assertEquals(Status.LOST, attempt.world.status)
        attempt.retry()
        val straight = flare()
        while (straight.world.tick < attempt.world.tick) straight.wait(1)
        attempt.wait(ticks(5))
        straight.wait(ticks(5))
        assertEquals(straight.world.fingerprint(), attempt.world.fingerprint())
    }

    @Test
    fun `Device · it lets a man who runs away go, and still fires at the next one who comes`() {
        val attempt = night(Rules.BASE.withFighting())
        with(Night.of(attempt.world)) {
            arrived = 0
            pressure = 0
            spotStates.fill(SpotState.ARMED)
        }
        attempt.world.soldier.pos = Vec2(20.0, 20.0)
        attempt.wait(1)
        val (runner, next) = attempt.world.foes.filter { it.id >= 103 }
        val before = spots[0].at + forward(spots[0].heading) * 5.0
        runner.pos = before
        mindOf(attempt.world, runner).out = true
        attempt.wait(5)
        assertEquals(SpotState.ARMED, attempt.view().spots[0])
        assertTrue(runner.hp > 0.0)
        next.pos = before
        attempt.wait(1)
        assertEquals(SpotState.SPENT, attempt.view().spots[0])
        assertTrue(runner.hp > 0.0, "It does not catch him with the other one either")
        assertTrue(next.hp <= 0.0)
    }
}

package app.sherdil.firstnight

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.n026.Escaped
import app.sherdil.rules.Input
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val FAR_AWAY = Vec2(20.0, 20.0)
private val IN_THE_TRENCH = Vec2(84.0, 114.3)

/** Decision 62: once the post is safe, whoever does not fight goes back the way he came. */
class CalledOffTest {
    /** All groups enter with the next tick, and the post is safe after this many seconds. He cannot fall. */
    private fun night(seconds: Int, at: Vec2) = Attempt(chowki7(), NIGHT_RULES, seed = 5).apply {
        world.foes.clear()
        world.soldier.pos = at
        world.soldier.hp = 1e9
        with(Night.of(world)) {
            arrived = 0
            pressure = world.tick - ticks(defend.seconds - seconds)
            choosesPlace = true
            spotStates.fill(SpotState.SPENT)
        }
    }

    private val calls = mutableListOf<List<Long>>()
    private val escaped = mutableListOf<Long>()
    private val Attempt.night get() = Night.of(world)
    private val Attempt.fighters get() = world.foes.filter { it.hp > 0.0 && Minds.of(world)[it].state.let { state -> state is State.Combat || state is State.Lost } }.map { it.id }

    /** The hut never burns down. */
    private fun Attempt.next(input: Input = Input(holdFire = true)) {
        night.hutLoss = 0
        step(input)
        assertEquals(Status.PLAYING, world.status)
        world.events.filterIsInstance<NightEvent.BrokeOff>().mapTo(calls) { it.men }
        world.events.filterIsInstance<Escaped>().mapTo(escaped) { it.who }
    }

    private fun Attempt.untilSafe() {
        while (!night.postHeld) next()
    }

    private fun Attempt.everyoneLeaves() {
        repeat(ticks(120)) { if (world.foes.isEmpty()) return else next() }
        error("They stay: ${world.foes.map { it.id to it.pos }}")
    }

    @Test
    fun `Called off · when the post is safe a late west man goes back the way he came`() {
        val attempt = night(seconds = 20, at = FAR_AWAY)
        attempt.untilSafe()
        val late = attempt.world.foes.map { it.id }
        assertTrue(ChowkiId.SCOUT in late)
        assertEquals(listOf(late), calls, "One call for all of them")
        val last = mutableMapOf<Long, Vec2>()
        repeat(ticks(60)) {
            attempt.world.foes.associateTo(last) { it.id to it.pos }
            if (attempt.world.foes.isNotEmpty()) attempt.next()
        }
        assertEquals(late.toSet(), escaped.toSet())
        for (man in attempt.night.mission.roster.filter { it.id in late }) assertTrue(distance(last.getValue(man.id), man.pos) <= 3.0, "${man.id} left at ${last[man.id]}")
        assertEquals(1, calls.size)
    }

    @Test
    fun `Called off · whoever is still in a fight stays in it, and leaves when it is over`() {
        val attempt = night(seconds = 25, at = IN_THE_TRENCH)
        attempt.untilSafe()
        val fighting = attempt.fighters
        assertTrue(fighting.size >= 2, "Only $fighting fight")
        val others = attempt.world.foes.map { it.id } - fighting
        assertTrue(others.isNotEmpty())
        assertEquals(listOf(others), calls)
        repeat(ticks(5)) {
            val before = attempt.fighters
            attempt.next()
            assertTrue(attempt.world.foes.none { it.id in before && it.id in attempt.fighters && it.leaving })
        }
        attempt.world.soldier.pos = FAR_AWAY
        attempt.everyoneLeaves()
        assertEquals((others + fighting).toSet(), calls.flatten().toSet())
    }

    @Test
    fun `Called off · the radio lies where the scout turned round, and the night can be finished`() {
        val attempt = night(seconds = 20, at = FAR_AWAY)
        attempt.untilSafe()
        val turned = assertNotNull(attempt.world.foe(ChowkiId.SCOUT)).pos
        attempt.everyoneLeaves()
        assertEquals(turned, attempt.night.radioAt)
        attempt.world.soldier.pos = turned
        val radio = attempt.night.collect.radio
        for (take in listOf(null, radio, radio, null)) attempt.next(Input(take = take, holdFire = true))
        assertEquals(attempt.night.mark, attempt.night.step)
    }

    @Test
    fun `Called off · a guard of the post never came with a group, so he stays`() {
        val guards = chowki7().start(seed = 5).foes
        val attempt = night(seconds = 20, at = FAR_AWAY)
        attempt.world.foes += guards
        attempt.untilSafe()
        assertEquals(1, calls.size)
        assertTrue(guards.none { it.id in calls[0] }, "$calls")
    }

    @Test
    fun `Called off · nobody is called off before the post is safe`() {
        val attempt = night(seconds = 20, at = FAR_AWAY)
        repeat(ticks(19)) { attempt.next() }
        assertEquals(emptyList(), calls)
        assertNull(attempt.world.foes.find { it.leaving })
    }
}

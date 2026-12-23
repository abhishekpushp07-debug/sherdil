package app.sherdil.firstnight

import app.sherdil.rules.Input
import app.sherdil.rules.InputLog
import app.sherdil.rules.Status
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** A night against the real enemies, with every input a player gave. */
private class Recorded(seed: Long, plan: Plan) {
    val attempt = Attempt(chowki7(), NIGHT_RULES, seed)
    val log = InputLog("chowki7", seed)
    val steps = mutableListOf<String>()
    private val me = Player(attempt)
    private val controls = iterator { plan(me) }

    fun play(until: () -> Boolean) = apply {
        while (me.playing && attempt.world.tick < ticks(15 * 60) && !until()) {
            val input = if (controls.hasNext()) controls.next() else Input()
            log.record(attempt.world, input)
            attempt.step(input)
            attempt.world.events.filterIsInstance<NightEvent.StepDone>().mapTo(steps) { it.step }
        }
    }
}

class CacheSkippedTest {
    private val hidden = checkNotNull(chowki7().cache)
    private fun Attempt.lies(item: Long) = world.items.find { it.id == item }?.pos

    @Test
    fun `Cache · a recorded win lights the signal with the cache unopened, and plays again the same`() {
        // It records the win now, so a changed map needs no new file. Any of these nights will do.
        val night = (1L..10L).asSequence().map { seed -> Recorded(seed, shelf).play { false } }.find { it.attempt.world.status == Status.WON }
        assertNotNull(night, "The careful player no longer wins one of ten nights")
        assertEquals(chowki7().steps.map { it.id }, night.steps)
        assertEquals(0, night.attempt.run, "He needed a retry")
        assertFalse(night.attempt.view().goals.cacheFound)
        assertEquals(chowki7().scenario.items.first { it.id == hidden }.pos, night.attempt.lies(hidden))
        assertTrue(night.log.entries.none { (_, input) -> input.take == hidden })

        val again = chowki7().replay(night.log, NIGHT_RULES)
        assertEquals(Status.WON, again.status)
        assertEquals(night.attempt.world.fingerprint(), again.fingerprint())
        assertFalse(again.nightView().goals.cacheFound)
    }

    @Test
    fun `Cache · a player who opens it meets that goal`() {
        val night = Recorded(1, tank)
        night.play { night.attempt.view().goals.cacheFound }
        assertTrue(night.attempt.view().goals.cacheFound, "He passed the tank and never found it")
        assertEquals(hidden, night.log.entries.last().second.take)
        assertTrue(chowki7().replay(night.log, NIGHT_RULES).nightView().goals.cacheFound)
    }
}

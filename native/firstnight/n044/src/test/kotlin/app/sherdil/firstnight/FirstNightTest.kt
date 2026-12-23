package app.sherdil.firstnight

import app.sherdil.firstnight.loss.Player
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.Options
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FirstNightTest {
    /** Parts of the night that nobody can save yet. The list only ever gets shorter: Night, and the memory of the director. */
    private val unsaved = setOf("n039", "n027")

    private fun Attempt.playing() = world.status == Status.PLAYING && world.tick < 120 * TICKS_PER_SECOND

    @Test
    fun `First night · it plays tick for tick like the night put together by hand`() {
        for (options in listOf(Options(), Options(Difficulty.SHERDIL))) {
            val whole = FirstNight.attempt(seed = 7, options, SaveSlot.PRACTICE)
            assertEquals(SaveSlot.PRACTICE to options, whole.slot to whole.world.options)
            assertEquals(SaveSlot.CAMPAIGN, FirstNight.attempt(seed = 7).slot)
            val byHand = Attempt(chowki7(), NIGHT_RULES, seed = 7, options)
            val nights = listOf(whole, byHand).map { it to Player() }
            var shots = 0
            while (byHand.playing()) {
                for ((night, player) in nights) night.step(player.work(night.world))
                assertEquals(byHand.world.fingerprint(), whole.world.fingerprint(), "Tick ${byHand.world.tick}")
                shots += byHand.world.events.count { it is Event.Shot && it.target == 0L }
            }
            assertTrue(shots > 0, "Nobody shot at him")
        }
    }

    @Test
    fun `First night · every part of it can be saved, except the ones still waiting for their codec`() {
        val night = FirstNight.attempt(seed = 7)
        val player = Player()
        val parts = mutableSetOf<String>()
        while (night.playing()) {
            night.step(player.work(night.world))
            parts += night.world.parts.keys
        }
        val saved = FirstNight.codecs.map { it.name }
        assertEquals(saved.distinct(), saved)
        assertEquals(unsaved, parts - saved.toSet(), "These parts have no codec. Shorten the list when one gets it")
        assertEquals(emptySet(), saved.toSet() - parts, "These codecs are for parts that no night has")
    }
}

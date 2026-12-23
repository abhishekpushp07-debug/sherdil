package app.sherdil.ai.n026

import app.sherdil.ai.n026.tools.LAST_MAN
import app.sherdil.ai.n026.tools.RUNNER
import app.sherdil.ai.n026.tools.Story
import app.sherdil.ai.n026.tools.humanReaction
import app.sherdil.ai.n026.tools.playStaged
import app.sherdil.rules.Event
import app.sherdil.rules.distance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The real phases together, with real guns. The test only plays, and writes nothing into the world. */
class RealTest {
    /** The scene says what is staged in it. */
    @Test
    fun `Real · a squad loses heart, one runs, one gives up near the soldier and is tied`() {
        for (seed in 1L..20L) {
            val story = mutableListOf<Event>()
            val world = playStaged(seed) { world ->
                story += world.events.filter { it is NerveLost || it is Escaped || it is Surrendered || it is Tied }
                for (kill in world.events.filterIsInstance<Event.Kill>()) assertEquals(world.soldier.id, kill.who, "Seed $seed, tick ${world.tick}: $kill")
                if (Surrendered(LAST_MAN) in world.events) {
                    val metres = distance(world.foe(LAST_MAN)!!.pos, world.soldier.pos)
                    assertTrue(metres <= 20.0, "Seed $seed: he gave up $metres m away")
                }
            }
            assertEquals(
                listOf(NerveLost(1, NerveLevel.SHAKEN), Escaped(RUNNER), NerveLost(1, NerveLevel.BROKEN), Surrendered(LAST_MAN), Tied(LAST_MAN)),
                story, "Seed $seed, tick ${world.tick}, his health is ${world.soldier.hp}",
            )
        }
    }

    /** Nothing here depends on who wins. How often he wins is printed by the arena "measure". */
    @Test
    fun `Real · an open fight breaks no rule on any seed`() {
        assertEquals(emptyList(), (1L..40L).flatMap { Story(it).faults })
    }

    @Test
    fun `Real · the player of the open fight reacts like a person, and in the same way on the same seed`() {
        fun times(seed: Long) = humanReaction(seed).let { react -> List(500) { react() } }
        assertEquals((11..21).toSet(), times(1).toSet(), "From 0.35 to 0.7 s, in whole ticks")
        assertEquals(times(1), times(1))
        assertEquals(false, times(1) == times(2))
        assertEquals(Story(3).toString(), Story(3).toString())
    }
}

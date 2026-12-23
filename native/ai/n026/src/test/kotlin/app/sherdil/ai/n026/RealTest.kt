package app.sherdil.ai.n026

import app.sherdil.ai.n026.tools.Story
import kotlin.test.Test
import kotlin.test.assertEquals

/** The real phases together, with real guns and nobody made stronger or weaker. */
class RealTest {
    @Test
    fun `Real · a squad breaks and a man near the soldier gives up`() {
        val stories = (1L..40L).map { Story(it) }
        println(stories.joinToString("\n"))
        assertEquals(emptyList(), stories.flatMap { it.faults }, "These may happen on no seed")

        // Measured: he lives through 37, they break in 37, the man near him gives up in 29, and 18 stories are complete.
        // One unlucky seed is no failure, but a real decline is.
        val counted = listOf(stories.count { it.lives }, stories.count { it.breaks }, stories.count { it.gaveUpAfter != null }, stories.count { it.complete })
        val least = listOf(32, 32, 22, 12)
        assertEquals(true, counted.zip(least).all { (count, minimum) -> count >= minimum }, "Lives, breaks, surrenders and complete stories: $counted, at least $least")
    }
}

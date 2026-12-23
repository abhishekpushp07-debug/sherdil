package app.sherdil.ai.n027

import app.sherdil.rules.Difficulty
import kotlin.test.Test
import kotlin.test.assertEquals

class LevelBookTest {
    @Test
    fun `Director · the save remembers the level`() {
        // A save from before the levels names none, so all of it reads as Jawan.
        val old = LevelBook(best = mapOf("chowki7" to Best(ticks = 9_000, kills = 11)))
        assertEquals(Difficulty.JAWAN, LevelBook().chosen)
        assertEquals(Difficulty.JAWAN, old.chosen)
        assertEquals(Difficulty.JAWAN, old.best.getValue("chowki7").level)

        val book = old.copy(chosen = Difficulty.COMMANDO)
        val easy = book.record("camp", Best(ticks = 3_000, kills = 6, Difficulty.RANGROOT))
        assertEquals(Difficulty.RANGROOT, easy.best.getValue("camp").level, "The level he played on, not the one he has chosen")
        assertEquals(Difficulty.COMMANDO, easy.chosen)
        assertEquals(old.best["chowki7"], easy.best["chowki7"], "The other missions keep theirs")

        // A slower win changes nothing. In the same time more kills are better, and then the harder level.
        fun after(result: Best) = easy.record("camp", result).best.getValue("camp")
        val best = easy.best.getValue("camp")
        assertEquals(best, after(Best(3_001, 9, Difficulty.SHERDIL)))
        assertEquals(best, after(Best(3_000, 5, Difficulty.SHERDIL)))
        for (better in listOf(Best(2_999, 0, Difficulty.JAWAN), Best(3_000, 7, Difficulty.RANGROOT), Best(3_000, 6, Difficulty.JAWAN))) {
            assertEquals(better, after(better))
        }
    }
}

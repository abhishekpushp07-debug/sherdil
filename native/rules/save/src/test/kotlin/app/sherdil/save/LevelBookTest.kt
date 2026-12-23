package app.sherdil.save

import app.sherdil.rules.Difficulty
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class LevelBookTest {
    private val book = LevelBook(Difficulty.COMMANDO, mapOf("camp" to Best(ticks = 3_000, kills = 6, Difficulty.RANGROOT), "chowki7" to Best(ticks = 9_000, kills = 11)))

    @Test
    fun `Levels · a win replaces the best one only when it is better`() {
        fun after(win: Best) = book.record("camp", win)
        for (worse in listOf(Best(3_001, 9, Difficulty.RANGROOT), Best(3_000, 5, Difficulty.RANGROOT), book.best.getValue("camp"))) assertEquals(book, after(worse))
        for (better in listOf(Best(9_000, 0, Difficulty.JAWAN), Best(2_999, 0, Difficulty.RANGROOT), Best(3_000, 7, Difficulty.RANGROOT))) {
            assertEquals(book.copy(best = book.best + ("camp" to better)), after(better))
        }
        assertEquals(3, book.record("ridge", Best(1, 0)).best.size)
    }

    @Test
    fun `Levels · the chosen level and every best win come back from the file`() {
        val profile = Profile(Language.HINDI, levels = book)
        assertEquals(profile, Profile.read(profile.write()))
    }

    @Test
    fun `Levels · a new profile, and one with only a language chosen, open as Jawan with no wins`() {
        for (profile in listOf(Profile(), Profile(Language.HINDI))) assertEquals(LevelBook(Difficulty.JAWAN, emptyMap()), Profile.read(profile.write())?.levels)
    }

    @Test
    fun `Levels · an impossible win and a mission that stands there twice are refused`() {
        for ((ticks, kills) in listOf(0L to 1, -5L to 1, 5L to -1)) assertFailsWith<IllegalArgumentException> { Best(ticks, kills) }
        val bytes = Profile(levels = LevelBook(best = mapOf("aa" to Best(5, 1), "bb" to Best(5, 1)))).write()
        val at = (0 until bytes.size - 1).single { bytes[it] == 'b'.code.toByte() && bytes[it + 1] == 'b'.code.toByte() }
        assertNull(Profile.read(bytes.copyOf().also { it.fill('a'.code.toByte(), at, at + 2) }.resealed()))
    }
}

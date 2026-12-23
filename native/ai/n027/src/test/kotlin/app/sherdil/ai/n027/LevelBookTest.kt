package app.sherdil.ai.n027

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Words
import app.sherdil.save.Best
import app.sherdil.save.Language
import app.sherdil.save.LevelBook
import app.sherdil.save.Profile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LevelBookTest {
    @Test
    fun `Director · the save remembers the level`() {
        fun kept(book: LevelBook) = Profile.read(Profile(Language.HINDI, levels = book).write())?.levels
        // No save without levels was ever released. A player who never chose one plays on Jawan.
        assertEquals(LevelBook(Difficulty.JAWAN, emptyMap()), Profile.read(Profile(Language.HINDI).write())?.levels)
        for (level in Difficulty.entries) assertEquals(level, kept(assertNotNull(LevelBook().choose(level, inMission = false)))?.chosen)

        val old = LevelBook(best = mapOf("chowki7" to Best(ticks = 9_000, kills = 11)))
        val book = old.copy(chosen = Difficulty.COMMANDO)
        val easy = book.record("camp", Best(ticks = 3_000, kills = 6, Difficulty.RANGROOT))
        assertEquals(Difficulty.RANGROOT, easy.best.getValue("camp").level, "The level he played on, not the one he has chosen")
        assertEquals(Difficulty.COMMANDO, easy.chosen)
        assertEquals(old.best["chowki7"], easy.best["chowki7"], "The other missions keep theirs")
        assertEquals(easy, kept(easy), "Every win keeps its level on disk")

        // A harder level counts first, however slow the win was. On the same level it is the time, and then the kills.
        val best = Best(ticks = 3_000, kills = 6, Difficulty.JAWAN)
        fun after(result: Best) = book.record("camp", best).record("camp", result).best.getValue("camp")
        for (worse in listOf(Best(1, 99, Difficulty.RANGROOT), Best(3_001, 99, Difficulty.JAWAN), Best(3_000, 5, Difficulty.JAWAN))) {
            assertEquals(best, after(worse), "$worse must not wipe it out")
        }
        for (better in listOf(Best(9_000, 0, Difficulty.COMMANDO), Best(2_999, 0, Difficulty.JAWAN), Best(3_000, 7, Difficulty.JAWAN))) {
            assertEquals(better, after(better))
        }
    }

    @Test
    fun `Director · the level changes only between missions`() {
        val book = LevelBook(best = mapOf("camp" to Best(ticks = 3_000, kills = 6)))
        for (level in Difficulty.entries) {
            assertEquals(book.copy(chosen = level), book.choose(level, inMission = false))
            assertNull(book.choose(level, inMission = true), "$level is refused, even the one he plays on")
        }

        val choices = LevelBook(Difficulty.COMMANDO).choices()
        assertEquals(Difficulty.entries, choices.map { it.level }, "Four levels, the easiest first")
        assertEquals(listOf(Difficulty.COMMANDO), choices.filter { it.chosen }.map { it.level })
        val names = choices.map { it.text.title }
        assertEquals(Design.rows("difficulty").values.map { it.get("name").asString }, names.map { it.english })
        assertEquals(names.map { it.english }, names.map { it.hinglish })
        for (words in listOf(names, choices.map { it.text.note })) {
            for (each in listOf(words.map { it.hinglish }, words.map { it.hindi }, words.map { it.english })) assertEquals(4, each.toSet().size, "$each")
            assertTrue(words.all { it.hindi.any { letter -> letter in 'ऀ'..'ॿ' } }, "Hindi is written in its own letters")
            assertTrue(words.all { (it.hinglish + it.english).all { letter -> letter < '\u0080' } })
        }
        // A note may promise a pause only where the director gives one.
        for (choice in choices) assertEquals(choice.level.row.eases, "breather" in choice.text.note.english, "${choice.level}")
    }

    @Test
    fun `Director · records show the level`() {
        // He has chosen another level since.
        val book = LevelBook(Difficulty.RANGROOT)
            .record("chowki7", Best(ticks = 9_000, kills = 11, Difficulty.COMMANDO))
            .record("camp", Best(ticks = 3_000, kills = 6, Difficulty.SHERDIL))
        assertEquals(
            listOf("Commando", "कमांडो", "Commando"),
            Language.entries.map { book.recordRow("chowki7", it)?.level }, "In Hinglish, Hindi and English",
        )
        assertEquals(RecordRow(ticks = 3_000, kills = 6, "शेरदिल"), book.recordRow("camp", Language.HINDI))
        for (language in Language.entries) {
            assertNull(book.recordRow("yard", language), "A mission he never won has no row and names no level")
            assertEquals(Difficulty.JAWAN.text.title.of(language), LevelBook(best = mapOf("old" to Best(1, 1))).recordRow("old", language)?.level)
        }
        val words = Words("a", "b", "c")
        assertEquals(listOf("a", "b", "c"), Language.entries.map { words.of(it) })
    }
}

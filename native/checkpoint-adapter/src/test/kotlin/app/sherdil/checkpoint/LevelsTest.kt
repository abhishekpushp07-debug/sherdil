package app.sherdil.checkpoint

import app.sherdil.rules.Difficulty
import app.sherdil.save.Best
import app.sherdil.save.Claim
import app.sherdil.save.Language
import app.sherdil.save.LevelBook
import app.sherdil.save.Profile
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class LevelsTest {
    private val disk = MemoryFiles()
    private val profiles get() = ProfileStore(disk)
    private val slow = Best(ticks = 9_000, kills = 11, Difficulty.COMMANDO)
    private val fast = Best(ticks = 3_000, kills = 6, Difficulty.COMMANDO)

    /** The second file cannot be written, so only the first one has what is new. */
    private fun half() = ProfileStore(object : Files by disk {
        override fun create(name: String) = if (name.startsWith("profile.copy")) throw IOException("The disk is full") else disk.create(name)
    })

    @Test
    fun `Levels · the chosen level and the best wins stay through every other change of the profile`() {
        profiles.chooseLanguage(Language.HINDI)
        profiles.chooseLevel(Difficulty.COMMANDO)
        assertEquals(emptySet(), profiles.recordWin("camp", slow))
        val kept = LevelBook(Difficulty.COMMANDO, mapOf("camp" to slow))
        profiles.begin(5)
        profiles.claim(Claim(5, "plant"))
        profiles.win(5, "camp", slow) { it - 1 }
        assertEquals(Profile(Language.HINDI, setOf(Claim(5, "plant"), Claim(5, "camp_won")), setOf(5), 99, setOf(5), kept), profiles.open())
        repeat(2) { profiles.recordWin("camp", slow) }
        assertEquals(kept, profiles.open().levels)
    }

    @Test
    fun `Levels · choosing one thing leaves the others as they are, in whatever order he does it`() {
        profiles.chooseLevel(Difficulty.COMMANDO)
        profiles.recordWin("camp", slow)
        profiles.chooseLanguage(Language.HINDI)
        assertEquals(Language.HINDI to LevelBook(Difficulty.COMMANDO, mapOf("camp" to slow)), profiles.open().run { language to levels })
        profiles.chooseLevel(Difficulty.RANGROOT)
        assertEquals(Language.HINDI to LevelBook(Difficulty.RANGROOT, mapOf("camp" to slow)), profiles.open().run { language to levels })
    }

    @Test
    fun `Levels · a win that reached one file, or lost one of the two, is never older than before and can be told again`() {
        for (lost in listOf(null, "profile.save", "profile.copy")) {
            disk.content.clear()
            profiles.chooseLevel(Difficulty.COMMANDO)
            profiles.recordWin("camp", slow)
            assertFailsWith<IOException> { half().recordWin("camp", fast) }
            lost?.let(disk.content::remove)
            assertContains(listOf(slow, fast), profiles.open().levels.best["camp"])
            profiles.recordWin("camp", fast)
            assertEquals(LevelBook(Difficulty.COMMANDO, mapOf("camp" to fast)), profiles.open().levels)
        }
    }

    @Test
    fun `Levels · each mission keeps the better win of the two files, whichever file has it`() {
        fun file(chosen: Difficulty, camp: Best, ridge: Best) = Profile(levels = LevelBook(chosen, mapOf("camp" to camp, "ridge" to ridge))).write()
        disk.content["profile.save"] = file(Difficulty.JAWAN, slow, fast)
        disk.content["profile.copy"] = file(Difficulty.COMMANDO, fast, slow)
        assertEquals(LevelBook(Difficulty.JAWAN, mapOf("camp" to fast, "ridge" to fast)), profiles.open().levels)
    }

    @Test
    fun `Levels · a result that a broken save left in one file is paid when a win is recorded`() {
        val claim = Claim(5, "plant")
        profiles.begin(5)
        assertFailsWith<IOException> { half().claim(claim) }
        assertEquals(setOf(claim), profiles.recordWin("camp", slow))
    }

    @Test
    fun `Levels · whenever the power fails, the win from before or the new one is there`() {
        val before = ForgetfulFiles().also { ProfileStore(it).recordWin("camp", slow) }.leftovers().single().content
        for (at in 0..500) {
            val torn = ForgetfulFiles(before)
            runCatching { ProfileStore(FaultyFiles(torn, at, Fault.DIES)).recordWin("camp", fast) }
            for (left in torn.leftovers()) assertContains(listOf(slow, fast), ProfileStore(left).open().levels.best["camp"], "Step $at")
        }
    }
}

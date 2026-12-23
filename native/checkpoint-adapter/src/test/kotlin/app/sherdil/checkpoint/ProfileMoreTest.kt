package app.sherdil.checkpoint

import app.sherdil.save.Claim
import app.sherdil.save.Language
import app.sherdil.save.Profile
import java.io.File
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.io.TempDir

class ProfileMoreTest {
    @TempDir
    lateinit var folder: File
    private val profiles get() = ProfileStore(disk(folder))
    private val claim = Claim(attempt = 5_000_000_005, "plant")

    @Test
    fun `Profile · several attempts are paid side by side, whatever their numbers are`() {
        val claims = listOf(claim, claim.copy(attempt = 6), claim.copy(attempt = -7))
        for (each in claims) profiles.begin(each.attempt)
        for (each in claims) assertEquals(setOf(each), profiles.claim(each))
    }

    @Test
    fun `Profile · a paid result is not among those to pay when a save or a new attempt mends a lost file`() {
        profiles.begin(claim.attempt)
        profiles.claim(claim)
        for (name in listOf("profile.save", "profile.copy")) {
            File(folder, name).delete()
            assertEquals(emptySet(), profiles.chooseLanguage(Language.HINDI))
            File(folder, name).writeText("spoilt")
            assertEquals(emptySet(), profiles.begin(attempt = name.length.toLong()))
        }
    }

    @Test
    fun `Profile · the language chosen last counts, although only one file has it`() {
        profiles.chooseLanguage(Language.HINDI)
        val full = object : Files by disk(folder) {
            override fun create(name: String) = if (name.startsWith("profile.copy")) throw IOException("The disk is full") else disk(folder).create(name)
        }
        assertFailsWith<IOException> { ProfileStore(full).chooseLanguage(Language.ENGLISH) }
        assertEquals(Language.ENGLISH, profiles.open().language)
    }
}

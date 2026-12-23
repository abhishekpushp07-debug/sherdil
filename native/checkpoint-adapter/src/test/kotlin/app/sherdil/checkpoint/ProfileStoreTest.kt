package app.sherdil.checkpoint

import app.sherdil.save.Language
import app.sherdil.save.Profile
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ProfileStoreTest {
    @TempDir
    lateinit var folder: File
    private val profiles get() = ProfileStore(DiskFiles(folder))
    private val checkpoints get() = CheckpointStore(DiskFiles(folder), RECORDS)

    @Test
    fun `Profile · a language chosen after a checkpoint stays when the checkpoint is loaded`() {
        assertEquals(Profile(), profiles.open())
        profiles.save(Profile(Language.HINDI))
        assertIs<Saved.Done>(checkpoints.save(capture(rounds = 13)))
        profiles.save(Profile(Language.ENGLISH))

        assertEquals(13, checkpoints.open().rounds)
        assertEquals(Language.ENGLISH, profiles.open().language)
    }

    @Test
    fun `Profile · damage to the profile leaves the checkpoint alone, and the other way round`() {
        profiles.save(Profile(Language.HINDI))
        checkpoints.save(capture(rounds = 13))
        val (profile, checkpoint) = listOf("profile.save", "checkpoint.save").map { File(folder, it) }

        checkpoint.appendText("x")
        assertEquals(Language.HINDI, profiles.open().language)
        checkpoints.save(capture(rounds = 14))

        profile.appendText("x")
        assertEquals(14, checkpoints.open().rounds)
        assertEquals(Profile(), profiles.open())
    }

    @Test
    fun `Profile · a profile that cannot be read is kept aside before a new one is written`() {
        val strange = "from a newer game".toByteArray()
        repeat(2) {
            File(folder, "profile.save").writeBytes(strange)
            profiles.save(Profile(Language.ENGLISH))
        }

        assertEquals(Language.ENGLISH, profiles.open().language)
        for (name in listOf("profile.save.kept1", "profile.save.kept2")) assertContentEquals(strange, File(folder, name).readBytes())
    }
}

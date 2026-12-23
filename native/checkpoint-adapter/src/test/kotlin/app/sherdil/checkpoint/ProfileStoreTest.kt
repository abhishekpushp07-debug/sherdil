package app.sherdil.checkpoint

import app.sherdil.save.Language
import app.sherdil.save.Profile
import java.io.File
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import org.junit.jupiter.api.io.TempDir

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

    @Test
    fun `Profile · saving again and again leaves one file, and opening a strange one moves nothing`() {
        repeat(3) { profiles.save(Profile(Language.HINDI)) }
        assertEquals(listOf("profile.save"), folder.list()!!.toList())

        val strange = "from a newer game".toByteArray()
        File(folder, "profile.save").writeBytes(strange)
        assertEquals(Profile(), profiles.open())
        assertEquals(listOf("profile.save"), folder.list()!!.toList())
        assertContentEquals(strange, File(folder, "profile.save").readBytes())
    }

    @Test
    fun `Files · a move that did not happen is reported`() {
        assertFailsWith<IOException> { DiskFiles(folder).rename("nothing", "something") }
    }

    /** Records what a store asks of the disk. */
    private class Spy(private val real: Files, val asked: MutableList<String> = mutableListOf()) : Files by real {
        override fun create(name: String): Output = real.create(name).let { out ->
            asked += "create $name"
            object : Output {
                override fun write(bytes: ByteArray) = out.write(bytes).also { asked += "write" }
                override fun sync() = out.sync().also { asked += "sync" }
                override fun close() = out.close().also { asked += "close" }
            }
        }

        override fun rename(from: String, to: String) = real.rename(from, to).also { asked += "rename $from $to" }
    }

    @Test
    fun `Files · a new profile is on the disk before it takes the old one's place`() {
        val spy = Spy(DiskFiles(folder))
        ProfileStore(spy).save(Profile())
        assertEquals(listOf("create profile.save.tmp", "write", "sync", "close", "rename profile.save.tmp profile.save"), spy.asked)
    }
}

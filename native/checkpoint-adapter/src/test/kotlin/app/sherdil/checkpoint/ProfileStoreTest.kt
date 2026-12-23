package app.sherdil.checkpoint

import app.sherdil.save.Claim
import app.sherdil.save.Language
import app.sherdil.save.Profile
import java.io.File
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

class ProfileStoreTest {
    @TempDir
    lateinit var folder: File
    private val profiles get() = ProfileStore(disk(folder))
    private val checkpoints get() = CheckpointStore(disk(folder), RECORDS)

    @Test
    fun `Profile · a language chosen after a checkpoint stays when the checkpoint is loaded`() {
        assertEquals(Profile(), profiles.open())
        profiles.chooseLanguage(Language.HINDI)
        assertIs<Saved.Done>(checkpoints.save(capture(rounds = 13)))
        profiles.chooseLanguage(Language.ENGLISH)

        assertEquals(13, checkpoints.open().rounds)
        assertEquals(Language.ENGLISH, profiles.open().language)
    }

    @Test
    fun `Profile · damage to the profile leaves the checkpoint alone, and the other way round`() {
        profiles.chooseLanguage(Language.HINDI)
        checkpoints.save(capture(rounds = 13))
        val (profile, checkpoint) = listOf("profile.save", "checkpoint.save").map { File(folder, it) }

        checkpoint.appendText("x")
        assertEquals(Language.HINDI, profiles.open().language)
        checkpoints.save(capture(rounds = 14))

        profile.appendText("x")
        assertEquals(14, checkpoints.open().rounds)
        assertEquals(Language.HINDI, profiles.open().language)
    }

    @Test
    fun `Profile · a profile that cannot be read is kept aside before a new one is written`() {
        val strange = "from a newer game".toByteArray()
        repeat(2) {
            File(folder, "profile.save").writeBytes(strange)
            profiles.chooseLanguage(Language.ENGLISH)
        }

        assertEquals(Language.ENGLISH, profiles.open().language)
        for (name in listOf("profile.save.kept1", "profile.save.kept2")) assertContentEquals(strange, File(folder, name).readBytes())
    }

    @Test
    fun `Profile · saving again and again leaves two files, and opening a strange one moves nothing`() {
        repeat(3) { profiles.chooseLanguage(Language.HINDI) }
        assertEquals(listOf("profile.copy", "profile.save"), folder.list()!!.sorted())

        val strange = "from a newer game".toByteArray()
        File(folder, "profile.save").writeBytes(strange)
        assertEquals(Language.HINDI, profiles.open().language)
        assertEquals(listOf("profile.copy", "profile.save"), folder.list()!!.sorted())
        assertContentEquals(strange, File(folder, "profile.save").readBytes())
    }

    @Test
    fun `Files · a move that did not happen is reported`() {
        assertFailsWith<IOException> { disk(folder).rename("nothing", "something") }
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
        val spy = Spy(disk(folder))
        ProfileStore(spy).chooseLanguage(Language.HINGLISH)
        assertEquals(
            listOf("profile.save", "profile.copy").flatMap { listOf("create $it.tmp", "write", "sync", "close", "rename $it.tmp $it") }, spy.asked,
        )
    }

    private val claim = Claim(attempt = 5, "plant")
    private fun begun() {
        profiles.chooseLanguage(Language.HINDI)
        profiles.begin(attempt = 5)
    }

    private fun ProfileStore.pays(claim: Claim) = claim in claim(claim)
    private fun spoil(vararg names: String) = names.forEach { File(folder, it).writeText("spoilt") }

    @Test
    fun `Profile · whichever one of its files is spoilt, a paid result is not paid again and the language stays`() {
        for (name in listOf("profile.save", "profile.copy")) {
            folder.listFiles()!!.forEach { it.delete() }
            begun()
            assertTrue(profiles.pays(claim))
            spoil(name)
            assertFalse(profiles.pays(claim), "Paid twice after $name was spoilt")
            assertEquals(Language.HINDI, profiles.open().language)
            assertTrue(profiles.pays(claim.copy(result = "defend")), "Another result still pays")
            // Saving has mended both files, so now the other one may be lost.
            spoil(if (name == "profile.save") "profile.copy" else "profile.save")
            assertFalse(profiles.pays(claim.copy(result = "defend")))
        }
    }

    @Test
    fun `Profile · when both files are spoilt, they are kept, and only an attempt that begins afterwards is paid`() {
        begun()
        assertTrue(profiles.pays(claim))
        spoil("profile.save", "profile.copy")

        assertEquals(Profile(), profiles.open())
        assertFalse(profiles.pays(claim))
        assertFalse(profiles.pays(claim.copy(result = "defend")), "Nobody can tell whether it was paid before")
        profiles.begin(attempt = 6)
        assertTrue(profiles.pays(Claim(attempt = 6, "plant")))
        for (name in listOf("profile.save.kept1", "profile.copy.kept1")) assertEquals("spoilt", File(folder, name).readText())
    }

    @Test
    fun `Profile · nothing is paid until both files have the result, and then it is paid once`() {
        begun()
        var broken = true
        val files = object : Files by disk(folder) {
            override fun create(name: String) = if (broken && name.startsWith("profile.copy")) throw IOException("The disk is full") else disk(folder).create(name)
        }
        val store = ProfileStore(files)
        repeat(2) { assertFailsWith<IOException> { store.claim(claim) } }
        assertContains(profiles.open().claimed, claim)
        broken = false
        assertTrue(profiles.pays(claim), "The game may have been started again in between")
        assertFalse(profiles.pays(claim))
    }

    @Test
    fun `Profile · choosing a language does not wipe out what was paid`() {
        begun()
        assertTrue(profiles.pays(claim))
        profiles.chooseLanguage(Language.ENGLISH)
        assertFalse(profiles.pays(claim))
        assertEquals(Language.ENGLISH, profiles.open().language)
    }

    @Test
    fun `Profile · a file that did not keep what was written is noticed before anything is paid`() {
        begun()
        val files = object : Files by disk(folder) {
            override fun rename(from: String, to: String) = disk(folder).rename(from, to).also { spoil(to) }
        }
        assertFailsWith<IOException> { ProfileStore(files).claim(claim) }
        assertEquals("spoilt", File(folder, "profile.save").readText())
        assertEquals(setOf(5L), profiles.open().attempts)
    }

    @Test
    fun `Profile · a file far too large to be ours is not even read`() {
        begun()
        val files = object : Files by disk(folder) {
            override fun size(name: String) = if (name == "profile.save") 1L shl 40 else disk(folder).size(name)
            override fun read(name: String) = if (name == "profile.save") error("There is no memory for this") else disk(folder).read(name)
        }
        assertEquals(Language.HINDI, ProfileStore(files).open().language)
    }

    @Test
    fun `Profile · a result that waited for the second file is paid by whatever save completes it`() {
        begun()
        val files = object : Files by disk(folder) {
            override fun create(name: String) = if (name.startsWith("profile.copy")) throw IOException("The disk is full") else disk(folder).create(name)
        }
        assertFailsWith<IOException> { ProfileStore(files).claim(claim) }
        assertEquals(setOf(claim), profiles.chooseLanguage(Language.ENGLISH))
        assertEquals(emptySet(), profiles.claim(claim))
    }

    @Test
    fun `Profile · a result is not lost when the second file was missing before the disk failed`() {
        begun()
        File(folder, "profile.copy").delete()
        val files = object : Files by disk(folder) {
            override fun create(name: String) = if (name.startsWith("profile.copy")) throw IOException("The disk is full") else disk(folder).create(name)
        }
        assertFailsWith<IOException> { ProfileStore(files).claim(claim) }
        assertTrue(profiles.pays(claim))
    }

    /** A disk on which the second file can no longer be written. */
    private fun half() = ProfileStore(object : Files by disk(folder) {
        override fun create(name: String) = if (name.startsWith("profile.copy")) throw IOException("The disk is full") else disk(folder).create(name)
    })

    @Test
    fun `Attempts · after a resume that reached only one file, the run he went on with is still the last`() {
        for (attempt in 1L..2L) profiles.begin(attempt)
        assertFailsWith<IOException> { half().resume(1) }
        assertEquals(1, profiles.open().attempts.last())
        profiles.chooseLanguage(Language.HINDI)
        assertEquals(1, profiles.open().attempts.last())
    }

    @Test
    fun `Izzat · a mission counts once, and the value stays between 0 and 100`() {
        assertEquals(100, profiles.open().izzat)
        for (attempt in 5L..8L) profiles.begin(attempt)
        assertEquals(80, profiles.countIzzat(5) { it - 20 }.izzat)
        assertEquals(80, profiles.countIzzat(5) { error("This mission was counted already") }.izzat)
        assertEquals(0, profiles.countIzzat(6) { it - 500 }.izzat)
        assertEquals(100, profiles.countIzzat(7) { it + 500 }.izzat)
        profiles.countIzzat(8) { it - 1 }

        profiles.chooseLanguage(Language.HINDI)
        assertEquals(99 to setOf<Long>(5, 6, 7, 8), profiles.open().run { izzat to counted })
        File(folder, "profile.save").delete()
        assertEquals(99, profiles.open().izzat)
        File(folder, "profile.copy").delete()
        assertEquals(100, profiles.open().izzat)
    }

    @Test
    fun `Izzat · after a write that failed half way the value and the count still fit each other, and asking again finishes it`() {
        for (lost in listOf(null, "profile.save", "profile.copy")) {
            folder.listFiles()!!.forEach { it.delete() }
            for (attempt in 5L..6L) profiles.begin(attempt)
            profiles.countIzzat(5) { it - 20 }
            assertFailsWith<IOException> { half().countIzzat(6) { it - 30 } }
            if (lost != null) File(folder, lost).delete()
            val (izzat, counted) = profiles.open().run { izzat to counted }
            assertEquals(if (6L in counted) 50 else 80, izzat, "Lost: $lost")
            assertEquals(50, profiles.countIzzat(6) { it - 30 }.izzat, "Lost: $lost")
        }
    }

    @Test
    fun `Izzat · a result that a broken save left in one file is paid here too`() {
        begun()
        assertFailsWith<IOException> { half().claim(claim) }
        assertEquals(setOf(claim, Claim(5, "mission 5_won")), profiles.countIzzat(5) { it - 10 }.pay)
        assertEquals(emptySet(), profiles.claim(claim))
    }

    @Test
    fun `Izzat · a mission that is counted while the language is being saved is not lost`() {
        profiles.begin(5)
        whileSavingTheLanguage { it.countIzzat(5) { izzat -> izzat - 20 }.pay }
        assertEquals(Triple(80, setOf(5L), Language.ENGLISH), profiles.open().run { Triple(izzat, counted, language) })
    }

    /** Something else reaches the store while the language is being saved. Answers with what both have paid. */
    private fun whileSavingTheLanguage(other: (ProfileStore) -> Set<Claim>): List<Claim> {
        val reached = CountDownLatch(1)
        val gate = CountDownLatch(1)
        val files = object : Files by disk(folder) {
            override fun create(name: String): Output {
                // The save has read the profile already and has written nothing yet.
                if (Thread.currentThread().name == "language") {
                    reached.countDown()
                    gate.await()
                }
                return disk(folder).create(name)
            }
        }
        val store = ProfileStore(files)
        val paid = LinkedBlockingQueue<Claim>()
        val language = thread(name = "language") { paid += store.chooseLanguage(Language.ENGLISH) }
        reached.await()
        val second = thread { paid += other(store) }
        // The other one either waits for the save or, when nothing holds it back, is through.
        while (second.state != Thread.State.BLOCKED && second.isAlive) Thread.onSpinWait()
        gate.countDown()
        for (each in listOf(language, second)) each.join()
        return paid.toList()
    }

    @Test
    fun `Profile · a result won while the language is being saved is paid once, and both are kept`() {
        begun()
        val paid = whileSavingTheLanguage { it.claim(claim) } + profiles.claim(claim)
        assertEquals(listOf(claim), paid)
        assertEquals(Profile(Language.ENGLISH, setOf(claim), setOf(5L)), profiles.open())
    }

    @Test
    fun `Profile · an attempt that begins while the language is being saved is known afterwards`() {
        begun()
        whileSavingTheLanguage { it.begin(attempt = 6) }
        assertEquals(Profile(Language.ENGLISH, attempts = setOf(5, 6)), profiles.open())
        assertTrue(profiles.pays(Claim(attempt = 6, "plant")))
    }

    @Test
    fun `Profile · a result that reached neither file is paid only when it is claimed again`() {
        begun()
        val files = object : Files by disk(folder) {
            override fun create(name: String) = throw IOException("The disk is full")
        }
        assertFailsWith<IOException> { ProfileStore(files).claim(claim) }
        assertEquals(emptySet(), profiles.chooseLanguage(Language.ENGLISH))
        assertEquals(setOf(claim), profiles.claim(claim))
    }

    @Test
    fun `Profile · when one file gives a read error, the other one opens, but nothing is saved or paid`() {
        begun()
        for (broken in listOf(setOf("profile.save"), setOf("profile.copy"), setOf("profile.save", "profile.copy"))) {
            val files = object : Files by disk(folder) {
                override fun read(name: String) = if (name in broken) throw IOException("A bad block") else disk(folder).read(name)
            }
            val store = ProfileStore(files)
            if (broken.size == 1) assertEquals(Language.HINDI, store.open().language) else assertFailsWith<IOException> { store.open() }
            assertFailsWith<IOException> { store.claim(claim) }
        }
        // Without a sound file nobody can say that there is no profile.
        File(folder, "profile.copy").delete()
        val alone = object : Files by disk(folder) {
            override fun read(name: String) = throw IOException("A bad block")
        }
        assertFailsWith<IOException> { ProfileStore(alone).open() }
        assertEquals(setOf(5L), profiles.open().attempts)
        assertEquals(emptySet(), profiles.open().claimed)
    }
}

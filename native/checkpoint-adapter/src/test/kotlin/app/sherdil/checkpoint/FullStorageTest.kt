package app.sherdil.checkpoint

import app.sherdil.save.Claim
import app.sherdil.save.Language
import app.sherdil.save.Profile
import org.junit.jupiter.api.Assumptions.assumeTrue
import java.io.File
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class FullStorageTest {
    private enum class Full { CREATE, WRITE, SYNC }

    /** So many bytes are free. What does not fit fails as Android says it, and only at the sync when the system finds out late. */
    private class SmallDisk(val real: MemoryFiles, var free: Int, private val full: Full) : Files by real {
        private fun fail(what: String): Nothing = throw IOException("$what failed: ENOSPC (No space left on device)")

        override fun create(name: String): Output {
            if (full == Full.CREATE && free == 0) fail("open")
            free += real.content[name]?.size ?: 0
            val out = real.create(name)
            return object : Output by out {
                var missing = false
                override fun write(bytes: ByteArray) {
                    val fits = minOf(free, bytes.size)
                    out.write(bytes.copyOf(fits))
                    free -= fits
                    missing = fits < bytes.size
                    if (missing && full != Full.SYNC) fail("write")
                }

                override fun sync() = if (missing) fail("fsync") else out.sync()
            }
        }
    }

    private val old = RECORDS.write(capture(rounds = 12))
    private val next = capture(rounds = 13)

    @Test
    fun `Full · with too little room for the new save, the old one still opens and he is told why`() {
        val size = RECORDS.write(next).size
        for (full in Full.entries) for (left in listOf(null, 0, 700)) for (free in 0 until size - (left ?: 0)) {
            if (full == Full.CREATE && free > 0) break
            val real = MemoryFiles(sortedMapOf("checkpoint.save" to old))
            left?.let { real.content["checkpoint.save.tmp"] = ByteArray(it) }
            val case = "$full, $free bytes free, $left in an old file"
            val saved = assertIs<Saved.Failed>(CheckpointStore(SmallDisk(real, free, full), RECORDS).save(next), case)
            assertEquals(Notice.STORAGE_FULL, saved.notice, case)
            assertEquals(12, CheckpointStore(real, RECORDS).open().rounds, case)
            assertEquals(Saved.Done, CheckpointStore(real, RECORDS).save(next), "$case, then he made room")
        }
    }

    @Test
    fun `Full · a profile that does not fit pays nothing, keeps the old one, and pays once there is room`() {
        val claim = Claim(attempt = 5, "plant")
        val start = MemoryFiles().also {
            ProfileStore(it).chooseLanguage(Language.HINDI)
            ProfileStore(it).begin(attempt = 5)
        }.content
        for (full in listOf(Full.WRITE, Full.SYNC)) for (left in listOf(0, 30)) for (free in 0..60) {
            val disk = SmallDisk(MemoryFiles(start.toSortedMap()).also { it.content["profile.save.tmp"] = ByteArray(left) }, free, full)
            val store = ProfileStore(disk)
            val problem = try {
                store.claim(claim)
                continue
            } catch (problem: IOException) {
                problem
            }
            assertEquals(Notice.STORAGE_FULL, noticeOf(problem))
            assertEquals(Language.HINDI to setOf(5L), store.open().let { it.language to it.attempts })
            disk.free = 10_000
            assertEquals(setOf(claim), store.claim(claim), "$full, $free bytes free")
            assertEquals(emptySet(), store.claim(claim))
        }
        assertFailsWith<IOException> { ProfileStore(SmallDisk(MemoryFiles(start.toSortedMap()), free = 0, Full.WRITE)).claim(claim) }
    }

    @Test
    fun `Full · the real words of the system are understood, and other faults are not called a full storage`() {
        assertEquals(Notice.STORAGE_FULL, noticeOf(IOException("open failed: ENOSPC")))
        assertEquals(Notice.STORAGE_FULL, noticeOf(IOException("write failed", Exception("EDQUOT (Quota exceeded)"))))
        assertEquals(Notice.SAVE_FAILED, noticeOf(IOException("read failed: EIO (I/O error)")))
        assumeTrue(File("/dev/full").exists())
        val problem = assertFailsWith<IOException> { DiskFiles(File("/dev")) {}.create("full").write(ByteArray(10)) }
        assertEquals(Notice.STORAGE_FULL, noticeOf(problem))
    }

    @Test
    fun `Notice · every message is there in three languages, short, and never blames him`() {
        for (notice in Notice.entries) {
            val texts = Language.entries.map { notice.text(it) }
            assertEquals(3, texts.toSet().size, "$notice")
            for (text in texts) assertTrue(text.length in 20..110, "$notice: $text")
            assertTrue(texts[1].any { it in 'ऀ'..'ॿ' } && texts[1].none { it in 'a'..'z' }, "$notice in Hindi: ${texts[1]}")
            for (text in listOf(texts[0], texts[2])) assertTrue(text.all { it.code < 128 }, text)
        }
        assertContains(Notice.STORAGE_FULL.text(Language.ENGLISH), "storage is full")
    }
}

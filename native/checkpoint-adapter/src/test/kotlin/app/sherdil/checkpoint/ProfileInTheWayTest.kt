package app.sherdil.checkpoint

import app.sherdil.rules.Difficulty
import app.sherdil.save.Best
import app.sherdil.save.Claim
import app.sherdil.save.Language
import app.sherdil.save.Profile
import java.io.IOException
import java.nio.ByteBuffer
import java.util.zip.CRC32
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

private const val FIRST = "profile.save"
private const val SECOND = "profile.copy"

class ProfileInTheWayTest {
    private val paid = Claim(1, "camp")

    private fun disk() = MemoryFiles().also {
        with(ProfileStore(it)) {
            begin(1)
            claim(paid)
            chooseLanguage(Language.HINDI)
        }
    }

    /** These files do not answer as often as the number says. One that was moved aside is no longer in the way. */
    private class Silent(private val disk: MemoryFiles, private val times: MutableMap<String, Int>) : Files by disk {
        override fun read(name: String): ByteArray {
            val left = times[name] ?: 0
            if (left == 0) return disk.read(name)
            times[name] = left - 1
            throw IOException("$name does not answer")
        }

        override fun rename(from: String, to: String) {
            disk.rename(from, to)
            times.remove(from)
        }
    }

    @Test
    fun `Profile · when one file never answers, clearing the way keeps it aside, and he goes on with everything he had`() {
        for (name in listOf(FIRST, SECOND)) {
            val disk = disk()
            val old = disk.content.getValue(name)
            val files = Silent(disk, mutableMapOf(name to Int.MAX_VALUE))
            assertFailsWith<IOException> { ProfileStore(files).begin(2) }
            ProfileStore(files).clearTheWay()
            assertContentEquals(old, disk.content["$name.kept1"])
            assertEquals(emptySet(), ProfileStore(files).begin(2))
            val now = ProfileStore(files).open()
            assertEquals(Triple(Language.HINDI, setOf(paid), listOf(1L, 2L)), Triple(now.language, now.claimed, now.attempts.toList()))
            assertEquals(emptySet(), ProfileStore(files).claim(paid), "It was paid already")
            assertEquals(setOf(Claim(2, "camp")), ProfileStore(files).claim(Claim(2, "camp")))
        }
    }

    @Test
    fun `Profile · when neither file ever answers, he begins with a new profile, and nothing is deleted`() {
        val disk = disk()
        val files = Silent(disk, mutableMapOf(FIRST to Int.MAX_VALUE, SECOND to Int.MAX_VALUE))
        assertFailsWith<IOException> { ProfileStore(files).open() }
        ProfileStore(files).clearTheWay()
        assertEquals(Profile(), ProfileStore(files).open())
        assertEquals(setOf("$FIRST.kept1", "$SECOND.kept1"), disk.content.keys)
        assertEquals(emptySet(), ProfileStore(files).claim(paid), "Nobody knows any more what attempt 1 was paid")
    }

    @Test
    fun `Profile · a file that answers at the second look stays where it is, and so does one that is damaged`() {
        val disk = disk()
        disk.content[SECOND] = ByteArray(3)
        val before = disk.content.toMap()
        ProfileStore(Silent(disk, mutableMapOf(FIRST to 1))).clearTheWay()
        assertEquals(before, disk.content.toMap())
    }

    @Test
    fun `Profile · while a file does not answer, no call says that saving failed, because nothing was written`() {
        val calls = mapOf<String, (ProfileStore) -> Any?>(
            "open" to { it.open() }, "notice" to { it.notice() }, "language" to { it.chooseLanguage(Language.HINDI) }, "level" to { it.chooseLevel(Difficulty.JAWAN) },
            "begin" to { it.begin(2) }, "resume" to { it.resume(1) }, "claim" to { it.claim(Claim(1, "camp")) }, "win" to { it.win(1, "camp", Best(ticks = 9)) { izzat -> izzat } },
        )
        for ((name, call) in calls) {
            val disk = disk()
            val before = disk.content.toMap()
            val problem = assertFailsWith<IOException>(name) { call(ProfileStore(Silent(disk, mutableMapOf(FIRST to Int.MAX_VALUE, SECOND to Int.MAX_VALUE)))) }
            assertEquals(Notice.COULD_NOT_READ, noticeOf(problem), name)
            assertEquals(before, disk.content.toMap(), name)
        }
        // The disk reads well and does not write.
        val stuck = disk().let { disk -> object : Files by disk { override fun create(name: String) = throw IOException("EIO") } }
        assertEquals(Notice.SAVE_FAILED, noticeOf(assertFailsWith<IOException> { ProfileStore(stuck).begin(2) }))
    }

    /** Whole, but of a format that this game does not know. */
    private val newer = Profile().write().let { bytes ->
        val body = ByteBuffer.wrap(bytes).putInt(4, 9)
        body.putInt(bytes.size - 4, CRC32().apply { update(bytes, 0, bytes.size - 4) }.value.toInt()).array()
    }

    @Test
    fun `Profile · he is told that only a newer game's profile is here before anything is written, and it is kept`() {
        for (names in listOf(listOf(FIRST), listOf(SECOND), listOf(FIRST, SECOND))) {
            val disk = MemoryFiles()
            for (name in names) disk.content[name] = newer
            val before = disk.content.toMap()
            assertEquals(Profile(), ProfileStore(disk).open())
            assertEquals(Notice.PROFILE_TOO_NEW, ProfileStore(disk).notice())
            assertEquals(before, disk.content.toMap())
            ProfileStore(disk).chooseLanguage(Language.HINDI)
            for (name in names) assertContentEquals(newer, disk.content["$name.kept1"])
            assertNull(ProfileStore(disk).notice(), "He has been told once")
        }
    }

    @Test
    fun `Profile · there is nothing to tell with no file, a damaged one, or a good one beside the newer one`() {
        assertNull(ProfileStore(MemoryFiles()).notice())
        assertNull(ProfileStore(MemoryFiles().also { it.content[FIRST] = newer.copyOf(30) }).notice())
        for (name in listOf(FIRST, SECOND)) assertNull(ProfileStore(disk().also { it.content[name] = newer }).notice())
    }
}

package app.sherdil.checkpoint

import app.sherdil.rules.scenarios.range
import app.sherdil.save.Capture
import app.sherdil.save.Language
import app.sherdil.save.Place
import app.sherdil.save.Profile
import app.sherdil.save.Records
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val LATEST = "checkpoint.save"
private const val PREVIOUS = "checkpoint.previous"
private const val EARLIER = "checkpoint.earlier"
private const val WAITING = "checkpoint.save.tmp"

/** The game or the disk stops at every step of a save, from every set of files that can be there. */
class InterruptedSaveTest {
    /** The rounds in his hand tell the saves apart. */
    private val previous = RECORDS.write(capture(rounds = 11))
    private val latest = RECORDS.write(capture(rounds = 12))
    private val earlier = RECORDS.write(capture(rounds = 10, attempt = 9))
    private val next = capture(rounds = 13)
    private val nextRun = capture(rounds = 13, attempt = 2)
    private val newer = Records(rules = 2, { Place(range()) }).let { it.write(assertIs<Capture>(it.capture(world(rounds = 9), attempt = 1, step = 1))) }

    private fun states(good: ByteArray) = listOf(good, "damaged ${good.size}".toByteArray() + good, newer, null)

    private fun starts(left: List<ByteArray?>, before: List<ByteArray?>) = states(latest).flatMap { a ->
        states(previous).flatMap { b ->
            left.flatMap { c -> before.map { d -> c to d } }.map { (c, d) ->
                listOf(LATEST to a, PREVIOUS to b, WAITING to c, EARLIER to d).mapNotNull { (name, bytes) -> bytes?.let { name to it } }.toMap()
            }
        }
    }

    /** What a new start of the game would find: the rounds of the save it opens, or why there is none. */
    private fun MemoryFiles.found(): Any = CheckpointStore(this, RECORDS).open().let { if (it is Found.Game) it.rounds else it }

    @Test
    fun `Interrupted · whenever it stops, the next start finds the old save or the whole new one, and no file is lost`() {
        val starts = starts(left = listOf(null, "half a sa".toByteArray(), RECORDS.write(capture(rounds = 5))), before = listOf(null))
        assertEquals(48, starts.size)
        interrupt(starts, next, everyByte = true)
    }

    @Test
    fun `Interrupted · the same with a save of an earlier attempt, and when a new attempt saves for the first time`() {
        val starts = starts(left = listOf(null), before = states(earlier))
        assertEquals(64, starts.size)
        for (capture in listOf(next, nextRun)) interrupt(starts, capture, everyByte = false)
    }

    private fun interrupt(starts: List<Map<String, ByteArray>>, next: Capture, everyByte: Boolean) {
        val size = RECORDS.write(next).size
        for ((index, start) in starts.withIndex()) {
            val before = MemoryFiles(start.toSortedMap()).found()
            val blocked = start.any { it.key != WAITING && it.value.contentEquals(newer) }
            val steps = FaultyFiles(MemoryFiles(start.toSortedMap()), at = Int.MAX_VALUE, Fault.DIES).also {
                assertEquals(if (blocked) Saved.BlockedByNewer else Saved.Done, CheckpointStore(it, RECORDS).save(next), "Start $index")
            }.steps
            // The bytes of the new file are all alike, so the longer list of starts skips most of them.
            val stops = (0 until steps).filter { everyByte || it < 20 || it > size - 20 || it % 97 == 0 }
            for (fault in Fault.entries) for (at in stops) {
                val disk = MemoryFiles(start.toSortedMap())
                val saved = CheckpointStore(FaultyFiles(disk, at, fault), RECORDS).save(next)
                val case = "Start $index, $fault at $at of $steps"
                assertIs<Saved.Failed>(saved, case)
                assertEquals(before, disk.found(), case)
                assertKept(start, disk, case)
                if (blocked) assertEquals(start.keys, disk.content.keys, case)
                // The next save works, whatever this one left behind.
                if (!blocked && (at < 20 || at > steps - 20)) {
                    assertEquals(Saved.Done, CheckpointStore(disk, RECORDS).save(next), case)
                    assertEquals(13, disk.found(), case)
                    assertKept(start, disk, case, twice = true)
                }
            }
        }
    }

    @Test
    fun `Interrupted · a new save that the disk spoiled is noticed, and the old one stays`() {
        val disk = MemoryFiles(mutableMapOf(LATEST to latest))
        val spoiling = object : Files by disk {
            override fun create(name: String): Output = disk.create(name).let { out ->
                object : Output by out {
                    override fun write(bytes: ByteArray) = out.write(bytes.copyOf(bytes.size - 1))
                }
            }
        }
        assertIs<Saved.Failed>(CheckpointStore(spoiling, RECORDS).save(next))
        assertEquals(12, disk.found())
        assertEquals(setOf(LATEST, WAITING), disk.content.keys)
    }

    @Test
    fun `Interrupted · a file far too large to be ours is not read, and it is kept`() {
        val disk = MemoryFiles(mutableMapOf(LATEST to latest))
        val huge = object : Files by disk {
            override fun size(name: String) = if (disk.content[name].contentEquals(latest)) 1L shl 40 else disk.size(name)
            override fun read(name: String) = if (disk.content[name].contentEquals(latest)) error("There is no memory for this") else disk.read(name)
        }
        assertEquals(Found.Unusable, CheckpointStore(huge, RECORDS).open())
        assertEquals(Saved.Done, CheckpointStore(huge, RECORDS).save(next))
        assertEquals(13, disk.found())
        assertTrue(disk.content.values.any { it.contentEquals(latest) })
    }

    @Test
    fun `Interrupted · whenever a profile stops being saved, the next start finds the old one or the new one`() {
        val start = MemoryFiles().also { ProfileStore(it).save(Profile(Language.HINDI)) }.content
        val steps = FaultyFiles(MemoryFiles(start.toSortedMap()), at = Int.MAX_VALUE, Fault.DIES).also { ProfileStore(it).save(Profile(Language.ENGLISH)) }.steps
        for (fault in Fault.entries) for (at in 0 until steps) {
            val disk = MemoryFiles(start.toSortedMap())
            assertFailsWith<IOException> { ProfileStore(FaultyFiles(disk, at, fault)).save(Profile(Language.ENGLISH)) }
            assertContains(listOf(Language.HINDI, Language.ENGLISH), ProfileStore(disk).open().language, "$fault at $at of $steps")
            assertEquals(start.keys, disk.content.keys - setOf("profile.save.tmp", "profile.copy.tmp"))
        }
    }

    /** A whole save may go once a newer one is there. Everything else is still there, perhaps under another name. */
    private fun assertKept(start: Map<String, ByteArray>, disk: MemoryFiles, case: String, twice: Boolean = false) {
        val whole = listOf(latest, previous, earlier).filter { good -> start.values.any { it.contentEquals(good) } }
        for ((name, bytes) in start) {
            val good = whole.any { it.contentEquals(bytes) }
            val mayGo = name == WAITING || good && (twice || !bytes.contentEquals(whole.first()))
            assertTrue(mayGo || disk.content.values.any { it.contentEquals(bytes) }, "$case: $name is lost")
        }
    }
}

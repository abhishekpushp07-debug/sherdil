package app.sherdil.checkpoint

import app.sherdil.rules.Input
import app.sherdil.rules.Rules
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
import kotlin.test.assertNotEquals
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

    /** Whole, but this game has no such map any more. */
    private val closed = range().copy(id = "gone").let { map ->
        val records = Records(rules = 1, { Place(map) })
        records.write(assertIs<Capture>(records.capture(map.world(seed = 7).also { Rules.BASE.step(it, Input()) }, attempt = 1, step = 1)))
    }

    private fun states(good: ByteArray) = listOf(good, "damaged ${good.size}".toByteArray() + good, closed, newer, null)

    /** Files that were kept aside before. Nothing may ever be written over them. */
    private val kept = listOf(LATEST, PREVIOUS, EARLIER).associate { "$it.kept1" to "kept $it".toByteArray() }

    private fun starts(left: List<ByteArray?>, before: List<ByteArray?>) = states(latest).flatMap { a ->
        states(previous).flatMap { b ->
            left.flatMap { c -> before.map { d -> c to d } }.map { (c, d) ->
                listOf(LATEST to a, PREVIOUS to b, WAITING to c, EARLIER to d).mapNotNull { (name, bytes) -> bytes?.let { name to it } }.toMap() + kept
            }
        }
    }

    /** What a new start of the game would find: the rounds of the save it opens, or why there is none. */
    private fun MemoryFiles.found(): Any = CheckpointStore(this, RECORDS).open().let { if (it is Found.Game) it.rounds else it }

    @Test
    fun `Interrupted · whenever it stops, the next start finds the old save or the whole new one, and no file is lost`() {
        val starts = starts(left = listOf(null, "half a sa".toByteArray(), RECORDS.write(capture(rounds = 5))), before = listOf(null))
        assertEquals(75, starts.size)
        interrupt(starts, next, everyByte = true)
    }

    @Test
    fun `Interrupted · the same with a save of an earlier attempt, and when a new attempt saves for the first time`() {
        val starts = starts(left = listOf(null), before = states(earlier))
        assertEquals(125, starts.size)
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
                if (blocked) assertNotEquals(Saved.Done, saved, case) else assertIs<Saved.Failed>(saved, case)
                // Only the very last step comes after the new save has its name.
                assertEquals(if (at == steps - 1 && !blocked) 13 else before, disk.found(), case)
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
        assertEquals(Found.Unusable(), CheckpointStore(huge, RECORDS).open())
        assertEquals(Saved.Done, CheckpointStore(huge, RECORDS).save(next))
        assertEquals(13, disk.found())
        assertTrue(disk.content.values.any { it.contentEquals(latest) })
    }

    @Test
    fun `Interrupted · whenever a profile stops being saved, the next start finds the old one or the new one`() {
        val start = MemoryFiles().also { ProfileStore(it).chooseLanguage(Language.HINDI) }.content
        val steps = FaultyFiles(MemoryFiles(start.toSortedMap()), at = Int.MAX_VALUE, Fault.DIES).also { ProfileStore(it).chooseLanguage(Language.ENGLISH) }.steps
        for (fault in Fault.entries) for (at in 0 until steps) {
            val disk = MemoryFiles(start.toSortedMap())
            assertFailsWith<IOException> { ProfileStore(FaultyFiles(disk, at, fault)).chooseLanguage(Language.ENGLISH) }
            assertContains(listOf(Language.HINDI, Language.ENGLISH), ProfileStore(disk).open().language, "$fault at $at of $steps")
            assertEquals(start.keys, disk.content.keys - setOf("profile.save.tmp", "profile.copy.tmp"))
        }
    }

    @Test
    fun `Interrupted · when the host cannot find a map just now, nothing is moved and nothing is called damaged`() {
        val disk = MemoryFiles(sortedMapOf(LATEST to latest, PREVIOUS to previous))
        var ready = false
        for (problem in listOf<Throwable>(IOException("The map pack is still loading"), IllegalStateException(), StackOverflowError())) {
            val records = Records(rules = 1, { if (ready) Place(range()) else throw problem })
            val store = CheckpointStore(disk, records)
            ready = false
            assertIs<Found.CouldNotRead>(store.open())
            assertIs<Saved.Failed>(store.save(next))
            assertIs<Saved.Failed>(store.clearTheWay())
            assertEquals(setOf(LATEST, PREVIOUS), disk.content.keys)
            ready = true
            assertEquals(12, store.open().rounds)
        }
    }

    @Test
    fun `Interrupted · the latest save opens although the map of an older one cannot be found just now`() {
        val records = Records(rules = 1, { id -> if (id == "range") Place(range()) else error("The map pack is still loading") })
        assertEquals(12, CheckpointStore(MemoryFiles(sortedMapOf(LATEST to latest, EARLIER to closed)), records).open().rounds)
    }

    @Test
    fun `Interrupted · whatever is thrown while saving, the game goes on and the old save stays`() {
        for (problem in listOf(IllegalStateException(), SecurityException(), StackOverflowError(), OutOfMemoryError())) {
            val disk = MemoryFiles(sortedMapOf(LATEST to latest))
            val files = object : Files by disk {
                override fun create(name: String) = throw problem
            }
            assertIs<Saved.Failed>(CheckpointStore(files, RECORDS).save(next), "$problem")
            assertEquals(12, disk.found())
        }
    }

    @Test
    fun `Fresh · two damaged saves give the player a choice, and only his choice moves them`() {
        val spoilt = listOf(LATEST, PREVIOUS).associateWith { "spoilt $it".toByteArray() }
        val disk = MemoryFiles(spoilt.toSortedMap())
        val store = CheckpointStore(disk, RECORDS)
        repeat(2) { assertEquals(Found.Unusable(), store.open()) }
        assertEquals(spoilt.keys, disk.content.keys)

        assertEquals(Saved.Done, store.clearTheWay())
        assertEquals(Found.Nothing, store.open())
        assertEquals(setOf("$LATEST.kept1", "$PREVIOUS.kept1"), disk.content.keys)
        assertKept(spoilt, disk, "Fresh")
        assertEquals(Saved.Done, store.save(next))
        assertEquals(13, disk.found())
        assertKept(spoilt, disk, "Fresh and saved")
    }

    @Test
    fun `Fresh · beside two damaged saves, one of an earlier run is still offered, also after starting fresh`() {
        val disk = MemoryFiles(sortedMapOf(LATEST to "spoilt".toByteArray(), PREVIOUS to "spoilt too".toByteArray(), EARLIER to earlier))
        val store = CheckpointStore(disk, RECORDS)
        assertEquals(10 to Generation.ANOTHER_RUN, store.open().run { rounds to assertIs<Found.Game>(this).from })
        assertEquals(Saved.Done, store.clearTheWay())
        assertEquals(10 to Generation.ANOTHER_RUN, store.open().run { rounds to assertIs<Found.Game>(this).from })
        assertEquals(setOf("$LATEST.kept1", "$PREVIOUS.kept1", EARLIER), disk.content.keys)
    }

    @Test
    fun `Fresh · wherever starting fresh stops, no file is lost, and trying again finishes it`() {
        for ((index, start) in starts(left = listOf(null), before = states(earlier)).withIndex()) {
            val whole = start.filterValues { bytes -> listOf(latest, previous, earlier).any { it.contentEquals(bytes) } }
            val steps = FaultyFiles(MemoryFiles(start.toSortedMap()), at = Int.MAX_VALUE, Fault.DIES).also { CheckpointStore(it, RECORDS).clearTheWay() }.steps
            for (fault in Fault.entries) for (at in 0 until steps) {
                val disk = MemoryFiles(start.toSortedMap())
                val case = "Start $index, $fault at $at of $steps"
                val first = CheckpointStore(FaultyFiles(disk, at, fault), RECORDS).clearTheWay()
                // A single failed look is no reason to move a whole save.
                if (fault == Fault.DIES) assertIs<Saved.Failed>(first, case)
                assertEquals(Saved.Done, CheckpointStore(disk, RECORDS).clearTheWay(), case)
                for ((name, bytes) in start) assertTrue(disk.content.values.any { it.contentEquals(bytes) }, "$case: $name is lost")
                assertEquals(whole.keys, disk.content.keys.filter { ".kept" !in it }.toSet(), case)
                assertEquals(Saved.Done, CheckpointStore(disk, RECORDS).save(next), case)
            }
        }
    }

    /** The disk never gives these files again, although the names are there. */
    private class Stuck(private val real: MemoryFiles, private vararg val names: String) : Files by real {
        override fun read(name: String) = if (name in names) throw IOException("$name gives a read error") else real.read(name)
    }

    @Test
    fun `Fresh · a save that never answers holds nobody up, and the one before it is offered once the player has chosen`() {
        for ((stuck, rounds) in listOf(LATEST to 11, PREVIOUS to 12, EARLIER to 12)) {
            val start = mapOf(LATEST to latest, PREVIOUS to previous, EARLIER to earlier)
            val disk = MemoryFiles(start.toSortedMap())
            val store = CheckpointStore(Stuck(disk, stuck), RECORDS)
            repeat(2) { assertEquals(Notice.COULD_NOT_READ, assertIs<Saved.Failed>(store.save(next), stuck).notice) }
            if (stuck == LATEST) assertEquals(setOf(stuck) to Notice.COULD_NOT_READ, assertIs<Found.CouldNotRead>(store.open()).run { silent to notice })
            val asked = assertIs<Saved.Failed>(store.save(next)).silent
            assertEquals(setOf(stuck), asked)
            // He was asked about something else, or about nothing.
            for (other in listOf(emptySet(), start.keys - stuck)) assertEquals(asked to Notice.COULD_NOT_READ, assertIs<Saved.Failed>(store.clearTheWay(other)).run { silent to notice })
            assertEquals(start.keys, disk.content.keys)

            assertEquals(Saved.Done, store.clearTheWay(asked), stuck)
            assertEquals(start.keys - stuck + "$stuck.kept1", disk.content.keys)
            assertTrue(start.getValue(stuck).contentEquals(disk.content["$stuck.kept1"]), "$stuck changed")
            assertEquals(rounds, store.open().rounds)
            assertEquals(Saved.Done, store.save(next), stuck)
            assertEquals(13, disk.found())
        }
    }

    @Test
    fun `Fresh · a save of a newer game blocks saving in each of the three places until the player has chosen`() {
        for (place in listOf(LATEST, PREVIOUS, EARLIER)) {
            val disk = MemoryFiles((mapOf(LATEST to latest, PREVIOUS to previous) + (place to newer)).toSortedMap())
            val store = CheckpointStore(disk, RECORDS)
            assertEquals(Saved.BlockedByNewer, store.save(next), place)
            assertEquals(Saved.Done, store.clearTheWay(), place)
            assertEquals(if (place == LATEST) 11 else 12, store.open().rounds, "The save he plays from stays")
            assertEquals(Saved.Done, store.save(next), place)
            assertEquals(13, disk.found())
            assertTrue(newer.contentEquals(disk.content["$place.kept1"]), "The save of the newer game is lost from $place")
        }
    }

    @Test
    fun `Fresh · a good save that does not answer is not moved when the player was asked about another one`() {
        val start = mapOf(LATEST to newer, PREVIOUS to previous)
        val disk = MemoryFiles(start.toSortedMap())
        val silent = CheckpointStore(Stuck(disk, PREVIOUS), RECORDS)
        assertEquals(Found.TooNew, silent.open())
        assertEquals(setOf(PREVIOUS), assertIs<Saved.Failed>(silent.clearTheWay()).silent)
        assertEquals(start.keys, disk.content.keys)

        assertEquals(Saved.Done, CheckpointStore(disk, RECORDS).clearTheWay())
        assertEquals(11, disk.found())
    }

    @Test
    fun `Fresh · a save that answers again on the second look stays where it is`() {
        val disk = MemoryFiles(sortedMapOf(LATEST to latest, PREVIOUS to previous))
        var looks = 0
        val files = object : Files by disk {
            override fun read(name: String) = if (name == LATEST && looks++ == 0) throw IOException("Not now") else disk.read(name)
        }
        assertEquals(Saved.Done, CheckpointStore(files, RECORDS).clearTheWay(setOf(LATEST)))
        assertEquals(12, disk.found())
    }

    /** The other file makes the second look necessary, and only then the good save fails for a moment. */
    @Test
    fun `Fresh · a save that answered the first look and not the second stays where it is, although he was asked about it`() {
        val disk = MemoryFiles(sortedMapOf(LATEST to latest, PREVIOUS to previous))
        var looks = 0
        val files = object : Files by disk {
            override fun read(name: String) = if (name == PREVIOUS || looks++ == 1) throw IOException("Not now") else disk.read(name)
        }
        assertEquals(setOf(LATEST, PREVIOUS), assertIs<Saved.Failed>(CheckpointStore(files, RECORDS).clearTheWay(setOf(LATEST, PREVIOUS))).silent)
        assertEquals(setOf(LATEST, PREVIOUS), disk.content.keys)
    }

    @Test
    fun `Fresh · when the host cannot find a map just now, the player's choice moves nothing`() {
        val disk = MemoryFiles(sortedMapOf(LATEST to latest))
        assertIs<Saved.Failed>(CheckpointStore(disk, Records(rules = 1, { error("The maps are not loaded yet") })).clearTheWay())
        assertEquals(setOf(LATEST), disk.content.keys)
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

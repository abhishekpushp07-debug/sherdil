package app.sherdil.checkpoint

import app.sherdil.rules.Difficulty
import app.sherdil.rules.scenarios.range
import app.sherdil.save.Capture
import app.sherdil.save.Place
import app.sherdil.save.Profile
import app.sherdil.save.Reading
import app.sherdil.save.Records
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val LATEST = "checkpoint.save"
private const val PREVIOUS = "checkpoint.previous"
private const val EARLIER = "checkpoint.earlier"

/** Run 1 is unfinished. Run 2 came after it and was won. The rounds in his hand tell the saves apart. */
class FinishedRunTest {
    private val old = capture(rounds = 10, attempt = 1, step = 4)
    private val won = listOf(capture(rounds = 11, attempt = 2, step = 5), capture(rounds = 12, attempt = 2, step = 6))
    private val next = capture(rounds = 13, attempt = 3)
    private val wonIt = Profile(attempts = setOf(1, 2, 3), counted = setOf(2))

    private fun disk(vararg files: Pair<String, Capture?>) =
        MemoryFiles(files.mapNotNull { (name, capture) -> capture?.let { name to RECORDS.write(it) } }.toMap().toSortedMap())

    private fun afterTheWin() = MemoryFiles().also { disk -> for (capture in listOf(old) + won) assertEquals(Saved.Done, store(disk).save(capture)) }
    private fun store(disk: Files, profile: () -> Profile = { wonIt }) = CheckpointStore(disk, RECORDS, profile)
    private fun Found.what() = if (this is Found.Game) rounds to from else this

    @Test
    fun `Finished · after a won run he is offered the older one that he did not finish`() {
        val disk = afterTheWin()
        assertEquals<Any>(10 to Generation.ANOTHER_RUN, store(disk).open().what())
        assertEquals<Any>(10 to Generation.ANOTHER_RUN, store(disk).offer(Difficulty.JAWAN).what())
        assertEquals(Found.Nothing, store(disk(LATEST to won[1], PREVIOUS to won[0])).open())
        assertEquals<Any>(12 to Generation.LATEST, CheckpointStore(disk, RECORDS).open().what(), "A host that does not say what is finished gets what it always got")
    }

    @Test
    fun `Finished · once he goes on with the older run it is his latest, also when he quits before its next step`() {
        val disk = afterTheWin()
        val before = disk.content.toMap()
        assertEquals<Any>(10 to Generation.LATEST, store(disk) { wonIt.copy(attempts = setOf(2, 3, 1)) }.offer(Difficulty.JAWAN).what())
        assertEquals(before, disk.content.toMap(), "Nothing has moved")
    }

    @Test
    fun `Finished · a won run gives up its place, and the unfinished one keeps its own`() {
        val disk = afterTheWin()
        assertEquals(Saved.Done, store(disk).save(next))
        assertEquals<Any>(13 to Generation.LATEST, store(disk).open().what())
        disk.content.remove(LATEST)
        assertEquals<Any>(10 to Generation.ANOTHER_RUN, store(disk).open().what())
    }

    @Test
    fun `Finished · in whichever place the won run lies, the next save lands and pushes no unfinished run out`() {
        val win = won[1]
        for (places in listOf(
            listOf(LATEST to win, PREVIOUS to null, EARLIER to old), listOf(LATEST to old, PREVIOUS to win, EARLIER to null),
            listOf(LATEST to old, PREVIOUS to null, EARLIER to win), listOf(LATEST to null, PREVIOUS to win, EARLIER to old),
            listOf(LATEST to win, PREVIOUS to old, EARLIER to null), listOf(LATEST to null, PREVIOUS to old, EARLIER to win),
        )) {
            val disk = disk(*places.toTypedArray())
            val name = places.joinToString { (place, capture) -> "$place ${capture?.attempt}" }
            assertEquals(10, store(disk).open().rounds, name)
            assertEquals(Saved.Done, store(disk).save(next), name)
            assertEquals<Any>(13 to Generation.LATEST, store(disk).open().what(), name)
            disk.content.remove(LATEST)
            assertEquals<Any>(10 to Generation.ANOTHER_RUN, store(disk).open().what(), name)
            assertTrue(disk.content.keys.none { "kept" in it }, "A finished save is no puzzle for anybody: ${disk.content.keys}")
        }
    }

    @Test
    fun `Finished · he goes on with the older run, and its saves stand behind each other as always`() {
        val disk = afterTheWin()
        val resumed = { wonIt.copy(attempts = setOf(2, 3, 1)) }
        for (step in 5..6) assertEquals(Saved.Done, store(disk, resumed).save(capture(rounds = 10 + step, attempt = 1, step)))
        assertEquals<Any>(16 to Generation.LATEST, store(disk, resumed).open().what())
        disk.content.remove(LATEST)
        assertEquals<Any>(15 to Generation.PREVIOUS, store(disk, resumed).open().what())
    }

    @Test
    fun `Finished · without an answer from the profile nothing counts as finished, and saving works`() {
        for (problem in listOf(IOException("The disk does not answer"), IllegalStateException("A fault in the host"))) {
            val disk = afterTheWin()
            assertEquals<Any>(12 to Generation.ANOTHER_RUN, store(disk) { throw problem }.open().what(), "Nobody can tell which run is his latest, so he is asked")
            assertEquals(Saved.Done, store(disk) { throw problem }.save(next))
            assertEquals(13, store(disk) { throw problem }.open().rounds)
            // As today, the run played last is the one that is kept, although it was won.
            disk.content.remove(LATEST)
            assertEquals(12, store(disk) { throw problem }.open().rounds)
        }
    }

    @Test
    fun `Finished · wherever a save over a won run stops, the next start finds the unfinished run or the new save`() {
        for (fault in Fault.entries) for ((name, start) in listOf("after the win" to afterTheWin(), "in the earlier place" to disk(LATEST to old, EARLIER to won[1]))) {
            fun again() = MemoryFiles(start.content.toSortedMap())
            val steps = FaultyFiles(again(), at = Int.MAX_VALUE, fault).also { assertEquals(Saved.Done, store(it).save(next)) }.steps
            for (stop in 0 until steps) {
                val disk = again()
                val saved = store(FaultyFiles(disk, stop, fault)).save(next)
                val rounds = assertIs<Found.Game>(store(disk).open(), "$name, $fault at $stop: $saved").rounds
                if (saved == Saved.Done) assertEquals(13, rounds, "$name, $fault at $stop") else assertTrue(rounds == 10 || rounds == 13, "$name, $fault at $stop: $rounds")
                // The unfinished run is still somewhere, whatever else happened.
                disk.content.values.map { RECORDS.read(it) }.let { all -> assertTrue(all.any { it is Reading.Opened && it.header.attempt == 1L }, "$name, $fault at $stop") }
                assertEquals(Saved.Done, store(disk).save(next), "$name, $fault at $stop: the next save")
                assertEquals(13, store(disk).open().rounds)
            }
        }
    }

    @Test
    fun `Finished · the power fails anywhere in a save over a won run, and the unfinished run is still on the disk`() {
        val start = afterTheWin().content
        val steps = FaultyFiles(ForgetfulFiles(start), at = Int.MAX_VALUE, Fault.DIES).also { store(it).save(next) }.steps
        for (stop in 0..steps) {
            val disk = ForgetfulFiles(start)
            val saved = store(FaultyFiles(disk, stop, Fault.DIES)).save(next)
            for (left in disk.leftovers()) {
                assertTrue(store(left).open().rounds in if (saved == Saved.Done) listOf(13) else listOf(10, 13), "Stopped at $stop")
                assertTrue(left.content.values.map(RECORDS::read).any { it is Reading.Opened && it.header.attempt == 1L }, "Stopped at $stop")
            }
        }
    }

    @Test
    fun `Finished · the profile says what is won, and when it is gone or silent he gets what he always got`() {
        val disk = afterTheWin()
        val profiles = ProfileStore(disk)
        fun offered(files: Files = disk) = store(disk) { ProfileStore(files).open() }.open().rounds
        assertEquals(12, offered())
        profiles.begin(attempt = 2)
        assertEquals(12, offered(), "He has not won yet")
        profiles.countIzzat(attempt = 2) { it }
        assertEquals(10, offered())
        assertEquals(12, offered(object : Files by disk { override fun read(name: String) = throw IOException("$name gives a read error") }))
        for (name in listOf("profile.save", "profile.copy")) disk.content[name] = "damaged".toByteArray()
        assertEquals(12, offered())
    }

    /** Every call is a new start of the game. */
    @Test
    fun `Offer · he starts over and quits at once, and the run before it is offered as an older one until he goes on with it`() {
        val disk = MemoryFiles()
        fun profiles() = ProfileStore(disk)
        fun store() = CheckpointStore(disk, RECORDS, profiles()::open)
        fun offered() = store().offer(Difficulty.JAWAN).what()
        profiles().begin(1)
        assertEquals(Saved.Done, store().save(capture(rounds = 4, attempt = 1, step = 2)))
        assertEquals<Any>(4 to Generation.LATEST, offered())
        val before = disk.content.filterKeys { "checkpoint" in it }

        profiles().begin(2)
        assertEquals<Any>(4 to Generation.ANOTHER_RUN, offered())
        assertEquals(before, disk.content.filterKeys { "checkpoint" in it }, "Nothing has moved")
        assertEquals<Any>(4 to Generation.LATEST, CheckpointStore(disk, RECORDS).open().what(), "A host that gives no profile gets what it always got")

        // He goes on with the older one after all, and from then on it is his latest.
        profiles().resume(1)
        assertEquals<Any>(4 to Generation.LATEST, offered())
        assertEquals(Saved.Done, store().save(capture(rounds = 5, attempt = 1, step = 3)))
        assertEquals<Any>(5 to Generation.LATEST, offered())

        profiles().begin(3)
        assertEquals(Saved.Done, store().save(capture(rounds = 6, attempt = 3, step = 2)))
        assertEquals<Any>(6 to Generation.LATEST, offered())
        disk.content.remove(LATEST)
        assertEquals<Any>(5 to Generation.ANOTHER_RUN, offered())
        // A profile that is lost knows no attempt, and going on with one does not make it known.
        for (name in listOf("profile.save", "profile.copy")) disk.content.remove(name)
        profiles().resume(1)
        assertEquals<Any>(5 to Generation.ANOTHER_RUN, offered())
        assertEquals(emptySet(), profiles().open().attempts)
    }

    @Test
    fun `Finished · a won mission that an update has changed is not named as one to begin again`() {
        val changed = Records(rules = 1, { Place(range(), content = 6) })
        assertEquals(Found.Nothing, CheckpointStore(disk(LATEST to won[1]), changed) { wonIt }.open())
        val both = CheckpointStore(disk(LATEST to won[1], EARLIER to old), changed) { wonIt }.open()
        assertEquals(1L, assertIs<Found.Unusable>(both).changed?.attempt)
    }
}

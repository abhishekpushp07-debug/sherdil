package app.sherdil.checkpoint

import app.sherdil.rules.Difficulty
import app.sherdil.save.Best
import app.sherdil.save.Claim
import java.io.IOException
import java.util.concurrent.LinkedBlockingQueue
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The end of a won night, on a disk that fails. */
class WinTest {
    private val best = Best(ticks = 900, Difficulty.COMMANDO)
    private val reward = Claim(5, "camp_won")

    /** Run 5 has a checkpoint and has just been won. */
    private fun played(lost: String? = null, begun: Boolean = true) = MemoryFiles().also { disk ->
        if (begun) ProfileStore(disk).begin(5)
        lost?.let(disk.content::remove)
        assertEquals(Saved.Done, CheckpointStore(disk, RECORDS).save(capture(rounds = 5, attempt = 5)))
    }

    private fun ProfileStore.win() = win(5, "camp", best) { it - 10 }
    private fun offered(disk: Files) = CheckpointStore(disk, RECORDS, ProfileStore(disk)::open).offer(Difficulty.JAWAN) != Found.Nothing

    /** All that is there after a win that was asked for again until it answered. */
    private fun assertWon(disk: Files, paid: List<Claim>, case: String) {
        assertEquals(listOf(reward), paid, case)
        val profile = ProfileStore(disk).open()
        assertEquals(setOf(reward) to setOf(5L), profile.claimed to profile.counted, case)
        assertEquals(90 to best, profile.izzat to profile.levels.best["camp"], case)
        assertTrue(!offered(disk), case)
    }

    @Test
    fun `Win · wherever the disk stops, the night is still offered or all of it is there, and asking again pays it once`() {
        // One of the two files may have been lost before.
        for (lost in listOf(null, "profile.save", "profile.copy")) {
            val steps = FaultyFiles(played(lost), at = Int.MAX_VALUE, Fault.DIES).also { ProfileStore(it).win() }.steps
            for (fault in Fault.entries) for (at in 0 until steps) assertWonAfter(fault, at, lost)
        }
    }

    private fun assertWonAfter(fault: Fault, at: Int, lost: String?) {
        val disk = played(lost)
        val case = "$fault at $at without $lost"
        val said = try { ProfileStore(FaultyFiles(disk, at, fault)).win().pay } catch (_: IOException) { null }
        assertHonest(disk, case)
        // When the disk fails after both files have the reward, no call can tell the host. It is in claimed all the same.
        val untold = said == null && disk.content["profile.save"].contentEquals(disk.content["profile.copy"]) && reward in ProfileStore(disk).open().claimed
        val paid = said.orEmpty().toList() + ProfileStore(disk).win().pay + ProfileStore(disk).win().pay
        assertWon(disk, if (untold) paid + reward else paid, case)
    }

    private fun assertHonest(disk: Files, case: String) {
        val profile = ProfileStore(disk).open()
        assertTrue(offered(disk) || reward in profile.claimed && profile.izzat == 90 && profile.levels.best["camp"] == best, "$case: hidden and not paid: $profile")
    }

    @Test
    fun `Win · the same when the power fails`() {
        val start = played().content
        val steps = FaultyFiles(ForgetfulFiles(start), at = Int.MAX_VALUE, Fault.DIES).also { ProfileStore(it).win() }.steps
        for (at in 0..steps) {
            val disk = ForgetfulFiles(start)
            runCatching { ProfileStore(FaultyFiles(disk, at, Fault.DIES)).win() }
            for (left in disk.leftovers()) assertHonest(left, "Step $at")
        }
    }

    @Test
    fun `Win · two nights of one mission pay once, although the first could not be written before the second was`() {
        // Either nothing of night 3 was written, or it reached one of the two files.
        for (full in listOf("profile.save", "profile.copy")) {
            val disk = played()
            for (attempt in listOf(3L, 5L)) ProfileStore(disk).begin(attempt)
            assertEquals(Saved.Done, CheckpointStore(disk, RECORDS).save(capture(rounds = 3, attempt = 3)))
            fun win(attempt: Long, files: Files = disk) = ProfileStore(files).win(attempt, "camp", best) { it - 10 }
            val fullDisk = object : Files by disk {
                override fun create(name: String) = if (name.startsWith(full)) throw IOException("No space left on device") else disk.create(name)
            }
            assertFailsWith<IOException> { win(3, fullDisk) }
            val answers = listOf(win(5), win(3), win(5), win(3))
            val paid = answers.flatMap { it.pay }
            assertEquals(setOf(paid.single()), ProfileStore(disk).open().claimed, full)
            assertEquals(if (full == "profile.save") reward else Claim(3, "camp_won"), paid.single())
            assertEquals(listOf(5L, 3L, 5L, 3L).map { it == paid.single().attempt }, answers.map { it.counted }, full)
            assertEquals(List(4) { 90 }, answers.map { it.izzat })
            assertTrue(!offered(disk), "Both nights are over")
        }
    }

    @Test
    fun `Win · two nights reported at the same moment pay once`() {
        repeat(50) {
            val disk = MemoryFiles()
            val profiles = ProfileStore(disk)
            for (attempt in 1L..4L) profiles.begin(attempt)
            val answers = LinkedBlockingQueue<Won>()
            (1L..4L).map { thread { answers += profiles.win(it, "camp", best) { izzat -> izzat - 10 } } }.forEach { it.join() }
            assertEquals(1, answers.sumOf { it.pay.size })
            assertEquals(1, answers.count { it.counted })
            assertEquals(90 to setOf(1L, 2L, 3L, 4L), profiles.open().run { izzat to counted })
        }
    }

    @Test
    fun `Win · a night of an attempt that the profile does not know pays nothing, and it is over`() {
        val disk = played(begun = false)
        repeat(2) { assertEquals(Won(izzat = 100, counted = false, later = false, emptySet()), ProfileStore(disk).win()) }
        assertEquals(best, ProfileStore(disk).open().levels.best["camp"])
        assertTrue(!offered(disk))
    }

    @Test
    fun `Win · after a lost profile, a won night neither hides nor pushes out the run that he did not finish`() {
        val disk = MemoryFiles()
        val profiles = ProfileStore(disk)
        val store = CheckpointStore(disk, RECORDS, profiles::open)
        fun play(attempt: Long) {
            profiles.begin(attempt)
            assertEquals(Saved.Done, store.save(capture(rounds = attempt.toInt(), attempt = attempt)))
        }
        fun offered() = assertIs<Found.Game>(store.offer(Difficulty.JAWAN)).header.attempt
        play(3)
        play(5)
        for (name in listOf("profile.save", "profile.copy")) disk.content.remove(name)
        profiles.win()
        assertEquals(3, offered())
        play(7)
        profiles.win(7, "ridge", best) { it }
        assertEquals(3, offered())
    }

    @Test
    fun `Win · only the first won night of a mission changes his izzat, and the call says whether this night did`() {
        val disk = played()
        for (attempt in 6L..8L) ProfileStore(disk).begin(attempt)
        // Attempt 6 was lost, and nobody tells the profile. The first won night comes after it.
        repeat(2) { again -> assertEquals(Won(izzat = 90, counted = true, later = false, if (again == 0) setOf(reward) else emptySet()), ProfileStore(disk).win()) }
        val none = Won(izzat = 90, counted = false, later = true, emptySet())
        // Another night of the same mission, with a better time, and one on another level.
        for ((attempt, win) in mapOf(7L to Best(ticks = 5, Difficulty.COMMANDO), 8L to Best(ticks = 4, Difficulty.SHERDIL))) {
            repeat(2) { assertEquals(none, ProfileStore(disk).win(attempt, "camp", win) { error("The izzat of this mission is counted") }) }
            assertEquals(win, ProfileStore(disk).open().levels.best["camp"])
        }
        repeat(2) { assertEquals(none, ProfileStore(disk).win(77, "camp", best) { error("Nobody knows this attempt") }) }
        assertEquals(setOf(5L, 7L, 8L, 77L), ProfileStore(disk).open().counted, "These nights are over, and the lost one is not")
        ProfileStore(disk).begin(9)
        assertEquals(Won(izzat = 91, counted = true, later = false, setOf(Claim(9, "ridge_won"))), ProfileStore(disk).win(9, "ridge", best) { it + 1 })
    }
}

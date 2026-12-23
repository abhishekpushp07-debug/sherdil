package app.sherdil.firstnight

import app.sherdil.ai.n026.Harmed
import app.sherdil.ai.n026.Izzat
import app.sherdil.checkpoint.Files
import app.sherdil.checkpoint.Found
import app.sherdil.checkpoint.Generation
import app.sherdil.checkpoint.Output
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.save.Best
import app.sherdil.save.Claim
import app.sherdil.save.LevelBook
import app.sherdil.save.Profile
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The host tells the profile of a won night when the result appears. However often that happens, one record and one payment are left.
 * The profile, the saves and their files are the real ones. The host is the small one of these tests.
 */
class PaidOnceTest {
    @TempDir
    lateinit var folder: File
    private val phone by lazy { Phone(folder).also { it.begin() } }

    private companion object {
        const val LATER = ATTEMPT + 1
        val REWARD = Claim(ATTEMPT, "chowki7_won")
        val light = Input(take = ChowkiId.FIRE, holdFire = true)

        /** He stands before the fire. If harm is true, he has harmed a man who had given up. */
        fun almost(harm: Boolean): Played {
            var now = false
            return collecting(Rules.BASE.with(Stage.END) { if (now) it.events += Harmed(ChowkiId.SCOUT) }).also {
                it.take(ChowkiId.RADIO)
                now = harm
                it.step()
                now = false
                it.toTheFire()
            }
        }

        val harsh by lazy { almost(harm = true) }
        val clean by lazy { almost(harm = false) }

        /** What the profile holds after the harsh night, however often it ended. */
        val ONCE by lazy {
            val night = harsh.twin().also { it.hold(ChowkiId.FIRE, 90) }.attempt
            val best = night.result()!!.let { Best(it.ticks.toLong(), night.world.options.difficulty) }
            Profile(
                claimed = setOf(REWARD), attempts = setOf(ATTEMPT), izzat = 100 - Izzat.HARM, counted = setOf(ATTEMPT),
                levels = LevelBook(best = mapOf("chowki7" to best)),
            )
        }
    }

    private fun game(night: Played = harsh, number: Long = ATTEMPT, on: Phone = phone) = Game(on, night.twin().attempt, step = 5, number)
    private fun Game.win() = apply {
        repeat(90) { tick(light) }
        assertEquals(Status.WON, attempt.world.status)
    }

    private fun Game.end() = apply {
        win()
        toTheResult()
    }

    /** The result of a won night that he has heard to the end is there at once. */
    private fun reopen(game: Game, number: Long = ATTEMPT) = Game(phone, game.attempt, step = 5, number).also {
        assertNotNull(it.ending.result)
        it.tick()
    }

    private fun assertPaidOnce() {
        assertEquals(listOf(REWARD), phone.paid)
        assertEquals(ONCE, phone.profiles.open())
    }

    @Test
    fun `Paid once · the result stays on the screen, and is opened again after a new start`() {
        val game = game().win()
        repeat(30) { game.tick() }
        assertEquals(0, phone.told, "The story was not over")
        game.toTheResult()
        repeat(100) { game.tick() }
        assertEquals(1, phone.told)
        val again = reopen(game)
        assertEquals(2, phone.told)
        for (seen in listOf(game, again)) {
            assertEquals(true, seen.won?.counted)
            assertNull(seen.izzatLine)
        }
        assertPaidOnce()
    }

    @Test
    fun `Paid once · another won night of the mission adds nothing and says why, and the first one never does`() {
        val first = game().end()
        phone.begin(LATER)
        val later = game(number = LATER).end()
        assertEquals(false, later.won?.counted)
        assertNotNull(later.izzatLine)
        assertEquals(ONCE.izzat, later.won?.izzat)
        // Both results are opened once more.
        assertNull(reopen(first).izzatLine)
        assertNotNull(reopen(later, LATER).izzatLine)
        assertEquals(listOf(REWARD), phone.paid)
        assertEquals(ONCE.copy(attempts = setOf(ATTEMPT, LATER), counted = setOf(ATTEMPT, LATER)), phone.profiles.open())
    }

    @Test
    fun `Paid once · the same night won again with another time and other deeds changes nothing`() {
        game(clean).end()
        val before = phone.profiles.open()
        assertEquals(100, before.izzat)
        val slower = harsh.twin()
        repeat(100) { slower.step() }
        val again = game(slower).end()
        assertTrue(again.attempt.deeds.isNotEmpty())
        assertEquals(true, again.won?.counted)
        assertNull(again.izzatLine)
        assertEquals(before, phone.profiles.open())
        assertEquals(listOf(REWARD), phone.paid)
    }

    /** He took the radio, the night was saved, and he goes to the fire and wins. */
    private fun wonFromTheSave() = phone.open().also { game ->
        val night = Played(game.attempt)
        night.toTheFire()
        night.hold(ChowkiId.FIRE, 90)
        assertEquals(Status.WON, game.attempt.world.status)
    }

    private fun saveAtThePickup() {
        val start = collecting()
        RadioMessage(start.attempt)
        start.take(ChowkiId.RADIO)
        phone.save(phone.records.capture(start.world, ATTEMPT, step = 5, start.attempt.sitting))
    }

    @Test
    fun `Paid once · closed in the ending, he can still go on from the pickup, and the win after it is paid once`() {
        saveAtThePickup()
        val closed = wonFromTheSave()
        // Until the last words.
        repeat(2000) { if (Phrase.entries.last() !in closed.said) closed.tick() }
        assertNull(closed.ending.result)
        assertEquals(0, phone.told)
        assertEquals(Generation.LATEST, phone.find().from)
        val again = wonFromTheSave().also { it.toTheResult() }
        assertEquals(Phrase.entries.toList(), again.said)
        assertEquals(1, phone.told)
        assertEquals(listOf(REWARD), phone.paid)
        assertNull(again.izzatLine)
    }

    @Test
    fun `Paid once · once he has seen the result, that night is not offered again`() {
        saveAtThePickup()
        wonFromTheSave().toTheResult()
        assertEquals(Found.Nothing, phone.offer())
    }

    @Test
    fun `Paid once · once he has skipped to the result, that night is not offered again`() {
        saveAtThePickup()
        val game = wonFromTheSave()
        repeat(40) { game.tick() }
        assertEquals(Generation.LATEST, phone.find().from)
        game.ending.skip()
        game.tick()
        assertEquals(Found.Nothing, phone.offer())
        assertEquals(listOf(REWARD), phone.paid)
    }

    @Test
    fun `Paid once · when the profile was lost since he saved, his win is not paid, and nobody says that he had won before`() {
        saveAtThePickup()
        for (name in listOf("profile.save", "profile.copy")) assertTrue(File(folder, name).delete())
        val game = wonFromTheSave().also { it.toTheResult() }
        assertEquals(1, phone.told)
        assertEquals(emptyList(), phone.paid)
        assertNull(game.izzatLine)
    }

    @Test
    fun `Paid once · nobody tells the profile while he plays or after a loss, and the win after the retry is paid once`() {
        val before = phone.profiles.open()
        val game = game()
        repeat(10) { game.tick() }
        game.attempt.world.soldier.hp = 0.0
        repeat(400) { game.tick() }
        assertEquals(Status.LOST, game.attempt.world.status)
        assertEquals(0, phone.told)
        assertEquals(before, phone.profiles.open())
        game.retry()
        game.end()
        assertEquals(1, phone.told)
        assertEquals(listOf(REWARD), phone.paid)
        // Only the time is longer, because the lost ticks count too.
        assertEquals(ONCE.copy(levels = LevelBook()), phone.profiles.open().copy(levels = LevelBook()))
    }

    @Test
    fun `Paid once · nobody tells the profile of a night of practice`() {
        val before = phone.profiles.open()
        val night = harsh.twin()
        val practice = Attempt(night.night.mission, Rules.BASE, night.world, night.attempt.sitting, slot = SaveSlot.PRACTICE)
        val game = Game(phone, practice, step = 5).end()
        repeat(10) { game.tick() }
        assertEquals(0, phone.told)
        assertNull(game.izzatLine)
        assertEquals(before, phone.profiles.open())
    }

    @Test
    fun `Paid once · a skip on the very tick the result comes by itself`() {
        val game = game().end()
        game.ending.skip()
        repeat(3) { game.tick() }
        assertEquals(1, phone.told)
        assertPaidOnce()
    }

    /** The disk answers nothing at these steps. When there is no end to them, that is like a game that was killed. */
    private class DyingFiles(private val real: Files, private val silent: IntRange) : Files {
        var steps = 0
            private set
        private fun <T> step(action: () -> T): T = if (steps++ in silent) throw IOException("No answer at step ${steps - 1}") else action()
        override fun size(name: String) = step { real.size(name) }
        override fun read(name: String) = step { real.read(name) }
        override fun rename(from: String, to: String) = step { real.rename(from, to) }
        override fun syncFolder() = step { real.syncFolder() }
        override fun create(name: String): Output = step { real.create(name) }.let { out ->
            object : Output {
                override fun write(bytes: ByteArray) = step { out.write(bytes) }
                override fun sync() = step { out.sync() }
                override fun close() = step { out.close() }
            }
        }
    }

    @Test
    fun `Paid once · while the disk does not take it there is no line, and it is asked again until it does`() {
        val game = game().win()
        phone.profileFiles = DyingFiles(phone.files, 12..Int.MAX_VALUE)
        game.toTheResult()
        repeat(5) { game.tick() }
        assertEquals(6, phone.told)
        assertNull(game.won)
        assertNull(game.izzatLine)
        phone.profileFiles = phone.files
        repeat(5) { game.tick() }
        assertEquals(7, phone.told)
        assertEquals(true, game.won?.counted)
        assertPaidOnce()
    }

    @Test
    fun `Paid once · killed at any step of the disk, the next end leaves one whole record and never pays twice`() {
        val night = game().win().attempt
        var steps = 0
        do {
            val phone = Phone(File(folder, "$steps")).also { it.begin() }
            phone.profileFiles = DyingFiles(phone.files, steps++..Int.MAX_VALUE)
            val died = try { !phone.win(night).counted } catch (_: IOException) { true }
            phone.profileFiles = phone.files
            // What a kill takes away is only the answer. The record is what counts.
            repeat(2) { assertTrue(phone.win(night).counted) }
            assertEquals(ONCE, phone.profiles.open(), "Killed at step $steps")
            assertTrue(phone.paid.size <= 1, "Killed at step $steps")
        } while (died)
        assertTrue(steps > 30, "It was killed only $steps times")
        assertEquals(Status.WON, night.world.status)
    }

    @Test
    fun `Paid once · one failed step of the disk while the game goes on is told, or the record is whole all the same`() {
        val night = game().win().attempt
        var step = 0
        var thrown = 0
        do {
            val phone = Phone(File(folder, "$step")).also { it.begin() }
            val disk = DyingFiles(phone.files, step..step)
            phone.profileFiles = disk
            val answer = try { phone.win(night) } catch (_: IOException) { null }
            phone.profileFiles = phone.files
            if (answer == null) {
                thrown++
                assertTrue(phone.win(night).counted, "Step $step")
            }
            // A win that answered is kept already, without being told again.
            assertEquals(ONCE, phone.profiles.open(), "Step $step")
            assertTrue(phone.paid.size <= 1, "Step $step")
        } while (disk.steps > step++)
        assertTrue(thrown > 20, "Only $thrown steps failed")
    }
}

package app.sherdil.firstnight

import app.sherdil.ai.n026.Harmed
import app.sherdil.ai.n026.Izzat
import app.sherdil.ai.n026.izzatAfter
import app.sherdil.checkpoint.Files
import app.sherdil.checkpoint.Output
import app.sherdil.checkpoint.ProfileStore
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.save.Claim
import app.sherdil.save.Profile
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The end of one attempt is told to the profile again and again, and it leaves one record and one payment. The profile and its
 * files are the real ones. Which nights are paid at all is decided by the claim of N044.
 */
class PaidOnceTest {
    @TempDir
    lateinit var folder: File
    private val phone by lazy { Phone(folder) }

    /** Every call is a new start of the game. */
    private fun profiles(files: Files = phone.files) = ProfileStore(files)

    private companion object {
        val WON = Claim(ATTEMPT, "chowki7_won")

        /** He has harmed a man who had given up, and he is one tick away from the win. */
        val almost by lazy {
            var harm = false
            collecting(Rules.BASE.with(Stage.END) { if (harm) it.events += Harmed(ChowkiId.SCOUT) }).also {
                it.take(ChowkiId.RADIO)
                harm = true
                it.step()
                harm = false
                it.toTheFire()
                it.hold(ChowkiId.FIRE, 89)
            }
        }

        /** What the profile holds after this night, however often it ended. */
        val ONCE = Profile(claimed = setOf(WON), attempts = setOf(ATTEMPT), izzat = 100 - Izzat.HARM, counted = setOf(ATTEMPT))
        val light = Input(take = ChowkiId.FIRE, holdFire = true)
    }

    private fun oneTickBefore() = almost.twin().attempt
    private fun won() = oneTickBefore().also {
        it.step(light)
        assertEquals(Status.WON, it.world.status)
    }

    /** The terminal callback of a host, until M18's one call for it is there. It answers with what is to be paid now. */
    private fun ProfileStore.ended(night: Attempt): List<Claim> =
        if (night.result()?.status != Status.WON) emptyList()
        else countIzzat(ATTEMPT) { izzatAfter(it, night.deeds) }.pay.toList() + claim(WON)

    @Test
    fun `Paid once · the end told twice, and again after a new start`() {
        profiles().begin(ATTEMPT)
        val night = won()
        val store = profiles()
        assertEquals(listOf(WON), store.ended(night))
        assertEquals(emptyList(), store.ended(night))
        assertEquals(emptyList(), profiles().ended(night))
        assertEquals(ONCE, profiles().open())
    }

    @Test
    fun `Paid once · closed in the ending, he goes on from his save, wins again and is not paid again`() {
        profiles().begin(ATTEMPT)
        val start = collecting()
        start.take(ChowkiId.RADIO)
        RadioMessage(start.attempt)
        phone.save(phone.records.capture(start.world, ATTEMPT, step = 5, start.attempt.sitting))
        val paid = List(2) {
            val game = phone.open()
            val night = Played(game.attempt)
            night.toTheFire()
            night.hold(ChowkiId.FIRE, 90)
            repeat(20) { game.tick() }
            profiles().ended(game.attempt)
        }
        assertEquals(listOf(listOf(WON), emptyList()), paid)
        assertEquals(setOf(WON), profiles().open().claimed)
    }

    @Test
    fun `Paid once · a loss before it writes nothing, and the win after the retry is paid once`() {
        profiles().begin(ATTEMPT)
        val before = profiles().open()
        val night = oneTickBefore()
        night.world.soldier.hp = 0.0
        night.step(light)
        assertEquals(Status.LOST, night.world.status)
        repeat(2) { assertEquals(emptyList(), profiles().ended(night)) }
        assertEquals(before, profiles().open())
        night.retry()
        repeat(90) { night.step(light) }
        assertEquals(Status.WON, night.world.status)
        assertEquals(listOf(WON), List(3) { profiles().ended(night) }.flatten())
        assertEquals(ONCE, profiles().open())
    }

    @Test
    fun `Paid once · a skip on the very tick the result comes by itself`() {
        profiles().begin(ATTEMPT)
        val night = oneTickBefore()
        val ending = Ending(RadioMessage(night))
        night.step(light)
        repeat(2000) { if (ending.result == null) ending.step() }
        val results = listOf(ending.result, ending.run { skip().let { result } }, ending.run { step().let { result } })
        assertEquals(listOf(night.result()), results.distinct())
        assertEquals(listOf(WON), results.flatMap { profiles().ended(night) })
        assertEquals(ONCE, profiles().open())
    }

    /** The game is killed at this step of the disk, and nothing after it happens. */
    private class DyingFiles(private val real: Files, private val at: Int) : Files {
        private var steps = 0
        private fun <T> step(action: () -> T): T = if (steps++ >= at) throw IOException("Killed at step $at") else action()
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
    fun `Paid once · killed anywhere between the first byte and the payment, the next end leaves one whole record`() {
        val night = won()
        var kills = 0
        do {
            val files = Phone(File(folder, "$kills")).files
            profiles(files).begin(ATTEMPT)
            val died = runCatching { profiles(DyingFiles(files, kills++)).ended(night) }.isFailure
            // What a kill takes away is only the answer. The record is what counts.
            repeat(2) { profiles(files).ended(night) }
            assertEquals(ONCE, profiles(files).open(), "Killed at step $kills")
        } while (died)
        assertTrue(kills > 30, "It was killed only $kills times")
    }
}

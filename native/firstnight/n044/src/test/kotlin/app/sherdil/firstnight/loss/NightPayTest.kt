package app.sherdil.firstnight.loss

import app.sherdil.ai.n026.Tied
import app.sherdil.ai.n026.izzatAfter
import app.sherdil.checkpoint.DiskFiles
import app.sherdil.checkpoint.Files
import app.sherdil.checkpoint.ProfileStore
import app.sherdil.checkpoint.Won
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.SaveSlot
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.Cause
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Weapon
import app.sherdil.save.Best
import app.sherdil.save.Claim
import java.io.File
import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import org.junit.jupiter.api.io.TempDir

class NightPayTest {
    @TempDir
    lateinit var folder: File

    /** The real disk, with the way a desktop has to sync a folder. */
    private val disk by lazy { DiskFiles(folder) { FileChannel.open(it.toPath(), StandardOpenOption.READ).use { open -> open.force(true) } } }

    /** The button alone ties him here. How a man is tied is tested where that rule lives. */
    private val ties = Rules.BASE.with(Stage.ITEMS) { if (it.controls.tie) it.events += Tied(101) }

    /** A night in which he ties the first guard. */
    private fun night(slot: SaveSlot = SaveSlot.CAMPAIGN) =
        Attempt(chowki7(), ties, seed = 7, Options(Difficulty.JAWAN), slot = slot).apply { tie() }

    private fun Attempt.tie() = step(Input(tie = true, holdFire = true))

    /** What a host does when a night is over. */
    private fun ProfileStore.pay(attempt: Attempt, number: Long): Won? =
        attempt.best()?.let { best -> win(number, "chowki7", best) { izzat -> izzatAfter(izzat, attempt.deeds) } }

    /** Another mission has cost him izzat, so there is room for more. */
    private fun ProfileStore.lowerIzzat() {
        begin(99)
        win(99, "camp", Best(ticks = 1, kills = 0)) { 50 }
    }

    private fun paid(store: ProfileStore) = store.open().run { claimed.filter { it.result == "chowki7_won" } to izzat }

    @Test
    fun `Pay · only a won night of the campaign asks for its pay, and a second one gets neither credit nor izzat`() {
        val store = ProfileStore(disk).apply { lowerIzzat() }
        val first = night()
        store.begin(1)
        repeat(2) {
            first.fall()
            assertNull(store.pay(first, 1))
            first.retry()
            assertNull(store.pay(first, 1), "He still plays")
        }
        assertNull(store.pay(night(SaveSlot.PRACTICE).apply { win() }, 1))
        assertEquals(emptyList<Claim>() to 50, paid(store))

        // He ties him again and wins in the end.
        first.tie()
        first.win()
        repeat(2) { assertEquals(52 to true, store.pay(first, 1)?.run { izzat to counted }) }
        val again = first.startOver().apply { tie() }
        store.begin(3)
        again.fall()
        assertNull(store.pay(again, 3))
        again.retry()
        again.tie()
        again.win()
        repeat(2) { assertEquals(52 to false, store.pay(again, 3)?.run { izzat to counted }) }
        assertEquals(listOf(Claim(1, "chowki7_won")) to 52, paid(ProfileStore(disk)))
    }

    @Test
    fun `Pay · a win that a full disk refused is asked for again after another win, and only one of the two is paid`() {
        var full = false
        val store = ProfileStore(object : Files by disk {
            override fun create(name: String) = if (full) throw IOException("No space left on device") else disk.create(name)
        }).apply { lowerIzzat() }
        val (third, fifth) = List(2) { night().apply { win() } }
        store.begin(3)
        full = true
        assertFailsWith<IOException> { store.pay(third, 3) }
        full = false
        store.begin(5)
        assertEquals(true, store.pay(fifth, 5)?.counted)
        assertEquals(false, store.pay(third, 3)?.counted)
        assertEquals(listOf(Claim(5, "chowki7_won")) to 52, paid(store))
    }

    @Test
    fun `Pay · the best win has the time, the kills and the level that the result screen shows`() {
        // Two men fall to the same gun on the first tick. After the retry he plays that tick again, and the sitting counts all of it.
        val kills = Rules.BASE.with(Stage.DAMAGE) {
            if (it.tick == 1L) for (man in 101L..102L) it.events += Event.Kill(it.soldier.id, man, it.soldier.pos, Cause.BULLET, it.soldier.pos, Weapon.PISTOL, gun = null, head = false)
        }
        val attempt = Attempt(chowki7(), kills, seed = 7, Options(Difficulty.COMMANDO))
        attempt.step(Input(holdFire = true))
        attempt.fall()
        attempt.retry()
        attempt.win()
        val result = assertNotNull(attempt.result())
        assertEquals(mapOf<Weapon?, Int>(Weapon.PISTOL to 4), result.kills)
        assertEquals(Best(result.ticks.toLong(), kills = 4, Difficulty.COMMANDO), attempt.best())
    }
}

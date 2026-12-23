package app.sherdil.firstnight.loss

import app.sherdil.checkpoint.DiskFiles
import app.sherdil.checkpoint.ProfileStore
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.SaveSlot
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.save.Claim
import java.io.File
import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.jupiter.api.io.TempDir

class NightPayTest {
    @TempDir
    lateinit var folder: File

    /** The real store on the real disk, with the way a desktop has to sync a folder. */
    private fun store() = ProfileStore(DiskFiles(folder) { FileChannel.open(it.toPath(), StandardOpenOption.READ).use { open -> open.force(true) } })

    /** A night of the first mission that ends like this on its first tick. How it is really won does not matter for the pay. */
    private fun night(end: Status, slot: SaveSlot = SaveSlot.CAMPAIGN) =
        Attempt(chowki7(), Rules.BASE.with(Stage.END) { it.status = end }, seed = 7, slot = slot).apply { step(Input()) }

    @Test
    fun `Pay · winning the first night a second time under a new number pays nothing more`() {
        val store = store()
        val nights = listOf(
            night(Status.LOST), night(Status.WON, SaveSlot.PRACTICE), night(Status.WON), night(Status.LOST), night(Status.WON),
        )
        val paid = nights.mapIndexed { index, night ->
            val number = index + 1L
            store.begin(number)
            // Each is asked twice, like a result screen that is opened again.
            (1..2).flatMap { night.claim(number, store.open().claimed)?.let(store::claim).orEmpty() }
        }
        val first = Claim(3, "chowki7_won")
        assertEquals(listOf(emptyList(), emptyList(), listOf(first), emptyList(), emptyList()), paid)
        assertEquals(setOf(first), store().open().claimed)
    }
}

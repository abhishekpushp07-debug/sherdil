package app.sherdil.checkpoint

import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val KILLS = 25

/** A game of its own that does nothing but save, one step after the other. It names every step once it is saved. */
object SavingGame {
    @JvmStatic
    fun main(args: Array<String>) {
        val store = CheckpointStore(disk(File(args[0])), RECORDS)
        for (step in args[1].toInt()..Int.MAX_VALUE) {
            check(store.save(capture(rounds = step % 20 + 1, step = step)) == Saved.Done)
            println(step)
        }
    }
}

/**
 * A real process is killed with SIGKILL while it saves. A record goes out in one write, so a kill falls between the steps of a
 * save and not inside a file. InterruptedSaveTest cuts a file at every byte. The kernel keeps what the process had written, so
 * this says nothing about a loss of power. PowerCutTest does that, on a disk made for the test.
 */
class KilledGameTest {
    @TempDir
    lateinit var folder: File

    @Test
    fun `Killed · a game killed while it saves starts again with the last step it finished, or the one it was saving`() {
        val random = Random(7)
        var last = 0
        var stillWaiting = 0
        repeat(KILLS) { round ->
            val game = ProcessBuilder(
                File(System.getProperty("java.home"), "bin/java").path, "-cp", System.getProperty("java.class.path"),
                SavingGame::class.java.name, folder.path, "${last + 1}",
            ).redirectError(ProcessBuilder.Redirect.DISCARD).start()
            val said = game.inputStream.bufferedReader()
            last = said.readLine().toInt()
            Thread.sleep(random.nextLong(0, 60))
            // Unlike the process itself, its handle leaves the output open.
            game.toHandle().destroyForcibly()
            // The last line may be cut off, so only whole ones count.
            said.readText().substringBeforeLast('\n', "").lines().lastOrNull { it.isNotEmpty() }?.let { last = it.toInt() }
            assertEquals(128 + 9, game.waitFor(), "Round $round did not end by SIGKILL")

            if (File(folder, "checkpoint.save.tmp").exists()) stillWaiting++
            val found = assertIs<Found.Game>(CheckpointStore(disk(folder), RECORDS).open(), "Round $round")
            assertTrue(found.header.step - last in 0..1, "Round $round: step $last was saved, and step ${found.header.step} was found")
            assertEquals(found.header.step % 20 + 1, found.rounds)
            last = found.header.step
        }
        println("Killed $KILLS times after $last saves, $stillWaiting times with a file still waiting")
        assertTrue(stillWaiting > 0, "No kill came in the middle of a save, so this proved nothing")
    }
}

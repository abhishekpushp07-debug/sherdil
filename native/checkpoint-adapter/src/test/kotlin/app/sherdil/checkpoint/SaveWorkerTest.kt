package app.sherdil.checkpoint

import app.sherdil.save.Capture
import org.junit.jupiter.api.Timeout
import java.util.concurrent.LinkedBlockingQueue
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotEquals

/** The order comes from gates in the disk and never from waiting for a while. */
@Timeout(30)
class SaveWorkerTest {
    /** A disk that stops each new file until the test lets it go on. */
    private class SlowDisk(private val real: MemoryFiles = MemoryFiles()) : Files by real {
        val reached = LinkedBlockingQueue<Thread>()
        val gates = LinkedBlockingQueue<Unit>()
        override fun create(name: String): Output {
            reached.put(Thread.currentThread())
            gates.take()
            return real.create(name)
        }
    }

    private val disk = SlowDisk()
    private val store = CheckpointStore(disk, RECORDS)
    private val saved = LinkedBlockingQueue<Pair<Int, Saved>>()
    private val worker = SaveWorker(store) { capture, result -> saved.put(capture.step to result) }

    private fun step(step: Int, attempt: Long = 1): Capture = capture(rounds = step, attempt, step)

    @Test
    fun `Worker · an older slow save never lands after a newer one, and only the newest that waits is written`() {
        worker.offer(step(1))
        // The disk is busy with the first step. The play thread goes on and reaches three more.
        assertNotEquals(Thread.currentThread(), disk.reached.take())
        for (step in 2..4) worker.offer(step(step))
        repeat(2) { disk.gates.put(Unit) }
        worker.close()

        assertEquals(listOf(1 to Saved.Done, 4 to Saved.Done), saved.toList())
        assertEquals(1, disk.reached.size, "Steps 2 and 3 were never written")
        assertEquals(4, store.open().rounds)
    }

    @Test
    fun `Worker · a new attempt that has played for a shorter time still comes after the old one`() {
        worker.offer(step(9))
        disk.reached.take()
        worker.offer(step(10))
        worker.offer(step(1, attempt = 2))
        repeat(2) { disk.gates.put(Unit) }
        worker.close()
        assertEquals(2, assertIs<Found.Game>(store.open()).header.attempt)
    }

    @Test
    fun `Worker · closing waits for the last save, and nothing can be offered afterwards`() {
        worker.offer(step(1))
        val closing = thread { worker.close() }
        disk.reached.take()
        while (closing.state != Thread.State.WAITING && closing.isAlive) Thread.onSpinWait()
        assertEquals(emptyList(), saved.toList())
        disk.gates.put(Unit)
        closing.join()
        assertEquals(listOf(1 to Saved.Done), saved.toList())
        assertFailsWith<IllegalStateException> { worker.offer(step(2)) }
        worker.close()
    }

    @Test
    fun `Worker · a save that fails is reported, and the next one is still written`() {
        var broken = true
        val real = MemoryFiles()
        val files = object : Files by real {
            override fun create(name: String) = if (broken) throw NotImplementedError("Not even an Exception") else real.create(name)
        }
        val failing = SaveWorker(CheckpointStore(files, RECORDS)) { capture, result -> saved.put(capture.step to result) }
        failing.offer(step(1))
        assertIs<Saved.Failed>(saved.take().second)
        broken = false
        failing.offer(step(2))
        failing.close()
        assertEquals(2 to Saved.Done, saved.take())
        assertEquals(2, CheckpointStore(files, RECORDS).open().rounds)
    }
}

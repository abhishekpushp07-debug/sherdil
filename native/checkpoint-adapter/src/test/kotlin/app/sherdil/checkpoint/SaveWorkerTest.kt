package app.sherdil.checkpoint

import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.save.Capture
import app.sherdil.save.assertSameWorld
import org.junit.jupiter.api.Timeout
import java.io.IOException
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotEquals

/**
 * The order comes from gates in the disk and never from waiting for a while. A gate that nobody opens would hold its thread for
 * ever, because a save lets no exception out, so every test has a thread of its own.
 */
@Timeout(30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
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

    @Test
    fun `Worker · a failed step that is offered again does not push out a newer one, and may be repeated while it is the newest`() {
        val five = step(5)
        val six = step(6)
        // The disk is full for as long as step 5 is written the first time.
        val full = AtomicBoolean(true)
        val results = LinkedBlockingQueue<Pair<Int, Saved>>()
        val real = SlowDisk()
        val files = object : Files by real {
            override fun create(name: String): Output = real.create(name).also { if (full.get()) throw IOException("The disk is full") }
        }
        lateinit var worker: SaveWorker
        worker = SaveWorker(CheckpointStore(files, RECORDS)) { capture, result ->
            if (result is Saved.Failed) worker.offer(capture)
            // Before the test hears of it, because the test fills the disk again.
            full.set(false)
            results.put(capture.step to result)
        }
        worker.offer(five)
        real.reached.take()
        worker.offer(six)
        repeat(2) { real.gates.put(Unit) }
        assertEquals(5, results.take().first)
        assertEquals(6 to Saved.Done, results.take())

        full.set(true)
        worker.offer(six)
        repeat(2) { real.gates.put(Unit) }
        assertIs<Saved.Failed>(results.take().second)
        assertEquals(6 to Saved.Done, results.take())
        worker.close()
        assertEquals(6, CheckpointStore(real, RECORDS).open().rounds)
    }

    @Test
    fun `Worker · a host that throws in its answer still gets every later save, and hears of it when it closes`() {
        val store = CheckpointStore(MemoryFiles(), RECORDS)
        val answered = LinkedBlockingQueue<Int>()
        val worker = SaveWorker(store) { capture, _ ->
            answered.put(capture.step)
            error("The host failed at step ${capture.step}")
        }
        for (step in 1..2) {
            worker.offer(step(step))
            assertEquals(step, answered.take())
        }
        worker.offer(step(3))
        val problem = assertFailsWith<IllegalStateException> { worker.close() }
        assertEquals("The host failed at step 1", problem.message)
        assertEquals(2, problem.suppressed.size)
        assertEquals(3, store.open().rounds)
    }

    @Test
    fun `Worker · closing from inside the answer fails at once and does not hang`() {
        lateinit var worker: SaveWorker
        worker = SaveWorker(CheckpointStore(MemoryFiles(), RECORDS)) { _, _ -> worker.close() }
        worker.offer(step(1))
        assertContains(assertFailsWith<IllegalStateException> { worker.close() }.message.orEmpty(), "onSaved")
    }

    @Test
    fun `Worker · a failed step that is offered again while the game closes is left alone, and closing goes well`() {
        val full = object : Files by disk {
            override fun create(name: String): Output = disk.create(name).also { throw IOException("The disk is full") }
        }
        val results = LinkedBlockingQueue<Saved>()
        lateinit var worker: SaveWorker
        worker = SaveWorker(CheckpointStore(full, RECORDS)) { capture, result ->
            results.put(result)
            worker.offer(capture)
        }
        worker.offer(step(1))
        disk.reached.take()
        var problem: Throwable? = null
        val closing = thread { problem = runCatching { worker.close() }.exceptionOrNull() }
        while (closing.state != Thread.State.WAITING && closing.isAlive) Thread.onSpinWait()
        disk.gates.put(Unit)
        closing.join()
        assertEquals(null, problem)
        assertIs<Saved.Failed>(results.single())
    }

    @Test
    fun `Worker · closing with one save running and one waiting writes both, in order`() {
        worker.offer(step(1))
        disk.reached.take()
        worker.offer(step(2))
        val closing = thread { worker.close() }
        while (closing.state != Thread.State.WAITING && closing.isAlive) Thread.onSpinWait()
        repeat(2) { disk.gates.put(Unit) }
        closing.join()
        assertEquals(listOf(1 to Saved.Done, 2 to Saved.Done), saved.toList())
        assertEquals(2, store.open().rounds)
    }

    @Test
    fun `Worker · it writes the moment of the capture, whatever the game does while it waits`() {
        val live = world(rounds = 9)
        worker.offer(step(1))
        disk.reached.take()
        worker.offer(assertIs<Capture>(RECORDS.capture(live, attempt = 1, step = 2)))
        repeat(40) { Rules.BASE.step(live, Input(mx = 1.0)) }
        live.soldier.gun!!.rounds = 1
        repeat(2) { disk.gates.put(Unit) }
        worker.close()
        assertSameWorld(world(rounds = 9), assertIs<Found.Game>(store.open()).world)
    }
}

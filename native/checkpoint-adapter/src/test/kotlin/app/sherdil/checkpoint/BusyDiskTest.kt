package app.sherdil.checkpoint

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.CompletableFuture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** A save is under way on one thread when another thread asks the same store for something. */
class BusyDiskTest {
    /** Runs this while the older save has left its place and the new one has not taken it yet. */
    private fun duringASave(ask: (CheckpointStore) -> Any): Any {
        val real = MemoryFiles()
        CheckpointStore(real, RECORDS).run { for (step in 1..2) assertEquals(Saved.Done, save(capture(rounds = step, step = step))) }
        val between = CountDownLatch(1)
        val goOn = CountDownLatch(1)
        val store = CheckpointStore(object : Files by real {
            override fun rename(from: String, to: String) {
                real.rename(from, to)
                if (from != "checkpoint.save") return
                between.countDown()
                assertTrue(goOn.await(20, TimeUnit.SECONDS))
            }
        }, RECORDS)
        val saved = CompletableFuture.supplyAsync { store.save(capture(rounds = 3, step = 3)) }
        assertTrue(between.await(20, TimeUnit.SECONDS))
        val answer = CompletableFuture.supplyAsync { ask(store) }
        try {
            assertFailsWith<TimeoutException>("It did not wait for the save") { answer.get(200, TimeUnit.MILLISECONDS) }
        } finally {
            goOn.countDown()
        }
        assertEquals(Saved.Done, saved.get(20, TimeUnit.SECONDS))
        assertEquals(3, assertIs<Found.Game>(CheckpointStore(real, RECORDS).open()).header.step)
        return answer.get(20, TimeUnit.SECONDS)
    }

    @Test
    fun `Busy · opening waits for a save that is under way and finds the new step`() {
        assertEquals(3, assertIs<Found.Game>(duringASave { it.open() }).header.step)
    }

    @Test
    fun `Busy · another save and clearing the way wait too`() {
        assertEquals(Saved.Done, duringASave { it.save(capture(rounds = 3, step = 3)) })
        assertEquals(Saved.Done, duringASave { it.clearTheWay() })
    }
}

package app.sherdil.checkpoint

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.n027.withDirector
import app.sherdil.rules.Calibre
import app.sherdil.rules.Input
import app.sherdil.rules.Rng
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.forward
import app.sherdil.rules.scenarios.crowd
import app.sherdil.save.Capture
import app.sherdil.save.Place
import app.sherdil.save.Records
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.lang.management.ManagementFactory
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val WARM_UP = 1_500
private const val SAMPLES = 3_000

/** A real run captures once at each step of the mission. Here every tick is captured, and one in 30 is written. */
private const val SAVE_EVERY = 30

/** What a tick of the rules and the enemies may take on this machine, in milliseconds. */
private const val TICK_LIMIT = 4.0

/** A busy machine takes the thread off its core. This clock then stands still. */
private val CLOCK = ManagementFactory.getThreadMXBean()

/** Two hundred enemies, 400 things and 100 pieces of cover. The numbers are from this machine, and a phone is slower. */
class CaptureTimeTest {
    @TempDir
    lateinit var folder: File

    /** Which thread did what to the disk. */
    private class Traced(private val real: Files) : Files {
        val did = ConcurrentHashMap<Pair<String, String>, AtomicInteger>()
        private fun note(what: String) = did.computeIfAbsent(Thread.currentThread().name to what) { AtomicInteger() }.incrementAndGet()

        override fun size(name: String): Long? = real.size(name).also { note("look") }
        override fun read(name: String): ByteArray = real.read(name).also { note("read") }
        override fun rename(from: String, to: String) = real.rename(from, to).also { note("rename") }
        override fun syncFolder() = real.syncFolder().also { note("sync the folder") }
        override fun create(name: String): Output = real.create(name).let { out ->
            note("create")
            object : Output {
                override fun write(bytes: ByteArray) = out.write(bytes).also { note("write") }
                override fun sync() = out.sync().also { note("sync") }
                override fun close() = out.close()
            }
        }
    }

    @Test
    fun `Time · a capture of the crowd takes a small part of a tick, and only the worker touches the disk`() = time("Crowd", Rules.BASE)

    @Test
    fun `Time · the same with everything that the real enemies remember`() = time("Crowd with real enemies", Rules.BASE.withDirector()) { world ->
        world.foes.count { it.hp > 0.0 && Minds.of(world)[it].state is State.Combat }
    }

    private fun time(name: String, base: Rules, fighting: ((World) -> Int)? = null) {
        // Nobody dies of his wounds and the rifle never runs out, so the last capture is as full as the first.
        val rules = base.with(Stage.END) { world ->
            world.soldier.hp = 10_000.0
            world.soldier.ammo.add(Calibre.MM556, Calibre.MM556.carry)
            for (foe in world.foes) if (foe.hp > 0.0) foe.hp = foe.kind.hp
        }
        val world = crowd().world(seed = 1)
        rules.step(world, Input())
        val records = Records(rules = 1, { Place(crowd()) }, codecsFor(world))
        val disk = Traced(disk(File(folder, "saves")))
        val answers = ConcurrentHashMap<String, AtomicInteger>()
        val worker = SaveWorker(CheckpointStore(disk, records)) { _, saved -> answers.computeIfAbsent("$saved") { AtomicInteger() }.incrementAndGet() }
        fun capture() = records.capture(world, attempt = 1, step = world.tick.toInt()).let { assertIs<Capture>(it, "$it") }
        val first = System.nanoTime().let { start -> capture().let { System.nanoTime() - start } }

        val captures = LongArray(SAMPLES)
        val both = LongArray(SAMPLES)
        val waits = LongArray(SAMPLES)
        val rng = Rng(5)
        var way = Vec2(0.0, 0.0)
        var fought = 0
        val searches = ArrayList<Pair<Long, Int>>()
        for (sample in -WARM_UP until SAMPLES) {
            if (world.tick % 90 == 0L) way = forward(rng.between(0.0, 2 * PI))
            val before = CLOCK.currentThreadCpuTime
            rules.step(world, Input(mx = way.x, my = way.y))
            val stepped = CLOCK.currentThreadCpuTime
            val start = System.nanoTime()
            val capture = capture()
            if (world.tick % SAVE_EVERY == 0L) worker.offer(capture)
            val end = System.nanoTime()
            val captured = CLOCK.currentThreadCpuTime
            if (sample < 0) continue
            captures[sample] = captured - stepped
            both[sample] = captured - before
            waits[sample] = end - start
            fought += fighting?.invoke(world) ?: 0
            if (fighting != null && searching(world)) searches += captures[sample] to records.write(capture).size
        }
        worker.close()

        fun LongArray.at(share: Double) = sorted()[ceil(SAMPLES * share).toInt() - 1] / 1e6
        val size = File(folder, "saves/checkpoint.save").length()
        println("$name, $SAMPLES captures of $size bytes, processor time of the play thread:")
        println("   capture p50 %.3f ms, p99 %.3f ms, longest %.3f ms. By the wall clock the longest took %.3f ms, and the very first %.1f ms".format(captures.at(0.5), captures.at(0.99), captures.at(1.0), waits.at(1.0), first / 1e6))
        println("   tick and capture together p99 %.3f ms. The capture's p99 is %.0f%% of the %.0f ms that a tick may take".format(both.at(0.99), captures.at(0.99) / TICK_LIMIT * 100, TICK_LIMIT))
        if (fighting != null) println(
            "   while a search for a way was going on, ${searches.size} captures: longest %.3f ms, largest %d bytes".format(searches.maxOf { it.first } / 1e6, searches.maxOf { it.second }),
        )
        println("   trace: " + disk.did.entries.sortedBy { "${it.key}" }.joinToString { (key, count) -> "${key.first} did ${key.second} $count times" })
        println("   answers: $answers")

        assertEquals(setOf("checkpoint writer"), disk.did.keys.map { it.first }.toSet())
        assertEquals(setOf("${Saved.Done}"), answers.keys.toSet<String>())
        assertTrue(answers.values.sumOf { it.get() } > 20, "Too few saves ran beside the game")
        assertTrue(captures.at(0.99) < TICK_LIMIT, "A capture takes longer than a tick may")
        // An idle crowd would remember little.
        if (fighting != null) {
            assertTrue(fought > SAMPLES * 12, "Only ${fought / SAMPLES} men fought")
            assertTrue(searches.size >= 10, "Only ${searches.size} captures fell into a search")
        }
    }
}

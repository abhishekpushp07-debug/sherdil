package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ClockTest {
    private val range = SCENARIOS.getValue("range")()
    private val draws = Rules.BASE.with(Stage.AI) { it.rng.next() }
    private val east = Input(mx = 1.0)
    private val second = 1_000_000_000L

    private fun clock() = GameClock(draws, range.world(seed = 7))

    /** Six seconds of frames at one display rate. */
    private fun play(framesPerSecond: Int, between: (GameClock) -> Unit = {}): GameClock {
        val clock = clock()
        val frames = 6 * framesPerSecond
        for (frame in 0 until frames) {
            // Whole nanoseconds that add up exactly to six seconds.
            clock.advance(6 * second * (frame + 1) / frames - 6 * second * frame / frames, east)
            between(clock)
        }
        return clock
    }

    @Test
    fun `Clock · every display rate gives the same thirty steps a second`() {
        val results = listOf(24, 30, 60, 90, 120, 144).associateWith { play(it).world }
        assertEquals(setOf(180L), results.values.map { it.tick }.toSet())
        assertEquals(1, results.values.map { it.fingerprint() }.toSet().size)
    }

    @Test
    fun `Clock · each completed tick is delivered once, in order`() {
        val clock = clock()
        val seen = mutableListOf<Long>()
        repeat(20) { clock.advance(second / 10, east) { seen += it.tick } }
        assertEquals((1L..60L).toList(), seen)
        clock.advance(0, east) { seen += it.tick }
        assertEquals(60, seen.size)
    }

    @Test
    fun `Clock · a negative advance changes nothing and says so`() {
        val clock = play(60)
        clock.advance(second / 45, east)
        clock.world.events += Event.Lost()
        fun now() = with(clock) { listOf(world.fingerprint(), fraction, world.controls, world.events.toList()) }
        val before = now()
        val refused = clock.advance(-1, Input(my = 1.0))
        assertEquals(0, refused.steps)
        assertEquals("Time ran backwards by 1 ns", refused.problem)
        assertEquals(before, now())
        assertEquals(Advance(0, "Time ran backwards by 9223372036854775808 ns"), clock.advance(Long.MIN_VALUE, east))
        assertNull(clock.advance(1, east).problem)

        for (paused in listOf(false, true)) {
            clock.paused = paused
            var asked = 0
            assertEquals("Time ran backwards by 1 ns", clock.advance(-1, { asked++; east }).problem)
            assertEquals(0 to paused, asked to clock.paused)
        }
    }

    @Test
    fun `Clock · a long stall is cut short and says so`() {
        val clock = clock()
        val stalled = clock.advance(second, east)
        assertEquals(GameClock.MAX_STEPS, stalled.steps)
        assertNotNull(stalled.problem)
        assertEquals(GameClock.MAX_STEPS.toLong(), clock.world.tick)
        assertEquals(1, clock.advance(second / 30 + 1, east).steps)
        assertEquals(GameClock.MAX_STEPS, clock.advance(Long.MAX_VALUE, east).steps)
    }

    @Test
    fun `Clock · a pause during a slow frame holds at once`() {
        val clock = clock()
        val seen = mutableListOf<Long>()
        fun advance(nanos: Long) = clock.advance(nanos, east) { seen += it.tick; clock.paused = true }
        assertEquals(Advance(1), advance(second / 8))
        assertEquals(Advance(0), advance(second / 8))
        assertEquals(listOf(1L), seen)
        val held = clock.fraction
        assertTrue(held in 0.0..<1.0, "$held")
        clock.paused = false
        assertEquals(1, clock.advance(second / 30, east).steps, "The rest of the slow frame is gone")
    }

    @Test
    fun `Clock · a slow frame that stops partway asks once for each tick it plays`() {
        fun asked(onTick: (GameClock) -> Unit): List<Long> {
            val clock = clock()
            val asked = mutableListOf<Long>()
            clock.advance(second, { asked += it; east }) { onTick(clock) }
            return asked
        }
        for (at in 1L..5L) {
            assertEquals((0L until at).toList(), asked { if (it.world.tick == at) it.paused = true }, "Paused at tick $at")
            assertEquals((0L until at).toList(), asked { if (it.world.tick == at) it.world.status = Status.LOST }, "Lost at tick $at")
        }
        assertEquals((0L..4L).toList(), asked { })
    }

    @Test
    fun `Clock · a finished run is delivered once`() {
        val doomed = GameClock(draws.with(Stage.DAMAGE) { if (it.tick == 2L) it.soldier.hp = 0.0 }, range.world(seed = 7))
        val events = mutableListOf<Event>()
        repeat(10) { doomed.advance(second / 8, east) { events += it.events } }
        assertEquals(3L to listOf<Event>(Event.Lost()), doomed.world.tick to events)
        assertEquals(Advance(0), doomed.advance(second / 8, east))
    }

    @Test
    fun `Clock · one input for a whole frame reaches every tick of it`() {
        val clock = clock()
        val heard = mutableListOf<Input>()
        assertEquals(3, clock.advance(second / 10, east) { heard += it.controls }.steps)
        assertEquals(List(3) { east }, heard)
    }

    @Test
    fun `Clock · a quick tap reaches exactly one tick`() {
        val taps = ArrayDeque<Long>()
        val heard = mutableListOf<Pair<Long, Input>>()
        val asked = mutableListOf<Long>()
        val clock = GameClock(Rules.EMPTY.with(Stage.INPUT) { heard += it.tick to it.controls }, range.world(seed = 7))
        fun advance(millis: Long) = clock.advance(millis * second / 1000, { tick ->
            asked += tick
            east.copy(tap = taps.removeFirstOrNull())
        })

        taps += 5
        assertEquals(0, advance(10).steps)
        assertEquals(1, advance(24).steps, "The tap waits for the first real tick")
        taps += 6
        assertEquals(3, advance(100).steps)
        taps += 7
        clock.paused = true
        advance(100)
        clock.paused = false
        assertEquals(1, advance(34).steps)
        clock.world.status = Status.LOST
        taps += 8
        advance(100)
        assertEquals(listOf(0L to 5L, 1L to 6L, 2L to null, 3L to null, 4L to 7L), heard.map { (tick, input) -> tick to input.tap })
        assertEquals(setOf(1.0), heard.map { it.second.mx }.toSet())
        assertEquals(listOf(0L, 1L, 2L, 3L, 4L), asked)
        assertEquals(listOf(8L), taps.toList(), "A finished run takes no tap")
    }

    @Test
    fun `Clock · pausing again and again costs no draw and no tick`() {
        val steady = play(60)
        val paused = play(60) { clock ->
            clock.paused = true
            assertEquals(Advance(0), clock.advance(5 * second, Input(my = 1.0)))
            clock.paused = false
            clock.paused = true
            clock.paused = false
        }
        assertEquals(steady.world.tick, paused.world.tick)
        assertEquals(steady.world.fingerprint(), paused.world.fingerprint())
        assertEquals(steady.fraction, paused.fraction)
    }
}

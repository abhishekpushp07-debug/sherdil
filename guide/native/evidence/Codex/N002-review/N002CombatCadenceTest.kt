package app.sherdil.rules

import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

class N002CombatCadenceTest {
    private val second = 1_000_000_000L
    private val scenario = range()

    private fun input(tick: Long) = Input(
        holdFire = tick !in 6L..20L,
        tap = if (tick == 6L) 5L else null,
        reload = tick == 24L,
    )

    private fun direct(): Pair<World, List<KeyedEvent>> {
        val world = scenario.world(seed = 7)
        val events = mutableListOf<KeyedEvent>()
        repeat(150) {
            Rules.BASE.step(world, input(it.toLong()))
            events += world.keyedEvents()
        }
        assertEquals(150L, world.tick)
        assertTrue(events.any { it.event is Event.Shot })
        assertEquals(1, events.count { it.event is Event.ReloadDone })
        println("Seed 7, shots at ticks " + events.filter { it.event is Event.Shot }.map { it.key.tick } +
            ", reload done at " + events.single { it.event is Event.ReloadDone }.key.tick +
            ", events " + events.size + ", fingerprint " + world.fingerprint())
        return world to events
    }

    @Test
    fun samplingOnlyTheLastTickOfEachFrameLosesTheFirstShot() {
        val (expected, events) = direct()
        val clock = GameClock(Rules.BASE, scenario.world(seed = 7))
        val sampled = mutableListOf<KeyedEvent>()
        repeat(50) {
            assertEquals(Advance(3), clock.advance(second / 10, ::input))
            sampled += clock.world.keyedEvents()
        }
        assertEquals(expected.fingerprint(), clock.world.fingerprint())
        val shot = events.first { it.event is Event.Shot }
        assertEquals(Mismatch(shot.key, shot.event, null), firstMismatch(events, sampled))
    }

    @Test
    fun combatSurvivesFrameGroupingAndTwoPausesDuringReload() {
        val (expected, events) = direct()
        for (hz in listOf(30, 60, 90, 120)) {
            val frames = List(5 * hz) { (it + 1) * second / hz - it * second / hz }
            checkFrames("$hz Hz", frames, expected, events)
        }
        checkFrames("uneven", List(25) { listOf(100L, 14L, 86L) }.flatten().map { it * 1_000_000L }, expected, events)
    }

    private fun checkFrames(label: String, frames: List<Long>, expected: World, events: List<KeyedEvent>) {
        val world = scenario.world(seed = 7)
        val clock = GameClock(Rules.BASE, world)
        val log = InputLog(scenario.id, world.seed)
        val seen = mutableListOf<KeyedEvent>()
        fun rounds() = world.soldier.gun!!.rounds + world.soldier.ammo[Calibre.MM556]
        val initial = rounds()
        var shots = 0
        var ticks = 0L
        var pauses = 0
        assertEquals(5 * second, frames.sum(), label)
        for (frame in frames) {
            val advance = clock.advance(frame, { tick ->
                assertEquals(ticks, tick, label)
                input(tick).also { log.record(world, it) }
            }) { finished ->
                assertEquals(++ticks, finished.tick, label)
                val batch = finished.keyedEvents()
                seen += batch
                shots += batch.count { it.event is Event.Shot }
                assertEquals(initial, rounds() + shots, "$label tick $ticks")
            }
            assertNull(advance.problem, label)
            if (pauses < 2 && ticks >= 31L + 15L * pauses) {
                assertTrue(world.soldier.action is Action.Reload, label)
                val before = world.fingerprint() to clock.fraction
                clock.paused = true
                val paused = clock.advance(second, { fail("Input while paused") }) { fail("Tick while paused") }
                assertEquals(Advance(0), paused, label)
                assertEquals(before, world.fingerprint() to clock.fraction, label)
                clock.paused = false
                pauses++
            }
        }
        assertEquals(2, pauses, label)
        assertEquals(150L, ticks, label)
        assertEquals(ticks, log.end, label)
        assertEquals(seen.size, seen.map { it.key }.toSet().size, label)
        assertNull(firstMismatch(events, seen), label)
        assertEquals(expected.fingerprint(), world.fingerprint(), label)
        assertEquals(expected.fingerprint(), log.play(scenario, Rules.BASE).fingerprint(), label)
    }
}

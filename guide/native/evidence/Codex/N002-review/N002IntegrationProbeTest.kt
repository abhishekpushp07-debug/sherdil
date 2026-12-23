package app.sherdil.rules

import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class N002IntegrationProbeTest {
    @Test
    fun terminalCallbackExactlyOnce() {
        val world = range().world(seed = 7)
        world.soldier.hp = 0.0
        val clock = GameClock(Rules.BASE, world)
        val seen = mutableListOf<Pair<Long, List<KeyedEvent>>>()
        val first = clock.advance(100_000_000L, Input()) { seen += it.tick to it.keyedEvents() }
        val later = clock.advance(34_000_000L, Input()) { seen += it.tick to it.keyedEvents() }
        assertEquals(1L, world.tick)
        assertEquals(Status.LOST, world.status)
        assertEquals(1 to 0, first.steps to later.steps)
        val (tick, events) = seen.single()
        assertEquals(1L, tick)
        val lost = events.single()
        assertEquals(EventKey(0L, 0), lost.key)
        assertIs<Event.Lost>(lost.event)
    }

    private fun sampleTaps(vararg frames: Pair<Long, Input>): List<Pair<Long, Long?>> {
        val seen = mutableListOf<Pair<Long, Long?>>()
        val rules = Rules.BASE.with(Stage.INPUT) { seen += it.tick to it.controls.tap }
        val clock = GameClock(rules, range().world(seed = 7))
        val taps = ArrayDeque<Long>()
        for ((nanos, input) in frames) {
            input.tap?.let { taps.addLast(it) }
            clock.advance(nanos, { input.copy(tap = taps.removeFirstOrNull()) })
        }
        return seen
    }

    @Test
    fun tapSurvivesZeroTickFrame() {
        assertEquals(listOf<Pair<Long, Long?>>(0L to 5L),
            sampleTaps(10_000_000L to Input(tap = 5), 24_000_000L to Input()))
    }

    @Test
    fun tapConsumedOnceInThreeTickFrame() {
        assertEquals(listOf<Pair<Long, Long?>>(0L to 5L, 1L to null, 2L to null),
            sampleTaps(100_000_000L to Input(tap = 5)))
    }

    @Test
    fun sourceChangesDoNotAlterWorldOrCopy() {
        val points = mutableListOf(Vec2(30.0, 95.0))
        val zones = mutableListOf(Zone(Shape.Box(1.0, 1.0, 2.0, 2.0), Surface.WOOD, 0.0))
        val foe = range().foes.first().copy(routine = Routine.Patrol(points))
        val world = range().copy(foes = listOf(foe), zones = zones).world(seed = 7)
        val copy = world.copy()
        fun retained() = listOf(world, copy).map { candidate ->
            (candidate.foes.single().routine as Routine.Patrol).points.size to candidate.zones.size
        }
        val expected = listOf(1 to 1, 1 to 1)
        assertEquals(expected, retained())
        points.clear()
        zones.clear()
        assertEquals(expected, retained(), "Entries in (patrol points, zones) for world, copy")
    }
}

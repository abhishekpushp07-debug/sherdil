package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private data class Heard(val name: String) : Event

class EventOrderTest {
    private val rules = listOf(Stage.NOISE to "step", Stage.FIRE to "shot", Stage.DAMAGE to "hit")
        .fold(Rules.EMPTY) { rules, (stage, name) -> rules.with(stage) { if (it.tick % 2 == 0L) it.events += Heard(name) } }

    private fun stream(ticks: Int, order: (Long) -> List<Stage> = { Stage.entries }): List<KeyedEvent> {
        val world = World(seed = 1, size = Size(9.0, 9.0), soldier = Soldier(0, Vec2(4.0, 4.0), 100.0), nextId = 1)
        return List(ticks) {
            rules.step(world, Input(), order(world.tick))
            world.keyedEvents()
        }.flatten()
    }

    @Test
    fun `Events · a permuted tick names the first event out of place`() {
        val right = stream(8)
        assertEquals(12, right.size)
        assertEquals(KeyedEvent(EventKey(tick = 2, ordinal = 1), Heard("shot")), right[4])
        assertNull(firstMismatch(right, stream(8)))

        val swapped = Stage.entries.toMutableList().apply {
            this[Stage.FIRE.ordinal] = Stage.DAMAGE
            this[Stage.DAMAGE.ordinal] = Stage.FIRE
        }
        val permuted = stream(8) { tick -> if (tick == 4L) swapped else Stage.entries }
        assertEquals(Mismatch(EventKey(4, 1), Heard("shot"), Heard("hit")), firstMismatch(right, permuted))
        assertEquals(Mismatch(EventKey(6, 2), Heard("hit"), null), firstMismatch(right, right.dropLast(1)))
        assertEquals(Mismatch(EventKey(6, 2), null, Heard("hit")), firstMismatch(right.dropLast(1), right))
        assertEquals(Mismatch(EventKey(0, 0), Heard("step"), null), firstMismatch(right, right.drop(1)))
    }
}

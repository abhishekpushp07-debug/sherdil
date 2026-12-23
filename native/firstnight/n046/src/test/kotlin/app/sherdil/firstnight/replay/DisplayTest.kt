package app.sherdil.firstnight.replay

import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.withNight
import app.sherdil.rules.Advance
import app.sherdil.rules.Event
import app.sherdil.rules.GameClock
import app.sherdil.rules.Input
import app.sherdil.rules.Status
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.save.forgetFingers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private const val SECOND = 1_000_000_000L

/** The won night on the clock of the game, with the frames of some display. */
class DisplayTest {
    /** What the night asked for and did. A shot is a tick and the rounds left in the gun after it. */
    private class Shown {
        val asked = mutableListOf<Pair<Long, Input>>()
        val shots = mutableListOf<Pair<Long, Int?>>()
        val frames = mutableListOf<Advance>()
        lateinit var world: World
        val wholeNight get() = Triple(asked, shots, world.fingerprint())
    }

    /** Each frame takes as long as it says. The player's inputs wait in a queue until a tick asks for one. */
    private fun show(frame: (Shown) -> Long): Shown {
        val shown = Shown()
        val clock = GameClock(FirstNight.rules.withNight(), FirstNight.mission.start(won.log.identity.seed))
        shown.world = clock.world
        clock.world.forgetFingers()
        val queue = ArrayDeque(won.log.touches)
        while (clock.world.status == Status.PLAYING) {
            shown.frames += clock.advance(frame(shown), { tick -> queue.removeFirst().also { shown.asked += tick to it } }) { world ->
                val mine = world.events.count { it is Event.Shot && it.who == world.soldier.id }
                repeat(mine) { shown.shots += world.tick to world.soldier.gun?.rounds }
            }
        }
        assertTrue(queue.isEmpty(), "${queue.size} inputs were never used")
        return shown
    }

    private fun assertWon(shown: Shown, about: String) {
        assertEquals(won.world.fingerprint(), shown.world.fingerprint(), about)
        assertEquals(won.log.touches, shown.asked.map { it.second }, about)
        assertEquals((0 until won.log.end).toList(), shown.asked.map { it.first }, "$about: every tick asks once")
    }

    private fun every(hertz: Int) = show { it.frames.size.toLong().let { at -> (at + 1) * SECOND / hertz - at * SECOND / hertz } }

    @Test
    fun `Display · at 30, 60 and 90 pictures a second the night takes the same inputs and shoots on the same ticks`() {
        val nights = listOf(30, 60, 90).associateWith(::every)
        for ((hertz, shown) in nights) {
            assertWon(shown, "$hertz Hz")
            assertEquals(nights.getValue(30).shots, shown.shots, "$hertz Hz")
            // One frame may be needed more or less, because a tick is not a whole number of nanoseconds.
            assertEquals(won.log.end * hertz / 30.0, shown.frames.size.toDouble(), 3.0, "$hertz Hz")
            assertTrue(shown.frames.all { it.problem == null })
        }
        assertTrue(nights.getValue(30).shots.size > 20, "He hardly shot")
    }

    @Test
    fun `Display · a picture that comes late in a burst loses no input, no shot and no round`() {
        val smooth = every(60)
        val at = smooth.shots.map { it.first }
        // Two more rounds come within five ticks after this one, so the late picture covers a part of a burst.
        val burst = assertNotNull(at.indices.find { at.getOrElse(it + 2) { Long.MAX_VALUE } - at[it] <= GameClock.MAX_STEPS }, "There is no burst")
        // A part of a tick may be waiting already when the late picture comes.
        for ((late, ticks) in listOf(SECOND / 10 to 3..4, SECOND / 6 to 5..5, SECOND to 5..5, 60 * SECOND to 5..5)) {
            var stalled = false
            val shown = show {
                val now = !stalled && it.world.tick == at[burst]
                stalled = stalled || now
                if (now) late else SECOND / 60
            }
            val about = "A picture that is ${late / 1_000_000} ms late"
            assertTrue(stalled, about)
            assertWon(shown, about)
            assertEquals(smooth.shots, shown.shots, about)
            assertTrue(shown.frames.maxOf { it.steps } in ticks, about)
            // The clock tells when time was lost. The inputs only wait.
            assertEquals(late > SECOND / 6, shown.frames.any { it.problem != null }, about)
        }
        // Every shot took one round.
        for ((one, next) in smooth.shots.zipWithNext()) if (next.first - one.first <= 3) assertEquals(one.second!! - 1, next.second)
    }
}

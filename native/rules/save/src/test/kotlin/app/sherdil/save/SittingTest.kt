package app.sherdil.save

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.fingerprint
import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class SittingTest {
    private fun game(sittings: PartCodec<*>? = MemoryCodec("sitting")) = Records(RULES, { Place(range()) }, listOf(MemoryCodec()), sittings)
    private val world = played(ticks = 3).also { it.parts["n021"] = Memory(sortedMapOf(5L to 1.5)) }
    private fun tally(retries: Double) = Memory(sortedMapOf(1L to retries))
    private fun Records.saved(sitting: Memory?) = write(assertIs<Capture>(capture(world, attempt = 1, step = 2, sitting)))
    private val Reading.Opened.retries get() = (sitting as Memory?)?.lastSeen?.get(1)

    @Test
    fun `Sitting · what he did in this sitting comes back beside the world, and does not change the world's fingerprint`() {
        val opened = game().opened(game().saved(tally(2.0)))
        assertEquals(2.0, opened.retries)
        assertSameWorld(world, opened.world)
        assertEquals(world.fingerprint(), opened.world.fingerprint())
    }

    @Test
    fun `Sitting · a save without one opens and says so`() = assertNull(game().opened(game().saved(null)).sitting)

    @Test
    fun `Sitting · what happens after the capture is not in the save`() {
        val live = tally(2.0)
        val capture = assertIs<Capture>(game().capture(world, attempt = 1, step = 2, live))
        live.lastSeen[1] = 3.0
        assertEquals(2.0, game().opened(game().write(capture)).retries)
    }

    @Test
    fun `Sitting · one that this game does not know is refused by its name, and one from a newer game is left alone`() {
        val saved = game().saved(tally(2.0))
        for (other in listOf(null, MemoryCodec("tally"))) assertContains(assertIs<Reading.Unsupported>(game(other).read(saved)).reason, "sitting")
        val newer = object : MemoryCodec("sitting") {
            override val version = 2
        }
        assertContains(assertIs<Reading.TooNew>(game().read(game(newer).saved(tally(2.0)))).reason, "sitting")
        assertIs<Captured.Refused>(game(null).capture(world, attempt = 1, step = 2, tally(2.0)))
    }

    @Test
    fun `Sitting · each new step takes it along, and a retry saves the checkpoint again with one retry more`() {
        val saves = StepSaves(game(), Mode.CAMPAIGN, attempt = 1, step = 1)
        val first = game().write(assertIs<Capture>(saves.afterTick(world, step = 2, tally(0.0))))
        val again = game().opened(first)
        assertEquals(0.0, again.retries)

        val second = game().opened(game().write(assertIs<Capture>(saves.afterRetry(again.world, step = 2, tally(1.0)))))
        assertEquals(1.0, second.retries)
        assertEquals(2, second.header.step)
        assertSameWorld(world, second.world)
        assertNull(saves.afterTick(second.world, step = 2, tally(1.0)), "The same step is not saved again")
    }

    @Test
    fun `Sitting · a run that is lost before its first checkpoint never writes another run's world as its own`() {
        val old = game().opened(game().write(assertIs<Capture>(game().capture(world, attempt = 1, step = 5, tally(0.0)))))
        val second = StepSaves(game(), Mode.CAMPAIGN, attempt = 2, step = 1)
        assertNull(second.afterTick(world, step = 1, tally(0.0)))
        assertNull(second.afterRetry(old.header, old.world, tally(1.0)))
        assertNull(second.afterRetry(old.world, step = 5, tally(1.0)))
        assertEquals(2, assertIs<Capture>(second.afterTick(world, step = 2, tally(1.0))).step, "Its own first step is saved as always")
        assertEquals(1.0, game().opened(game().write(assertIs<Capture>(second.afterRetry(world, step = 2, tally(1.0))))).retries)
    }

    @Test
    fun `Sitting · the mission before this one is another run too, although the attempt is the same`() {
        val old = game().opened(game().saved(tally(0.0)))
        val elsewhere = StepSaves(game(), Mode.CAMPAIGN, attempt = 1, step = 1)
        val yard = range().copy(id = "yard").world(seed = 7).also { Rules.BASE.step(it, Input()) }
        assertNull(elsewhere.afterTick(yard, step = 1))
        assertNull(elsewhere.afterRetry(old.header, old.world, tally(1.0)))
    }

    @Test
    fun `Sitting · after a new start of the game he tries again from the save of his own run`() {
        val own = game().opened(game().saved(tally(0.0)))
        val capture = assertIs<Capture>(StepSaves(game(), Mode.CAMPAIGN, attempt = 1, step = 2).afterRetry(own.header, own.world, tally(1.0)))
        assertEquals(1L to 2, capture.attempt to capture.step)
    }

    @Test
    fun `Sitting · after a retry nothing is saved where there are no checkpoints`() {
        val practice = game().opened(game().saved(null))
        assertNull(StepSaves(game(), Mode.PRACTICE, attempt = 1, step = 1).afterRetry(practice.header, practice.world, tally(1.0)))
        val sherdil = range().world(seed = 7, Options(Difficulty.SHERDIL)).also { Rules.BASE.step(it, Input()) }
        assertNull(StepSaves(game(), Mode.CAMPAIGN, attempt = 1, step = 1).afterRetry(practice.header, sherdil, tally(1.0)))
    }
}

package app.sherdil.firstnight.loss

import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.GameClock
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import kotlin.test.Test
import kotlin.test.assertEquals

/** A burst that somebody fires. Its first round is due at once and two wait in the mixer's queue. */
private data object Burst : Event

/** Keeps a queue as a real mixer does, and writes down everything it is told. */
private class FakeMixer : Mixer {
    var started = 0
    var queued = 0
    val told = mutableListOf<String>()

    override fun play(events: List<Event>) {
        val bursts = events.count { it is Burst }
        started += bursts
        queued += 2 * bursts
        if (bursts > 0) told += "burst"
    }

    override fun dropQueued() {
        queued = 0
        told += "drop"
    }

    override fun fadeField() {
        told += "fade"
    }

    override fun playLoss() {
        told += "loss"
    }
}

private fun field() = Scenario("field", Size(60.0, 60.0), Vec2(30.0, 30.0)).world(seed = 7)

/** A burst on ticks 1 and 2, and on tick 2 the end that the test gives. */
private fun rules(end: (World) -> Unit) = Rules.BASE.with(Stage.DAMAGE) {
    if (it.tick in 1L..2L) it.events += Burst
    if (it.tick == 2L) end(it)
}

private fun fall(world: World) = applyHit(world, Hit(world.soldier.id, 1000.0, Cause.BLAST, Vec2(31.0, 30.0), by = null))

class LossSoundTest {
    @Test
    fun `Loss sound · the bursts stop, the field fades and one cue plays`() {
        val mixer = FakeMixer()
        val sound = BattleSound(mixer)
        val world = field()
        // One slow frame plays five ticks, and he falls in the middle of it.
        GameClock(rules(::fall), world).advance(170_000_000, Input(), sound::after)
        assertEquals(Status.LOST, world.status)
        assertEquals(listOf("burst", "burst", "drop", "fade", "loss"), mixer.told)
        assertEquals(2, mixer.started, "The shot of the last tick is heard")
        assertEquals(0, mixer.queued)
    }

    @Test
    fun `Loss sound · a lost post settles the field too`() {
        val mixer = FakeMixer()
        val world = field()
        GameClock(rules { it.status = Status.LOST }, world).advance(170_000_000, Input(), BattleSound(mixer)::after)
        assertEquals(listOf("burst", "burst", "drop", "fade", "loss"), mixer.told)
    }

    @Test
    fun `Loss sound · handing over the last tick again changes nothing`() {
        val mixer = FakeMixer()
        val sound = BattleSound(mixer)
        val world = field()
        repeat(3) { rules(::fall).step(world, Input()) }
        repeat(3) { sound.after(world) }
        assertEquals(listOf("burst", "drop", "fade", "loss"), mixer.told)
        assertEquals(0, mixer.queued)
    }

    @Test
    fun `Loss sound · after a win the last shots sound once, however often the last tick is handed over`() {
        val mixer = FakeMixer()
        val sound = BattleSound(mixer)
        val world = field()
        repeat(3) { rules { it.status = Status.WON }.step(world, Input()) }
        repeat(3) { sound.after(world) }
        assertEquals(listOf("burst"), mixer.told)
        assertEquals(2, mixer.queued, "What he fired before he won dies away by itself")
    }

    @Test
    fun `Loss sound · a fight that goes on, or is won, keeps its sound`() {
        for (end in listOf<(World) -> Unit>({}, { it.status = Status.WON })) {
            val mixer = FakeMixer()
            val world = field()
            GameClock(rules(end), world).advance(110_000_000, Input(), BattleSound(mixer)::after)
            assertEquals(listOf("burst", "burst"), mixer.told)
            assertEquals(4, mixer.queued)
        }
    }

    @Test
    fun `Loss sound · after a retry the fight sounds again and a second loss has its own cue`() {
        val mixer = FakeMixer()
        val sound = BattleSound(mixer)
        val start = field()
        repeat(2) {
            // A retry plays a new copy of the world, as Attempt does.
            val world = start.copy()
            repeat(3) { rules(::fall).step(world, Input()); sound.after(world) }
        }
        val once = listOf("burst", "burst", "drop", "fade", "loss")
        assertEquals(once + once, mixer.told)
    }
}

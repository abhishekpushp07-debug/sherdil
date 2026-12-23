package app.sherdil.firstnight

import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.raise
import app.sherdil.firstnight.Yard.play
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.addToBag
import app.sherdil.rules.plus
import kotlin.test.Test
import kotlin.test.assertEquals

/** The yard with a trench far from everybody. */
private val TRENCH = Vec2(80.0, 20.0)
private val MISSION = Yard.mission.copy(steps = Yard.STEPS.map { if (it is Step.Defend) it.copy(trench = TRENCH) else it })

class TrenchTest {
    /** Both devices are placed and the attack begins with this tick. */
    private fun ready(change: World.(Night) -> Unit = {}) = MISSION.start(seed = 7).also {
        val night = Night.of(it)
        night.arrived = 0
        night.spotStates.fill(SpotState.ARMED)
        it.soldier.pos = Vec2(60.0, 20.0)
        it.change(night)
        it.play()
        assertEquals("defend", it.nightView().step?.id)
    }

    private fun assertSent(world: World) {
        assertEquals(TRENCH, world.nightView().target)
        assertEquals(Word.TRENCH, world.nightView().word)
    }

    private fun assertFree(world: World, target: Vec2? = null) {
        assertEquals(target, world.nightView().target)
        assertEquals(world.nightView().step?.word, world.nightView().word)
    }

    @Test
    fun `Trench · with both devices placed the marker leads to the trench, until he has been there once`() {
        val world = ready()
        assertSent(world)
        world.play(30)
        assertSent(world)
        world.soldier.pos = TRENCH + Vec2(0.9, 0.0)
        world.play()
        assertFree(world)
        world.soldier.pos = Vec2(60.0, 20.0)
        world.play()
        assertFree(world)
    }

    @Test
    fun `Trench · he was in the trench before, and is still sent there when the devices are placed`() {
        val world = MISSION.start(seed = 7)
        Night.of(world).arrived = 0
        world.soldier.pos = TRENCH
        world.play()
        assertEquals("plant", world.nightView().step?.id)
        Night.of(world).spotStates.fill(SpotState.ARMED)
        world.soldier.pos = Vec2(60.0, 20.0)
        world.play()
        assertSent(world)
    }

    @Test
    fun `Trench · the first enemy who sees him ends the advice, and a noise does not`() {
        val world = ready()
        val foe = Foe(90, FoeKind.BANDOOKCHI, Vec2(60.0, 30.0), FoeKind.BANDOOKCHI.hp, Routine.Stand)
        world.foes += foe
        fun notice(level: Notice) = Yard.rules.with(Stage.SENSES) { raise(it, foe, level, it.soldier.pos) }.step(world, Input())
        notice(Notice.ALERT)
        assertSent(world)
        notice(Notice.SEEN)
        assertFree(world)
        world.foes -= foe
        world.play()
        assertFree(world)
    }

    @Test
    fun `Trench · when the minute is over a device in his hands comes first, and without one the trench does`() {
        val carrying = ready {
            it.spotStates[1] = SpotState.EMPTY
            it.arrived = -ticks(60).toLong()
            addToBag(soldier, DEVICE, 1)
        }
        assertFree(carrying, Yard.SPOTS[1].at)
        val empty = ready {
            it.spotStates[1] = SpotState.EMPTY
            it.arrived = -ticks(60).toLong()
        }
        assertSent(empty)
        empty.soldier.pos = TRENCH
        empty.play()
        assertFree(empty, Yard.SPOTS[1].at)
    }

    @Test
    fun `Trench · a retry of the defence sends him there again`() {
        val attempt = Attempt(MISSION, Rules.BASE, seed = 7)
        Night.of(attempt.world).arrived = 0
        Night.of(attempt.world).spotStates.fill(SpotState.ARMED)
        attempt.world.soldier.pos = Vec2(60.0, 20.0)
        attempt.step(Input())
        attempt.world.soldier.pos = TRENCH
        attempt.step(Input())
        assertFree(attempt.world)
        attempt.world.status = Status.LOST
        attempt.retry()
        assertSent(attempt.world)
    }
}

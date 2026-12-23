package app.sherdil.firstnight

import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.raise
import app.sherdil.firstnight.Yard.addAttacker
import app.sherdil.firstnight.Yard.play
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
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
private val ALL_OF_IT = Shape.Box(75.0, 19.0, 10.0, 2.0)
private val MISSION = Yard.mission.copy(steps = Yard.STEPS.map { if (it is Step.Defend) it.copy(trench = ALL_OF_IT) else it })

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

    private fun assertFree(world: World, target: Vec2? = null, word: Word? = world.nightView().step?.word) {
        assertEquals(target, world.nightView().target)
        assertEquals(word, world.nightView().word)
    }

    @Test
    fun `Trench · with both devices placed the marker leads to the trench, until he has been there once`() {
        val world = ready()
        assertSent(world)
        world.play(30)
        assertSent(world)
        world.soldier.pos = TRENCH + Vec2(0.0, 1.5)
        world.play()
        assertSent(world)
        // Anywhere in it will do.
        world.soldier.pos = TRENCH + Vec2(-4.5, 0.5)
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
    fun `Trench · it goes on when an enemy hears or sees him on the way there`() {
        val world = ready()
        val foe = Foe(90, FoeKind.BANDOOKCHI, Vec2(60.0, 30.0), FoeKind.BANDOOKCHI.hp, Routine.Stand)
        world.foes += foe
        fun notice(level: Notice) = Yard.rules.with(Stage.SENSES) { raise(it, foe, level, it.soldier.pos) }.step(world, Input())
        notice(Notice.ALERT)
        assertSent(world)
        notice(Notice.SEEN)
        assertSent(world)
    }

    @Test
    fun `Trench · when the minute is over a device in his hands comes first, and without one the trench does`() {
        val carrying = ready {
            it.spotStates[1] = SpotState.EMPTY
            it.arrived = -ticks(60).toLong()
            addToBag(soldier, DEVICE, 1)
        }
        assertFree(carrying, Yard.SPOTS[1].at, Word.OPEN_SPOT)
        val empty = ready {
            it.spotStates[1] = SpotState.EMPTY
            it.arrived = -ticks(60).toLong()
        }
        assertSent(empty)
        empty.soldier.pos = TRENCH
        empty.play()
        assertFree(empty, Yard.SPOTS[1].at, Word.NO_DEVICE)
    }

    @Test
    fun `Trench · with one device placed and one in his hands, marker and text both name the open mark until it is filled`() {
        val world = MISSION.start(seed = 7)
        val night = Night.of(world)
        night.arrived = 0
        night.spotStates[0] = SpotState.ARMED
        world.soldier.pos = Vec2(60.0, 20.0)
        val mark = Yard.SPOTS[1].at
        world.addItem(DEVICE, Vec2(65.0, 20.0))
        assertFree(world, Vec2(65.0, 20.0), Word.NO_DEVICE)
        world.items.removeLast()
        addToBag(world.soldier, DEVICE, 1)
        assertFree(world, mark, night.plant.word)
        assertEquals("plant", world.nightView().step?.id)

        night.pressure = -30
        world.addAttacker()
        world.play()
        assertFree(world, mark, Word.OPEN_SPOT)
        night.pressure = -ticks(210) + 1L
        assertEquals(1, world.nightView().secondsLeft)
        assertFree(world, mark, Word.OPEN_SPOT)
        world.play()
        assertEquals(0, world.nightView().secondsLeft)
        assertFree(world, mark, Word.CLOCK_WAITS)
        assertEquals("defend", world.nightView().step?.id, "The clock waits for him")

        world.soldier.pos = mark
        world.play(60, Input(take = Yard.SPOTS[1].id, holdFire = true))
        assertEquals("collect", world.nightView().step?.id)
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

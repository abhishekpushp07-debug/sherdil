package app.sherdil.firstnight

import app.sherdil.firstnight.Yard.play
import app.sherdil.rules.Input
import app.sherdil.rules.REACH
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.addToBag
import app.sherdil.rules.distance
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.moment
import app.sherdil.rules.resumeAt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** When a finger on the button counts. The rule itself is written down in Night.kt. */
class ButtonTest {
    /** The night as it comes back from a save: the same facts, and nobody touches the screen. */
    private fun World.loaded() = copy().also {
        it.resumeAt(it.moment.copy(lastControls = Input()))
        it.controls = Input()
    }

    @Test
    fun `Button · after loading a device needs its whole second again`() {
        val spot = Yard.SPOTS[0]
        val world = Yard.world {
            it.arrived = 0
            addToBag(soldier, DEVICE, 2)
            soldier.pos = spot.at
        }
        world.play(59, Input(take = spot.id))
        val loaded = world.loaded()
        world.play(1, Input(take = spot.id))
        assertEquals(SpotState.ARMED, Night.of(world).spots[0], "Without the save one more tick is enough")
        loaded.play(59, Input(take = spot.id))
        assertEquals(SpotState.EMPTY, Night.of(loaded).spots[0])
        loaded.play(1, Input(take = spot.id))
        assertEquals(SpotState.ARMED, Night.of(loaded).spots[0])
    }

    @Test
    fun `Button · after loading the fire needs its whole time again`() {
        val world = Yard.world {
            it.arrived = 0
            it.pressure = 0
            it.postHeld = true
            it.radioHeld = true
            it.floor = Floor.ROOF
            soldier.pos = Yard.FIRE_AT
            soldier.raised = ROOF_METRES
        }
        world.play(89, Input(take = Yard.FIRE))
        val loaded = world.loaded()
        world.play(1, Input(take = Yard.FIRE))
        assertEquals(Status.WON, world.status)
        loaded.play(89, Input(take = Yard.FIRE))
        assertEquals(Status.PLAYING, loaded.status)
        loaded.play(1, Input(take = Yard.FIRE))
        assertEquals(Status.WON, loaded.status)
    }

    /** The radio lies beside the foot of the stair, within reach from the ground and from the first steps. */
    private val attempt = Attempt(chowki7(), Rules.BASE, seed = 7).apply {
        world.foes.clear()
        with(Night.of(world)) {
            arrived = 0
            pressure = 0
            postHeld = true
            radioAt = Vec2(87.2, 91.2)
        }
    }
    private val night get() = Night.of(attempt.world)

    private fun walk(to: Vec2, take: Long?) = repeat(120) {
        val way = to - attempt.world.soldier.pos
        val push = if (way.length < 0.1) Vec2(0.0, 0.0) else Vec2(way.x / way.length, way.y / way.length)
        attempt.step(Input(mx = push.x, my = push.y, take = take, holdFire = true))
    }

    @Test
    fun `Button · stepping onto the stair is not letting go of the radio`() {
        attempt.world.soldier.pos = STAIR_FOOT
        walk(STAIR_FOOT, ChowkiId.RADIO)
        assertEquals(ChowkiId.RADIO, night.holding)
        walk(LANDING, ChowkiId.RADIO)
        walk(Vec2(86.3, 98.05), ChowkiId.RADIO)
        assertEquals(Floor.ROOF, night.floor)
        walk(Vec2(86.3, 98.05), null)
        assertFalse(night.radioHeld)
    }

    @Test
    fun `Button · letting go on the way up takes the radio only while it is in reach`() {
        attempt.world.soldier.pos = STAIR_FOOT
        walk(STAIR_FOOT, ChowkiId.RADIO)
        val rules = Rules.BASE.withMission()
        val up = Input(my = 1.0, holdFire = true)
        val taken = mutableListOf<Boolean>()
        while (night.floor != Floor.ROOF) {
            val next = attempt.world.copy().also { rules.step(it, up) }
            assertEquals(distance(next.soldier.pos, night.radioAt!!) <= REACH, Night.of(next).radioHeld, "At ${next.soldier.pos}")
            taken += Night.of(next).radioHeld
            attempt.step(up.copy(take = ChowkiId.RADIO))
            assertEquals(Status.PLAYING, attempt.world.status, "The night ended before he reached the roof")
        }
        assertEquals(listOf(true, false), taken.distinct())
    }

    @Test
    fun `Button · a finger that went down on the roof does not take the radio below`() {
        attempt.world.soldier.pos = STAIR_FOOT
        for (to in listOf(LANDING, Vec2(86.3, 98.05))) walk(to, null)
        walk(Vec2(86.3, 98.05), ChowkiId.RADIO)
        walk(LANDING, ChowkiId.RADIO)
        walk(STAIR_FOOT, ChowkiId.RADIO)
        assertEquals(Floor.OUTSIDE, night.floor)
        assertNull(night.holding)
        walk(STAIR_FOOT, null)
        assertFalse(night.radioHeld)
        walk(STAIR_FOOT, ChowkiId.RADIO)
        walk(STAIR_FOOT, null)
        assertTrue(night.radioHeld, "A new press beside it does")
    }

    @Test
    fun `Button · sliding from the radio to something else is not letting go`() {
        attempt.world.soldier.pos = STAIR_FOOT
        walk(STAIR_FOOT, ChowkiId.RADIO)
        walk(STAIR_FOOT, 999L)
        walk(STAIR_FOOT, null)
        assertFalse(night.radioHeld)
    }

    @Test
    fun `Button · the clue needs a press beside the radio too`() {
        night.postHeld = false
        night.spotStates.fill(SpotState.SPENT)
        attempt.world.soldier.pos = STAIR_FOOT
        for (to in listOf(LANDING, Vec2(86.3, 98.05))) walk(to, null)
        walk(Vec2(86.3, 98.05), ChowkiId.RADIO)
        walk(LANDING, ChowkiId.RADIO)
        walk(STAIR_FOOT, ChowkiId.RADIO)
        assertFalse(night.clueSeen)
        walk(STAIR_FOOT, null)
        walk(STAIR_FOOT, ChowkiId.RADIO)
        assertTrue(night.clueSeen)
    }

    @Test
    fun `Button · he can duck and stand at the edge of the roof while he lights the fire`() {
        night.radioHeld = true
        attempt.world.soldier.pos = Vec2(86.0, 92.6)
        attempt.step(Input(aad = true, holdFire = true))
        assertTrue(attempt.world.soldier.shelter != null, "He starts from cover behind the wall")
        for (to in listOf(STAIR_FOOT, LANDING, Vec2(86.0, 98.05), Vec2(84.0, 93.4))) walk(to, null)
        assertEquals(Floor.ROOF, night.floor)
        repeat(89) { attempt.step(Input(take = ChowkiId.FIRE, aad = it > 10, holdFire = true)) }
        assertEquals(89, night.heldTicks)
        attempt.step(Input(take = ChowkiId.FIRE, holdFire = true))
        assertTrue(night.lit)
    }

    @Test
    fun `Button · the scout must come with a group`() {
        val mission = chowki7()
        val steps = mission.steps.map { if (it is Step.Collect) it.copy(scout = 101) else it }
        assertEquals(listOf("No group brings the scout 101"), mission.copy(steps = steps).problems())
    }
}

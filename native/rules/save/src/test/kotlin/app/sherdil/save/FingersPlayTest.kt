package app.sherdil.save

import app.sherdil.rules.Calibre
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DropPack
import app.sherdil.rules.Event
import app.sherdil.rules.FireMode
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Guard
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.ScenarioItem
import app.sherdil.rules.Shape
import app.sherdil.rules.Slot
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.addToBag
import app.sherdil.rules.guard
import app.sherdil.rules.moment
import app.sherdil.rules.resumeAt
import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** Every control there is, held over a save. Only two last: hold fire, and hiding until the player uses a control. */
class FingersPlayTest {
    private val yard = range().copy(items = listOf(ScenarioItem(3, "ammo_${Calibre.MM556.id}_ball", Vec2(31.5, 110.0), count = 30)))
    private val records = records(scenario = yard)
    private val nothing = Input(holdFire = true)

    private fun start() = yard.world(seed = 7).also {
        it.soldier.ammo.take(Calibre.MM556, 60)
        it.soldier.gun!!.rounds = 3
        addToBag(it.soldier, "bandage", 3)
        it.play(nothing)
    }

    private fun World.play(input: Input): List<Event> {
        Rules.BASE.step(this, input)
        return events.toList()
    }

    private fun World.resumed() = records.opened(records.save(this)).world.also { it.forgetFingers() }

    private val presses = listOf(
        Input(my = -1.0), Input(my = -1.0, sprint = true), Input(take = 3), Input(drop = true), Input(reload = true), Input(roll = true), Input(mx = 1.0, roll = true),
        Input(climb = true), Input(swap = Slot.SIDE), Input(tie = true), Input(dropPack = DropPack("bandage", 1)), Input(stance = Stance.CROUCH), Input(tap = 5),
        Input(mode = FireMode.SINGLE), Input(blind = true), Input(aad = true),
    ).map { it.copy(holdFire = true) }

    @Test
    fun `Resume · no control that was held over the save does anything after it, and each works again at once`() {
        for (press in presses) {
            // The finger came down as the game stopped, so nothing but the finger is left of it.
            val live = start()
            live.resumeAt(live.moment.copy(lastControls = press))
            live.controls = live.lastControls
            val (never, gone) = listOf(start().resumed(), live.resumed())
            assertEquals(live.moment.random, gone.moment.random)
            val fingers = gone.forgetFingers()
            repeat(40) {
                never.play(nothing)
                gone.play(fingers.input(Input()))
                assertSameWorld(never, gone)
            }
            val (again, first) = listOf(live.resumed(), start().resumed())
            assertEquals(first.play(press), again.play(press), "$press")
            assertSameWorld(first, again)
        }
    }

    /** He is ducked behind a high wall, and a man stands on the other side. */
    private val wall = range().copy(
        cover = listOf(ScenarioCover(CoverKind.HUT_WALL, Shape.Box(29.5, 109.0, 1.0, 0.3), id = 1)), items = emptyList(), foes = listOf(ScenarioFoe(5, FoeKind.BHAARI, Vec2(30.0, 90.0))),
    )

    private fun hidden() = wall.world(seed = 7).also { world ->
        repeat(40) { world.play(Input(aad = true, take = 77, holdFire = true)) }
        assertEquals(Guard.DUCKED, world.soldier.guard)
    }

    /** The player goes on after a new start of the game, or comes back from another app. */
    private fun goneOn(live: World) = listOf(records(scenario = wall).let { it.opened(it.save(live)).world }, live).map { it to it.forgetFingers() }

    @Test
    fun `Resume · a man who hid stays hidden until the player uses a control, and then the cover button works as usual`() {
        val used = listOf(Input(tap = 5), Input(reload = true), Input(my = -1.0), Input(stance = Stance.CROUCH), Input(aad = true))
        for (touch in used) for ((world, fingers) in goneOn(hidden())) {
            val place = world.soldier.pos
            // The camera, the button that goes on and a finger that is lifted all leave the controls as they are.
            for (idle in listOf(Input(), Input(mx = -0.0, my = -0.0), Input(mx = 0.1, my = -0.1))) repeat(30) { world.play(fingers.input(idle)) }
            assertEquals(Guard.DUCKED to place, world.soldier.guard to world.soldier.pos)

            repeat(if (touch.aad) 30 else 1) { world.play(fingers.input(touch)) }
            if (touch.aad) assertEquals(Guard.DUCKED, world.soldier.guard)
            repeat(30) { world.play(fingers.input(Input())) }
            assertNotEquals(Guard.DUCKED, world.soldier.guard, "$touch, let go")
        }
    }

    @Test
    fun `Resume · a man who was told to hold his fire does not shoot until the player allows it`() {
        val open = range().copy(cover = emptyList(), items = emptyList(), foes = listOf(ScenarioFoe(5, FoeKind.BHAARI, Vec2(30.0, 90.0))))
        fun World.shots(ticks: Int, input: () -> Input) = (1..ticks).sumOf { play(input()).count { event -> event is Event.Shot } }
        val live = open.world(seed = 7).also { world -> assertEquals(0, world.shots(40) { Input(holdFire = true) }) }
        for (world in listOf(records(scenario = open).let { it.opened(it.save(live)).world }, live)) {
            val fingers = world.forgetFingers()
            assertEquals(true, fingers.holdFire)
            val place = world.soldier.pos
            assertEquals(0, world.shots(60) { fingers.input(Input()) })
            assertEquals(place, world.soldier.pos)
            assertEquals(0, world.shots(60) { fingers.input(Input(tap = 5)) }, "Another control does not lift it")

            fingers.holdFire = false
            assertNotEquals(0, world.shots(10) { fingers.input(Input()) })
        }
    }

    @Test
    fun `Resume · a man who was not hiding or holding fire does neither by himself`() {
        val world = yard.world(seed = 7).also { it.play(Input(aad = true)) }
        val fingers = world.forgetFingers()
        assertEquals(Input(), world.lastControls)
        assertEquals(Input(), fingers.input(Input()))
    }
}

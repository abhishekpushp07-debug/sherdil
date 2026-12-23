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

/** Every control there is, held over a save. The cover button is the only one that lasts, and only until the first new touch. */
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
        Input(mode = FireMode.SINGLE), Input(blind = true),
    ).map { it.copy(holdFire = true) }

    @Test
    fun `Resume · no control that was held over the save does anything after it, and each works again at once`() {
        for (press in presses) {
            // The finger came down as the game stopped, so nothing but the finger is left of it.
            val live = start()
            live.resumeAt(live.moment.copy(lastControls = press))
            live.controls = live.lastControls
            val (never, held, gone) = listOf(start().resumed(), live.resumed(), live.resumed())
            assertEquals(live.moment.random, gone.moment.random)
            repeat(40) {
                never.play(nothing)
                held.play(held.inputFrom(SessionInput(session = 1, press), session = 2).copy(holdFire = true))
                gone.play(nothing)
                for (world in listOf(held, gone)) assertSameWorld(never, world)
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

    private fun hidden(): World {
        val world = wall.world(seed = 7)
        repeat(40) { world.play(Input(aad = true, take = 77, holdFire = true)) }
        assertEquals(Guard.DUCKED, world.soldier.guard)
        return records(scenario = wall).let { it.opened(it.save(world)).world }.also { it.forgetFingers() }
    }

    @Test
    fun `Resume · a man who hid behind a wall stays hidden until the first new touch of any kind`() {
        val old = SessionInput(session = 1, Input(my = -1.0, take = 77))
        for (before in listOf(null, old)) for (touch in listOf(Input(), Input(tap = 5), Input(reload = true), Input(aad = true))) {
            val world = hidden()
            val place = world.soldier.pos
            assertEquals(Input(aad = true), world.lastControls)
            repeat(60) { world.play(world.inputFrom(before, session = 2)) }
            assertEquals(Guard.DUCKED to place, world.soldier.guard to world.soldier.pos)

            // From now on only the new finger counts, also for the cover button.
            repeat(30) { world.play(world.inputFrom(SessionInput(session = 2, touch), session = 2)) }
            assertEquals(if (touch.aad) Guard.DUCKED else Guard.PEEKING, world.soldier.guard, "$touch")
        }
    }

    @Test
    fun `Resume · a man who was not hiding does not hide by himself`() {
        val world = start().resumed()
        assertEquals(Input(), world.lastControls)
        assertEquals(Input(), world.inputFrom(null, session = 2))
        assertNotEquals(Guard.DUCKED, world.soldier.guard)
    }
}

package app.sherdil.save

import app.sherdil.rules.Deck
import app.sherdil.rules.Up
import app.sherdil.rules.fingerprint
import app.sherdil.rules.Action
import app.sherdil.rules.CLIMB_TICKS
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.RECOVER_TICKS
import app.sherdil.rules.ROLL_TICKS
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.StanceChange
import app.sherdil.rules.Surface
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import app.sherdil.rules.headingOf
import app.sherdil.rules.scenarios.range
import kotlin.math.floor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** A move that was half done when he saved goes on from there. The rules have no stairs, so in some tests the ground itself has steps. */
class MovementTest {
    /** Stairs to the north, with a wooden step every 30 cm. */
    private object Stairs : Terrain {
        override fun height(at: Vec2) = floor((110.0 - at.y) / 0.3) * 0.17
        override fun surface(at: Vec2) = if (at.y < 109.0) Surface.WOOD else Surface.SNOW
    }

    private val onStairs = Records(RULES, { Place(range().copy(cover = emptyList()), Stairs) })

    private fun stairs() = range().copy(cover = emptyList()).world(seed = 7).let {
        World(it.seed, it.size, it.soldier, it.nextId, it.foes, scenarioId = it.scenarioId, terrain = Stairs)
    }

    /** Plays both side by side and compares them after every tick. */
    private fun assertPlayOnAlike(live: World, loaded: World, ticks: Int, input: Input) = repeat(ticks) {
        Rules.BASE.step(live, input)
        Rules.BASE.step(loaded, input)
        assertEquals(live.events, loaded.events)
        assertSameWorld(live, loaded)
    }

    @Test
    fun `Movement · half way up the stairs he stands on the same step and puts his foot down in the same place`() {
        val live = stairs()
        repeat(20) { Rules.BASE.step(live, Input(my = -1.0, holdFire = true)) }
        Rules.BASE.step(live, Input(my = -1.0, stance = Stance.CROUCH, holdFire = true))
        val loaded = onStairs.opened(onStairs.save(live)).world

        assertEquals(StanceChange(Stance.CROUCH, 7), loaded.soldier.change)
        assertTrue(loaded.soldier.stride > 0.1, "He should be in the middle of a stride")
        assertEquals(9 * 0.17, loaded.terrain.height(loaded.soldier.pos))
        assertEquals(Surface.WOOD, loaded.terrain.surface(loaded.soldier.pos))

        assertPlayOnAlike(live, loaded, ticks = 60, Input(my = -1.0, holdFire = true))
        assertEquals(Stance.CROUCH, loaded.soldier.stance)
        assertTrue(loaded.terrain.height(loaded.soldier.pos) > 15 * 0.17)
    }

    @Test
    fun `Movement · a roll and the moment of getting up after it end where they would have`() {
        val live = stairs()
        Rules.BASE.step(live, Input(my = -1.0, roll = true, holdFire = true))
        repeat(4) { Rules.BASE.step(live, Input(holdFire = true)) }
        val rolling = onStairs.opened(onStairs.save(live)).world
        assertEquals(Action.Roll(heading = headingOf(Vec2(0.0, -1.0)), ROLL_TICKS - 5), rolling.soldier.action)
        assertPlayOnAlike(live, rolling, ticks = ROLL_TICKS - 5 + 3, Input(holdFire = true))

        val rising = onStairs.opened(onStairs.save(live)).world
        assertEquals(Action.Recover(RECOVER_TICKS - 3), rising.soldier.action)
        // He asks for the next roll all the time, and may have it only when he is up.
        repeat(20) { assertPlayOnAlike(live, rising, ticks = 1, Input(my = -1.0, roll = it % 2 == 0, holdFire = true)) }
        assertIs<Action.Roll>(rising.soldier.action)
    }

    @Test
    fun `Movement · an exhausted man rests as long after loading as he would have without`() {
        val live = stairs()
        repeat(300) { if (live.soldier.lockTicks == 0) Rules.BASE.step(live, Input(my = -1.0, sprint = true, holdFire = true)) }
        assertNotEquals(0, live.soldier.lockTicks)
        assertPlayOnAlike(live, onStairs.opened(onStairs.save(live)).world, ticks = 60, Input(my = -1.0, sprint = true, holdFire = true))
    }

    /** Sandbags in a low room, on a floor that lies higher than the snow outside. */
    private val room = Scenario(
        id = "room", size = Size(60.0, 60.0), soldier = Vec2(30.0, 29.5),
        cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(26.0, 28.4, 8.0, 0.6), id = 1)),
        zones = listOf(Zone(Shape.Box(20.0, 20.0, 20.0, 20.0), Surface.WOOD, ground = 3.0, ceiling = 2.3)),
        foes = listOf(ScenarioFoe(5, FoeKind.BHAARI, Vec2(30.0, 22.0))),
    )
    private val inRoom = records(scenario = room)
    private val climb = Input(climb = true, holdFire = true)

    private fun climbing() = room.world(seed = 7).also { Rules.BASE.step(it, climb) }

    @Test
    fun `Movement · saved at any moment of a climb he lands on the same spot, and a held button does not climb again`() {
        val live = climbing()
        for (tick in 1 until CLIMB_TICKS) {
            assertEquals(CLIMB_TICKS - tick, assertIs<Action.Climb>(live.soldier.action).ticksLeft)
            val loaded = inRoom.opened(inRoom.save(live)).world
            assertEquals(Surface.WOOD to 2.3, loaded.terrain.surface(loaded.soldier.pos) to loaded.terrain.ceiling(loaded.soldier.pos))
            assertPlayOnAlike(live.copy(), loaded, ticks = CLIMB_TICKS + 20, climb)
            assertEquals(null, loaded.soldier.action)
            assertTrue(loaded.soldier.pos.y < 28.4, "He should be on the other side")
            Rules.BASE.step(live, climb)
        }
    }

    @Test
    fun `Movement · a man who has to turn back in the middle of a climb still goes back after loading`() {
        val live = climbing()
        repeat(10) { Rules.BASE.step(live, climb) }
        live.foes.single().pos = Vec2(30.0, 28.0)
        repeat(3) { Rules.BASE.step(live, Input(holdFire = true)) }
        assertTrue(assertNotNull(assertIs<Action.Climb>(live.soldier.action).way).back)
        val loaded = inRoom.opened(inRoom.save(live)).world
        assertPlayOnAlike(live, loaded, ticks = CLIMB_TICKS, Input(holdFire = true))
        assertTrue(loaded.soldier.pos.y > 29.0, "He should be back where he came from")
    }

    /** A stair from the ground to a floor, 17 treads and the floor as the last step. */
    private val house = Scenario(
        id = "house", size = Size(60.0, 60.0), soldier = Vec2(30.65, 19.6),
        decks = listOf(
            Deck.Stair(Shape.Box(30.0, 20.0, 1.3, 5.1), Up.SOUTH, foot = 0.0, head = 3.0, treads = 17),
            Deck.Floor(Shape.Box(30.0, 25.1, 1.3, 4.0), height = 3.0),
        ),
    )

    @Test
    fun `Movement · saved on any tread he walks on up and down as if nobody had saved`() {
        val records = records(scenario = house)
        val live = house.world(seed = 7)
        val up = Input(my = 0.5, holdFire = true)
        val heights = sortedSetOf<Double>()
        live.waitFor("The upper floor", within = 600, { live.soldier.raised >= 3.0 }) {
            Rules.BASE.step(live, up)
            val loaded = records.opened(records.save(live)).world
            assertEquals(live.fingerprint(), loaded.fingerprint())
            heights += loaded.soldier.raised
            val other = live.copy()
            assertPlayOnAlike(other, loaded, ticks = 10, up)
            assertPlayOnAlike(other, loaded, ticks = 30, Input(my = -0.5, holdFire = true))
        }
        assertTrue(heights.size > 60, "He was saved at ${heights.size} heights")

        val saved = records.save(live)
        val (stair, floor) = house.decks[0] as Deck.Stair to house.decks[1] as Deck.Floor
        val others = listOf(
            listOf(stair, floor.copy(height = 2.9)), listOf(stair, floor.copy(box = floor.box.copy(y = 25.0))),
            listOf(stair.copy(treads = 18), floor), listOf(stair.copy(head = 2.9), floor), listOf(stair.copy(box = stair.box.copy(x = 29.9)), floor),
        )
        for (decks in others) assertIs<Reading.MapChanged>(records(scenario = house.copy(decks = decks)).read(saved), "$decks")
    }
}

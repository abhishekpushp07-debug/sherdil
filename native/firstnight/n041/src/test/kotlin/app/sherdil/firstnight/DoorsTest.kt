package app.sherdil.firstnight

import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.n027.withDirector
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.canSee
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.save.Capture
import app.sherdil.save.Place
import app.sherdil.save.Reading
import app.sherdil.save.Records
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val DOOR = 9L
private const val GUARD = 20L
private val DOORWAY = Vec2(20.0, 20.15)

/** One long wall with a door in the middle. The soldier stands south of it, half a metre from the door, and one guard is on the other side. */
private val WALL = Scenario(
    id = "doors", size = Size(40.0, 40.0), soldier = Vec2(20.0, 20.8),
    cover = listOf(
        ScenarioCover(CoverKind.HUT_WALL, Shape.Box(1.0, 20.0, 18.2, 0.3), 7),
        ScenarioCover(CoverKind.HUT_WALL, Shape.Box(20.8, 20.0, 18.2, 0.3), 8),
        ScenarioCover(CoverKind.HUT_WALL, Shape.Box(19.2, 20.0, 1.6, 0.3), DOOR),
    ),
    foes = listOf(ScenarioFoe(GUARD, FoeKind.PEHREDAR, Vec2(20.0, 10.0))),
)

private val KICK = Input(my = -1.0, holdFire = true)
private val PUSH = Input(my = -1.0, stance = Stance.CROUCH, holdFire = true)

class DoorsTest {
    private val doors = Rules.BASE.withDoors(DOOR)

    /** The guard looks away from the wall. A creeping man already crouches. */
    private fun start(input: Input = KICK) = WALL.world(seed = 3).also {
        it.soldier.stance = input.stance ?: Stance.STAND
        it.foes[0].heading = 0.0
    }

    private fun World.closed() = cover.any { it.id == DOOR }

    /** Everything that happened in so many ticks. */
    private fun World.play(rules: Rules, ticks: Int, input: Input) = buildList {
        repeat(ticks) {
            rules.step(this@play, input)
            addAll(events)
        }
    }

    @Test
    fun `Door · closed it stops him and hides him, and open it does neither`() {
        val shut = start()
        shut.foes[0].heading = PI
        shut.play(Rules.BASE, 60, KICK)
        assertEquals(20.65, shut.soldier.pos.y, 1e-6)
        assertFalse(canSee(shut, shut.foes[0], shut.soldier))

        for ((input, kicked) in listOf(KICK to true, PUSH to false, Input(my = -0.4, holdFire = true) to false)) {
            val world = start(input)
            world.foes[0].heading = PI
            val events = world.play(doors, 60, input)
            assertEquals(listOf(DoorOpened(DOOR, kicked)), events.filterIsInstance<DoorOpened>(), "$input")
            assertEquals(listOf(Event.Noise(world.soldier.id, DOORWAY, if (kicked) 25.0 else 4.0)), events.filterIsInstance<Event.Noise>())
            assertFalse(world.closed())
            assertTrue(world.soldier.pos.y < 19.5, "He is still at ${world.soldier.pos}")
            assertTrue(canSee(world, world.foes[0], world.soldier))
        }
    }

    @Test
    fun `Door · it opens only for someone who pushes into it`() {
        fun opens(at: Vec2, vararg inputs: Input): Boolean {
            val world = start().also { it.soldier.pos = at }
            for (input in inputs) world.play(doors, 30, input.copy(holdFire = true))
            return world.cover.size < WALL.cover.size
        }
        val beside = Vec2(20.0, 20.65)
        assertFalse(opens(beside, Input()), "He only stands there")
        assertFalse(opens(beside, Input(my = 1.0)), "He walks away")
        assertFalse(opens(beside, Input(mx = 1.0, my = -0.3), Input(mx = -1.0, my = -0.3)), "He slides along the wall past it")
        assertFalse(opens(Vec2(15.0, 20.65), Input(my = -1.0)), "He pushes at the wall")
        assertFalse(opens(Vec2(20.0, 25.0), Input()), "He is far away")
        assertTrue(opens(beside, Input(mx = 0.5, my = -0.8)), "He comes a little from the side")
        // A roll keeps him low, so the door is only pushed. The roll itself is as loud as ever.
        val roll = start().play(doors, 5, KICK.copy(roll = true))
        assertEquals(listOf(DoorOpened(DOOR, false)), roll.filterIsInstance<DoorOpened>())
    }

    @Test
    fun `Door · a guard 10 m away misses a quiet push, and a kick brings him to the doorway`() {
        val rules = Rules.BASE.withDirector().withDoors(DOOR)
        val quiet = start(PUSH)
        quiet.play(rules, 3, PUSH)
        assertFalse(quiet.closed())
        quiet.play(rules, 300, Input(stance = Stance.CROUCH, holdFire = true))
        val calm = quiet.foes[0]
        assertEquals(listOf(0.0, null), with(Senses.of(quiet)[calm]) { listOf(aware, heard) })
        assertEquals(Vec2(20.0, 10.0), calm.pos)

        val loud = start()
        loud.play(rules, 3, KICK)
        assertFalse(loud.closed())
        // He steps aside behind the wall, so the guard has only the noise to go by.
        loud.soldier.pos = Vec2(5.0, 30.0)
        val guard = loud.foes[0]
        assertEquals(DOORWAY, Senses.of(loud)[guard].heard?.at)
        var nearest = Double.MAX_VALUE
        repeat(600) {
            rules.step(loud, Input(holdFire = true))
            assertEquals(null, Senses.of(loud)[guard].lastSeen)
            nearest = minOf(nearest, distance(guard.pos, DOORWAY))
        }
        assertTrue(nearest <= 1.5, "He came no nearer than $nearest m, and is ${mindOf(loud, guard).state}")
        assertTrue(mindOf(loud, guard).state !is State.Combat)
    }

    /** The world after it was written to bytes and read again, as after a new start of the game. */
    private fun World.reloaded(): World {
        val records = Records(rules = 1, place = { Place(WALL) })
        val capture = assertIs<Capture>(records.capture(this, attempt = 1, step = 0))
        return assertIs<Reading.Opened>(records.read(records.write(capture))).world
    }

    @Test
    fun `Door · a copy and a loaded save keep it as it was, and a closed one still opens`() {
        for (again in listOf(World::copy) + listOf<World.() -> World> { reloaded() }) {
            val shut = start().also { it.play(doors, 1, Input(holdFire = true)) }
            val later = shut.again()
            assertTrue(later.closed())
            assertEquals(1, later.play(doors, 5, KICK).filterIsInstance<DoorOpened>().size)
            assertTrue(shut.closed(), "The first world opened with the other")

            val open = later.again()
            assertFalse(open.closed())
            assertEquals(emptyList(), open.play(doors, 5, KICK).filterIsInstance<DoorOpened>())
            shut.play(doors, 10, KICK)
            assertEquals(shut.fingerprint(), open.fingerprint())
        }
    }

    @Test
    fun `Door · running along the wall leaves it shut until he turns more than 45 degrees into it`() {
        fun opens(degrees: Double): Boolean {
            val world = start().also { it.soldier.pos = Vec2(19.4, 20.65) }
            val into = Math.toRadians(degrees)
            world.play(doors, 15, Input(mx = cos(into), my = -sin(into), holdFire = true))
            return !world.closed()
        }
        assertEquals(listOf(false, false, true, true), listOf(0.0, 40.0, 50.0, 90.0).map(::opens))
    }

    @Test
    fun `Door · a man who has fallen opens nothing`() {
        val world = start().also { it.soldier.hp = 0.0 }
        assertTrue(world.play(doors, 30, KICK).none { it is DoorOpened })
        assertTrue(world.closed())
    }
}

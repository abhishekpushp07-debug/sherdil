package app.sherdil.firstnight

import app.sherdil.firstnight.Yard.play
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Item
import app.sherdil.rules.Routine
import app.sherdil.rules.Rule
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.Stick
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.contains
import app.sherdil.rules.plus
import com.google.gson.JsonParser
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ObjectivesTest {
    private fun chain(length: Int) = List(length) { Step.Planned("step$it", StepKind.KILL) }

    @Test
    fun `Objectives · chain takes 3 to 6 steps`() {
        for (length in 0..8) {
            val expected = if (length in 3..6) emptyList() else listOf("A mission has 3 to 6 steps, not $length")
            assertEquals(expected, Mission(Yard.SCENARIO, chain(length)).problems())
        }
        assertEquals(emptyList(), Yard.mission.problems())
    }

    @Test
    fun `Objectives · a step is one of 12 kinds`() {
        assertEquals(12, StepKind.entries.size)
        assertEquals("Unknown step kind dance", assertFailsWith<IllegalArgumentException> { StepKind.of("dance") }.message)
        val authored = JsonParser.parseString(File(System.getProperty("repo"), "design2/missions.json").readText()).asJsonArray
        val used = authored.flatMap { it.asJsonObject["steps"].asJsonArray }.map { StepKind.of(it.asJsonArray[0].asString) }
        assertEquals(StepKind.entries.toSet(), used.toSet())
    }

    @Test
    fun `Objectives · a mistake in a chain is named`() {
        fun problems(step: Step) = Mission(Yard.SCENARIO, Yard.STEPS.map { if (it.kind == step.kind) step else it }).problems()
        assertContains(problems(Step.Mark("mark", Yard.RADIO, Yard.FIRE_AT)), "Duplicate id 3")
        assertContains(problems(Step.Mark("reach", Yard.FIRE, Yard.FIRE_AT)), "Step reach is there twice")
        assertContains(problems(Step.Reach("reach", Vec2(-1.0, 50.0))), "Step reach is outside the map")
        assertContains(problems(Step.Collect("collect", Yard.RADIO, scout = 99)), "Nobody has the scout's id 99")
        assertContains(problems(Step.Plant("plant", emptyList(), 60)), "Step plant has no spots")
    }

    @Test
    fun `Objectives · he arrives within 3 m of the marker`() {
        fun arrival(metres: Double) = Yard.world { soldier.pos = Yard.MARKER + Vec2(-metres, 0.0) }.apply { play() }
        assertEquals("reach", Night.of(arrival(3.1)).step?.id)
        val there = arrival(3.0)
        assertEquals("plant", Night.of(there).step?.id)
        assertEquals(1, there.events.count { it == NightEvent.StepDone("reach") })
        there.play(20, Input(mx = -1.0))
        there.play(40, Input(mx = 1.0))
        assertEquals(0, Night.of(there).arrived, "Coming back does not start the minute again")
    }

    /** The post is safe, and the scout stands where he will leave the radio. */
    private fun safe(change: World.(Night) -> Unit = {}) = Yard.world {
        it.arrived = 0
        it.pressure = 0
        it.postHeld = true
        foes += Foe(Yard.SCOUT, FoeKind.BANDOOKCHI, Vec2(20.0, 20.0), hp = 100.0, Routine.Stand)
        soldier.pos = Vec2(22.0, 20.0)
        change(it)
    }

    private val take = Input(take = Yard.RADIO, holdFire = true)

    @Test
    fun `Objectives · only the scout's radio counts, and he takes it by letting go beside it`() {
        val decoy = safe { items += Item(900, "radio", soldier.pos, 1) }
        decoy.play(input = Input(take = 900))
        decoy.play()
        assertEquals("collect", Night.of(decoy).step?.id)

        val near = safe()
        near.play(5, take)
        assertFalse(Night.of(near).radioHeld)
        near.play()
        assertEquals("mark", Night.of(near).step?.id)

        val far = safe { soldier.pos = Vec2(22.01, 20.0) }
        far.play(5, take)
        far.play()
        assertEquals("collect", Night.of(far).step?.id)

        val leaving = safe()
        leaving.play(5, take)
        leaving.play(5, take.copy(mx = 1.0))
        leaving.play()
        assertEquals("collect", Night.of(leaving).step?.id, "He walked away before he let go")
    }

    @Test
    fun `Objectives · the radio stays where the scout fell and only shows a clue before the post is safe`() {
        val world = safe {
            it.postHeld = false
            foes[0].hp = 0.0
        }
        world.play()
        world.foes.clear()
        world.play(1, take)
        assertContains(world.events, NightEvent.ClueSeen)
        world.play(1, take)
        assertFalse(NightEvent.ClueSeen in world.events, "He notices it once")
        world.play()
        val night = Night.of(world)
        assertEquals("defend", night.step?.id)
        assertEquals(Vec2(20.0, 20.0), night.radioAt)
    }

    /** Only the fire is left to light, and he stands beside it on the roof. */
    private fun roof(change: World.(Night) -> Unit = {}) = safe {
        foes.clear()
        it.radioHeld = true
        it.floor = Floor.ROOF
        soldier.pos = Yard.FIRE_AT
        change(it)
    }

    private val light = Input(take = Yard.FIRE)

    @Test
    fun `Objectives · the fire needs 90 still ticks within 2 m`() {
        val world = roof { soldier.pos = Yard.FIRE_AT + Vec2(0.0, 2.0) }
        world.play(89, light)
        assertEquals(Status.PLAYING, world.status)
        world.play(1, light)
        assertEquals(Status.WON, world.status)
        assertEquals(listOf<Event>(NightEvent.StepDone("mark")), world.events)
        val far = roof { soldier.pos = Yard.FIRE_AT + Vec2(0.0, 2.01) }
        far.play(200, light)
        assertEquals(0, Night.of(far).heldTicks)
    }

    @Test
    fun `Objectives · a push, a step, a hit, a wound or a release puts the fire back to the start`() {
        val hit = Rule { it.events += Event.Hit(10, Weapon.AK, it.soldier.id, it.soldier.pos, 5.0) }
        val wound = Rule { it.soldier.hp -= 1.0 }
        val shove = Rule { it.soldier.velocity = Vec2(0.0, 1.0) }
        val disturbances = mapOf<String, (World) -> Unit>(
            "push" to { it.play(1, light.copy(mx = Stick.WALK)) },
            "release" to { it.play(1) },
            "hit" to { Rules.BASE.with(Stage.DAMAGE, hit).withMission().step(it, light) },
            "wound" to { Rules.BASE.with(Stage.DAMAGE, wound).withMission().step(it, light) },
            "shove" to { Rules.BASE.with(Stage.DAMAGE, shove).withMission().step(it, light) },
        )
        for ((name, disturb) in disturbances) {
            val world = roof()
            world.play(89, light)
            disturb(world)
            assertEquals(0, Night.of(world).heldTicks, name)
            world.play(89, light)
            assertEquals(Status.PLAYING, world.status, name)
            world.play(1, light)
            assertEquals(Status.WON, world.status, name)
        }
        val low = roof()
        low.play(50, light)
        low.play(40, light.copy(stance = Stance.CROUCH))
        assertEquals(Status.WON, low.status, "Crouching does not disturb him")
    }

    @Test
    fun `Objectives · a fatal hit on the last tick of the hold is a loss`() {
        val world = roof()
        world.play(89, light)
        Rules.BASE.with(Stage.DAMAGE) { it.soldier.hp = 0.0 }.withMission().step(world, light)
        assertEquals(Status.LOST, world.status)
        assertEquals(listOf<Event>(Event.Lost), world.events)
    }

    @Test
    fun `Objectives · below the fire he cannot light it`() {
        val world = roof { it.floor = Floor.ROOM }
        world.play(200, light)
        assertEquals(Status.PLAYING, world.status)
    }

    @Test
    fun `Objectives · the stair is the only way on and off the roof`() {
        fun walk(from: Vec2, start: Floor, vararg legs: Input): Pair<Floor, Vec2> {
            val world = roof {
                soldier.pos = from
                it.floor = start
            }
            for (leg in legs) world.play(60, leg)
            return Night.of(world).floor to world.soldier.pos
        }
        val east = Input(mx = 1.0)
        val west = Input(mx = -1.0)
        val south = Input(my = 1.0)
        val stair = Vec2(56.0, 49.7)
        val door = Vec2(50.0, 56.0)
        assertEquals(Floor.ROOF, walk(stair, Floor.OUTSIDE, west).first)
        assertEquals(Floor.OUTSIDE, walk(stair, Floor.OUTSIDE, west, east).first)
        assertEquals(Floor.ROOM, walk(door, Floor.OUTSIDE, Input(my = -1.0)).first)
        assertEquals(Floor.OUTSIDE, walk(door, Floor.OUTSIDE, Input(my = -1.0), south).first)

        val (roof, edge) = walk(Vec2(50.0, 50.0), Floor.ROOF, south, south)
        assertEquals(Floor.ROOF, roof)
        assertTrue(edge in Yard.HUT.floor, "He stopped at the edge above the door, at $edge")
        val (room, wall) = walk(Vec2(50.0, 49.7), Floor.ROOM, east, east)
        assertEquals(Floor.ROOM, room)
        assertTrue(wall in Yard.HUT.floor, "The stair does not open into the room, at $wall")
    }

    /** The minute has begun, he carries both devices and he stands at the first spot. */
    private fun preparing(change: World.(Night) -> Unit = {}) = Yard.world {
        it.arrived = 0
        Kit.of(this).add(DEVICE, 2)
        soldier.pos = Yard.SPOTS[0].at
        change(it)
    }

    private fun place(spot: Int) = Input(take = Yard.SPOTS[spot].id)

    @Test
    fun `Objectives · plant needs both spots`() {
        val world = preparing()
        world.play(59, place(0))
        assertEquals(2, Kit.of(world)[DEVICE])
        world.play(1, place(0))
        assertEquals(1, Kit.of(world)[DEVICE])
        assertEquals(listOf<Event>(NightEvent.DevicePlaced(1)), world.events)
        world.play(200, place(0))
        assertEquals(1, Kit.of(world)[DEVICE], "A filled spot takes no second device")
        assertEquals("plant", Night.of(world).step?.id)

        world.soldier.pos = Yard.SPOTS[1].at
        world.play(60, place(1))
        assertEquals("defend", Night.of(world).step?.id)
        assertEquals(world.tick - 1, Night.of(world).pressure)
        assertEquals(0, Kit.of(world)[DEVICE])
    }

    @Test
    fun `Objectives · a spot needs a device and a man within 2 m of it`() {
        val empty = preparing { repeat(2) { Kit.of(this).use(DEVICE) } }
        empty.play(100, place(0))
        val far = preparing { soldier.pos += Vec2(-2.01, 0.0) }
        far.play(100, place(0))
        val early = preparing { it.arrived = null }
        early.play(100, place(0))
        for (world in listOf(empty, far, early)) assertEquals(SpotState.EMPTY, Night.of(world).spots[0])
    }

    @Test
    fun `Objectives · the minute ends once and leaves the open spots usable`() {
        val world = preparing()
        world.play(1800)
        assertEquals("plant", Night.of(world).step?.id)
        world.play()
        assertEquals("defend", Night.of(world).step?.id)
        assertEquals(1800, Night.of(world).pressure)
        world.play(60, place(0))
        world.soldier.pos = Yard.SPOTS[1].at
        world.play(60, place(1))
        assertTrue(Night.of(world).ready)
        assertEquals(1800, Night.of(world).pressure)
    }

    @Test
    fun `Objectives · a last placement on the final tick starts one attack`() {
        val world = preparing {
            it.spots[1] = SpotState.ARMED
        }
        world.play(1741)
        world.play(60, place(0))
        assertEquals(listOf<Event>(NightEvent.DevicePlaced(1), NightEvent.StepDone("plant")), world.events)
        assertEquals(1800, Night.of(world).pressure)
        assertTrue(Night.of(world).ready)
    }

    /** One armed device that looks south, with the soldier far away and one man at this place in front of it. */
    private fun ambush(ahead: Double, side: Double = 0.0, change: World.(Foe) -> Unit = {}) = preparing {
        it.spots[0] = SpotState.ARMED
        soldier.pos = Vec2(5.0, 5.0)
        val foe = Foe(10, FoeKind.BANDOOKCHI, Yard.SPOTS[0].at + Vec2(side, ahead), hp = 100.0, Routine.Stand)
        foes += foe
        change(foe)
    }

    @Test
    fun `Objectives · an armed device fires once at an armed man in front of it`() {
        val world = ambush(11.9)
        val second = Foe(11, FoeKind.BHAARI, Vec2(41.0, 65.0), hp = 420.0, Routine.Stand)
        world.foes += second
        world.play(1, Input(holdFire = true))
        assertContains(world.events, NightEvent.DeviceFired(1, listOf(10, 11)))
        assertContains(world.events, Event.Noise(1, Yard.SPOTS[0].at, 150.0))
        assertEquals(listOf(0.0, 220.0), world.foes.map { it.hp })
        world.play(5, Input(holdFire = true))
        assertEquals(220.0, second.hp, "It has only one charge")
        assertEquals(SpotState.SPENT, Night.of(world).spots[0])
    }

    @Test
    fun `Objectives · a device spares everyone it should not harm`() {
        val spared = mapOf(
            "too far" to ambush(12.1),
            "behind it" to ambush(-3.0),
            "beside its cone" to ambush(5.0, side = 3.0),
            "surrendered" to ambush(5.0) { it.surrendered = true },
            "behind a wall" to ambush(6.0) { addCover(CoverKind.HUT_WALL, Shape.Box(39.0, 63.0, 2.0, 0.3)) },
            "the soldier" to ambush(5.0) { foes.clear(); soldier.pos = it.pos },
        )
        for ((name, world) in spared) {
            val health = world.soldier.hp to world.foes.map { it.hp }
            world.play(3, Input(holdFire = true))
            assertEquals(SpotState.ARMED, Night.of(world).spots[0], name)
            assertEquals(health, world.soldier.hp to world.foes.map { it.hp }, name)
        }
    }
}

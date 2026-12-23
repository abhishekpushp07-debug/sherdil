package app.sherdil.firstnight

import app.sherdil.ai.minds.mindOf
import app.sherdil.firstnight.Yard.play
import app.sherdil.rules.Cause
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
import app.sherdil.rules.addToBag
import app.sherdil.rules.contains
import app.sherdil.rules.distance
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
        val authored = JsonParser.parseString(File(System.getProperty("repo"), "design2/missions.json").readText()).asJsonArray
        val used = authored.flatMap { it.asJsonObject["steps"].asJsonArray }.map { it.asJsonArray[0].asString }
        assertEquals(StepKind.entries.map { it.id }.toSet(), used.toSet())
    }

    @Test
    fun `Objectives · a mistake in a chain is named`() {
        fun problems(step: Step) = Mission(Yard.SCENARIO, Yard.STEPS.map { if (it.kind == step.kind) step else it }).problems()
        assertContains(problems(Step.Mark("mark", Yard.RADIO, Yard.FIRE_AT)), "Duplicate id 3")
        assertContains(problems(Step.Mark("mark", 1, Yard.FIRE_AT)), "Duplicate id 1")
        assertContains(problems(Step.Mark("mark", 999, Yard.FIRE_AT)), "Marker 999 is not below the highest placed id")
        assertContains(problems(Step.Mark("mark", 0, Yard.FIRE_AT)), "Marker 0 is not below the highest placed id")
        assertContains(problems(Step.Mark("mark", Yard.FIRE, Vec2(50.0, 101.0))), "Marker 4 is outside the map")
        assertContains(problems(Step.Mark("reach", Yard.FIRE, Yard.FIRE_AT)), "Step reach is there twice")
        assertContains(problems(Step.Reach("reach", Vec2(-1.0, 50.0))), "Step reach is outside the map")
        assertContains(problems(Step.Collect("collect", Yard.RADIO, scout = 99)), "Nobody has the scout's id 99")
        assertContains(problems(Step.Plant("plant", emptyList(), 60)), "Step plant has no spots")
        val defend = Yard.STEPS[2] as Step.Defend
        assertContains(problems(defend.copy(trench = Shape.Box(95.0, 50.0, 6.0, 2.0))), "The trench of step defend is outside the map")
        assertContains(problems(defend.copy(fence = 99)), "Step defend has no fence 99")
        val nobody = listOf(Yard.PROBES[0].copy(men = emptyList()))
        assertContains(problems(defend.copy(probes = nobody)), "Step defend has a group with no men")
    }

    @Test
    fun `Objectives · later men, markers and the radio keep their ids and are not in the world yet`() {
        val world = Yard.world()
        assertEquals(emptyList(), world.foes)
        assertEquals(emptyList(), world.items)
        val authored = Yard.mission.roster.map { it.id } + Yard.SPOTS.map { it.id } + Yard.RADIO + Yard.FIRE + Yard.SCENARIO.cover.mapNotNull { it.id }
        assertTrue(world.addItem("bandage", Vec2(1.0, 1.0)) > authored.max())
        assertEquals(null, world.problem())
    }

    @Test
    fun `Objectives · a step without rules is refused with a reason`() {
        val vague = assertFailsWith<IllegalArgumentException> { Step.Planned("go", StepKind.REACH) }
        assertEquals("Step go of kind reach needs its own places and times", vague.message)
        val later = assertFailsWith<IllegalArgumentException> { Mission(Yard.SCENARIO, chain(5)).start(1) }
        assertEquals("Only a chain of reach, plant, defend, collect, mark can be played", later.message)
    }

    @Test
    fun `Objectives · he arrives within 3 m of the marker`() {
        fun arrival(metres: Double) = Yard.world { soldier.pos = Yard.MARKER + Vec2(-metres, 0.0) }.apply { play() }
        assertEquals("reach", Night.of(arrival(3.1)).step?.id)
        val there = arrival(3.0)
        assertEquals("plant", Night.of(there).step?.id)
        assertEquals(1, there.events.count { it == NightEvent.StepDone("reach") })
        repeat(2) {
            there.play(20, Input(mx = -1.0))
            assertTrue(distance(there.soldier.pos, Yard.MARKER) > 3.0)
            there.play(20, Input(mx = 1.0))
            assertTrue(distance(there.soldier.pos, Yard.MARKER) <= 3.0)
            assertEquals(0, Night.of(there).arrived, "Coming back does not start the minute again")
        }
        there.play(1719)
        assertEquals("plant", Night.of(there).step?.id)
        there.play()
        assertEquals("defend", Night.of(there).step?.id, "The minute went on while he was away")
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

        val sliding = safe()
        sliding.play(1, Input(take = 900))
        sliding.play(5, take)
        sliding.play()
        assertEquals("collect", Night.of(sliding).step?.id, "The finger was already down for something else")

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
        soldier.raised = ROOF_METRES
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
        assertEquals(Status.PLAYING, far.status)
    }

    @Test
    fun `Objectives · a push, a step, a hit, a wound or a release puts the fire back to the start`() {
        val hit = Rule { it.events += Event.Hit(10, it.soldier.id, it.soldier.pos, 5.0, Cause.BULLET, from = it.soldier.pos, Weapon.AK, gun = null, head = false) }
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
        assertEquals(listOf<Event>(Event.Lost(world.death)), world.events)
    }

    @Test
    fun `Objectives · below the fire he cannot light it`() {
        val world = roof { soldier.raised = 0.0 }
        world.play(200, light)
        assertEquals(Status.PLAYING, world.status)
    }

    @Test
    fun `Objectives · the stair is the only way on and off the roof`() {
        fun walk(from: Vec2, raised: Double, vararg legs: Input): Pair<Floor, Vec2> {
            val world = roof {
                soldier.pos = from
                soldier.raised = raised
            }
            for (leg in legs) world.play(150, leg)
            return Night.of(world).floor to world.soldier.pos
        }
        val east = Input(mx = 1.0)
        val west = Input(mx = -1.0)
        val south = Input(my = 1.0)
        val north = Input(my = -1.0)
        val stair = Yard.HUT.foot
        val door = Vec2(50.0, 56.0)
        val (up, onRoof) = walk(stair, 0.0, south, west)
        assertEquals(Floor.ROOF, up)
        assertTrue(onRoof in Yard.HUT.floor)
        assertEquals(Floor.OUTSIDE, walk(stair, 0.0, south, west, east, north, north).first)
        assertEquals(Floor.ROOM, walk(door, 0.0, north).first)
        assertEquals(Floor.OUTSIDE, walk(door, 0.0, north, south).first)

        val (roof, edge) = walk(Vec2(50.0, 50.0), ROOF_METRES, south, south)
        assertEquals(Floor.ROOF, roof)
        assertTrue(edge in Yard.HUT.walls, "He stopped at the edge above the door, at $edge")
        val (outside, beside) = walk(Vec2(56.0, 49.7), 0.0, west, west)
        assertEquals(Floor.OUTSIDE, outside)
        assertTrue(beside.x > 54.3, "Nobody walks under the landing, and he is at $beside")
        val (room, wall) = walk(Vec2(50.0, 49.7), 0.0, east, east)
        assertEquals(Floor.ROOM, room)
        assertTrue(wall in Yard.HUT.floor, "The stair does not open into the room, at $wall")
    }

    /** The minute has begun, he carries both devices and he stands at the first spot. */
    private fun preparing(change: World.(Night) -> Unit = {}) = Yard.world {
        it.arrived = 0
        addToBag(soldier, DEVICE, 2)
        soldier.pos = Yard.SPOTS[0].at
        change(it)
    }

    private fun place(spot: Int) = Input(take = Yard.SPOTS[spot].id)

    @Test
    fun `Objectives · plant needs both spots`() {
        val world = preparing()
        world.play(59, place(0))
        assertEquals(2, world.soldier.devices)
        world.play(1, place(0))
        assertEquals(1, world.soldier.devices)
        assertEquals(listOf<Event>(NightEvent.DevicePlaced(1)), world.events)
        world.play(200, place(0))
        assertEquals(1, world.soldier.devices, "A filled spot takes no second device")
        assertEquals("plant", Night.of(world).step?.id)

        world.soldier.pos = Yard.SPOTS[1].at
        world.play(60, place(1))
        assertEquals("defend", Night.of(world).step?.id)
        assertEquals(world.tick - 1, Night.of(world).pressure)
        assertEquals(0, world.soldier.devices)
    }

    @Test
    fun `Objectives · a spot needs a device and a man within 2 m of it`() {
        val empty = preparing { soldier.bag.clear() }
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
            it.spotStates[1] = SpotState.ARMED
        }
        world.play(1741)
        world.play(60, place(0))
        assertEquals(listOf<Event>(NightEvent.DevicePlaced(1), NightEvent.FlareUp, NightEvent.StepDone("plant")), world.events)
        assertEquals(1800, Night.of(world).pressure)
        assertTrue(Night.of(world).ready)
    }

    /** One armed device that looks south, with the soldier far away and one man at this place in front of it. */
    private fun ambush(ahead: Double, side: Double = 0.0, change: World.(Foe) -> Unit = {}) = preparing {
        it.spotStates[0] = SpotState.ARMED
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
        assertContains(world.events, NightEvent.DeviceFired(1))
        assertContains(world.events, Event.Noise(1, Yard.SPOTS[0].at, 150.0))
        assertEquals(listOf(0.0, 330.0), world.foes.map { it.hp }, "Their jackets take a share")
        val kill = world.events.filterIsInstance<Event.Kill>().single()
        assertEquals(listOf(10L, world.soldier.id, null), listOf(kill.target, kill.who, kill.weapon))
        world.play(5, Input(holdFire = true))
        assertEquals(330.0, second.hp, "It has only one charge")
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

    /** The attack begins with this tick. He is in the hut, where he sees none of the entries, and both devices are spent. */
    private fun attacked(change: World.(Night) -> Unit = {}) = Yard.world {
        it.arrived = 0
        it.pressure = 0
        it.spotStates.fill(SpotState.SPENT)
        it.floor = Floor.ROOM
        soldier.pos = Vec2(48.0, 48.0)
        change(it)
    }

    private val quiet = Input(holdFire = true)

    @Test
    fun `Objectives · hut burns, three probes`() {
        val world = attacked()
        val night = Night.of(world)
        val entered = mutableMapOf<Long, Long>()
        val advanced = mutableMapOf<Long, Long>()
        repeat(6301) {
            assertEquals("defend", night.step?.id)
            world.play(1, quiet)
            for (event in world.events) if (event is NightEvent.Entered) entered[event.foe] = world.tick - 1
            for (probe in Yard.PROBES) for (man in probe.men) if (night.orders[man.id] == probe.goal) advanced.putIfAbsent(man.id, world.tick - 1)
        }
        assertEquals(mapOf(10L to 0L, 12L to 0L, 11L to 2100L), entered)
        assertEquals(mapOf(10L to 0L, 11L to 2100L, 12L to 4200L), advanced)
        assertEquals("collect", night.step?.id)
        assertEquals(100.0, night.hutHealth)

        val burning = attacked()
        burning.play(1, quiet)
        burning.foe(10)!!.pos = Vec2(50.0, 57.0)
        burning.play(749, quiet)
        assertEquals(Status.PLAYING, burning.status)
        burning.play(1, quiet)
        assertEquals(Status.LOST, burning.status)
        assertContains(burning.events, NightEvent.HutBurnt)
        assertFalse(burning.events.any { it is Event.Lost }, "The soldier still stands")
    }

    @Test
    fun `Objectives · only armed men beside the hut burn it, and only during the attack`() {
        fun health(place: Vec2, change: World.(Night) -> Unit = {}): Double {
            val world = attacked { for (probe in Yard.PROBES) for (man in probe.men) it.givenOrders[man.id] = man.pos }
            world.foes += Foe(10, FoeKind.BANDOOKCHI, place, hp = 100.0, Routine.Stand)
            world.foes += Foe(11, FoeKind.BANDOOKCHI, place, hp = 100.0, Routine.Stand)
            world.change(Night.of(world))
            world.play(30, quiet)
            return Night.of(world).hutHealth
        }
        val beside = Vec2(43.0, 50.0)
        assertEquals(92.0, health(beside), "Two men cost it 8 a second")
        assertEquals(100.0, health(Vec2(42.99, 50.0)))
        assertEquals(100.0, health(beside) { foes.forEach { it.surrendered = true } })
        assertEquals(100.0, health(beside) { foes.forEach { it.hp = 0.0 } })
        assertEquals(100.0, health(beside) { it.pressure = null; it.spotStates.fill(SpotState.EMPTY) })
        assertEquals(100.0, health(beside) { it.postHeld = true })
    }

    @Test
    fun `Objectives · the hut is lost even when the clock runs out on the same tick`() {
        val world = attacked()
        world.play(6300, quiet)
        world.foe(10)!!.pos = Vec2(50.0, 57.0)
        Night.of(world).hutLoss = 749
        world.play(1, quiet)
        assertEquals(Status.LOST, world.status)
        assertEquals("defend", Night.of(world).step?.id)
    }

    @Test
    fun `Objectives · with a spot still open the post is safe at zero when nobody attacks any more`() {
        val ends = mapOf<String, World.() -> Unit>(
            "He fell" to { foe(10)!!.hp = 0.0 },
            "He gave up" to { foe(10)!!.surrendered = true },
            "He runs away" to { mindOf(this, foe(10)!!).out = true },
        )
        for ((name, end) in ends) {
            val world = attacked { it.spotStates[0] = SpotState.EMPTY }
            world.play(6300, quiet)
            for (id in listOf(11L, 12L)) world.foe(id)!!.hp = 0.0
            var calls = 0
            repeat(100) {
                world.play(1, quiet)
                calls += world.events.count { it == NightEvent.MarkOpen }
            }
            assertEquals("defend", Night.of(world).step?.id, name)
            assertEquals(1, calls, "Once, on the tick the clock stands at zero")
            end(world)
            world.play(1, quiet)
            assertEquals("collect", Night.of(world).step?.id, name)
        }
    }

    @Test
    fun `Objectives · nobody calls for the mark when both spots are filled or nobody is left at zero`() {
        val ready = attacked()
        val alone = attacked { it.spotStates[0] = SpotState.EMPTY }
        for (world in listOf(ready, alone)) {
            world.play(6300, quiet)
            if (world === alone) for (foe in world.foes) foe.hp = 0.0
            world.play(1, quiet)
            assertFalse(NightEvent.MarkOpen in world.events)
            assertEquals("collect", Night.of(world).step?.id)
        }
    }

    @Test
    fun `Objectives · with a spot still open the clock waits at zero`() {
        val world = attacked {
            it.spotStates[0] = SpotState.EMPTY
            addToBag(soldier, DEVICE, 1)
        }
        world.play(6400, quiet)
        assertEquals("defend", Night.of(world).step?.id)
        world.foe(10)!!.pos = Vec2(50.0, 57.0)
        world.soldier.pos = Yard.SPOTS[0].at
        world.play(60, quiet.copy(take = Yard.SPOTS[0].id))
        assertEquals("collect", Night.of(world).step?.id)
        assertTrue(Night.of(world).hutHealth < 100.0, "The hut is in danger while the clock waits")
    }

    @Test
    fun `Objectives · nobody appears near the soldier or in front of his eyes`() {
        fun enters(place: Vec2, change: World.() -> Unit = {}) = attacked { soldier.pos = place; it.floor = Floor.OUTSIDE; change() }
            .also { it.play(1, quiet) }.foe(10) != null
        assertFalse(enters(Vec2(50.0, 74.01)), "Within 25 m")
        assertFalse(enters(Vec2(20.0, 60.0)), "In clear sight")
        val wall = Shape.Box(40.0, 96.0, 20.0, 1.0)
        assertTrue(enters(Vec2(50.0, 74.0)) { addCover(CoverKind.BRICK_WALL, wall) })
        assertFalse(enters(Vec2(50.0, 74.01)) { addCover(CoverKind.BRICK_WALL, wall) }, "Within 25 m behind a wall")
    }

    @Test
    fun `Objectives · a watched group comes another way after 10 s, and the west group not before it advances`() {
        fun arrivals(place: Vec2, ticks: Int): Map<Long, Pair<Long, Vec2>> {
            val world = attacked { it.floor = Floor.OUTSIDE; soldier.pos = place }
            val men = mutableMapOf<Long, Pair<Long, Vec2>>()
            repeat(ticks) {
                world.play(1, quiet)
                for (event in world.events) if (event is NightEvent.Entered) men[event.foe] = world.tick - 1 to world.foe(event.foe)!!.pos
                world.foes.clear() // They have walked on.
            }
            return men
        }
        // The hut hides the west entry from here, but not the south one.
        assertEquals(300L to Vec2(1.0, 50.0), arrivals(Vec2(70.0, 50.0), 400)[10])
        // From here he sees only the west entry.
        val west = arrivals(Vec2(47.5, 46.5), 4300)
        assertEquals(4200L to Vec2(50.0, 99.0), west[Yard.SCOUT])
    }

    @Test
    fun `Objectives · a man who falls early never comes back, and nobody comes after the post is safe`() {
        val world = attacked()
        world.play(1, quiet)
        world.foes.clear()
        world.play(1000, quiet)
        assertEquals(emptyList(), world.foes)
        Night.of(world).postHeld = true
        world.play(2000, quiet)
        assertEquals(emptyList(), world.foes)
        assertEquals(Vec2(1.0, 50.0), Night.of(world).radioAt, "The radio is never lost")
    }
}

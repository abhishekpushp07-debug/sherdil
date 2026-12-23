package app.sherdil.ai.pressure

import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Tell
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Deck
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Up
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.gap
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.shootAt
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A hut with a room, a roof 3 metres up and a stair along its east wall. The door is in the west. */
class RoofTest {
    private val stair = Deck.Stair(Shape.Box(87.0, 92.3, 1.3, 5.1), Up.SOUTH, foot = 0.0, head = 3.0, treads = 17)
    private val landing = Deck.Floor(Shape.Box(87.0, 97.4, 1.3, 1.3), height = 3.0, solid = true)
    private val roof = Deck.Floor(Shape.Box(81.0, 93.0, 6.0, 6.0), height = 3.0)
    private val walls = listOf(
        Shape.Box(81.0, 93.0, 6.0, 0.3), Shape.Box(81.0, 98.7, 6.0, 0.3), Shape.Box(81.0, 93.3, 0.3, 2.1), Shape.Box(81.0, 96.9, 0.3, 1.8),
        Shape.Box(86.7, 93.3, 0.3, 4.1),
    )
    private val hut = Scenario(
        "hut", Size(100.0, 110.0), Vec2(70.0, 80.0), cover = walls.map { ScenarioCover(CoverKind.BRICK_WALL, it) }, decks = listOf(stair, landing, roof),
    )
    private val rules = Rules.BASE.withPressure()
    private val still = Input(holdFire = true)
    private val middle = Vec2(84.0, 96.0)
    private val step = Vec2(87.65, 95.0)
    private val yard = Vec2(60.0, 96.0)
    private val behind = Vec2(95.0, 96.0)

    private fun world(at: Vec2, raised: Double, seed: Long = 1) = hut.world(seed).also { it.put(at, raised) }

    private fun World.put(at: Vec2, raised: Double) {
        soldier.pos = at
        soldier.raised = raised
    }

    private fun World.play(ticks: Int, input: Input = still): List<Event> = (1..ticks).flatMap {
        rules.step(this, input)
        events.toList()
    }

    private fun World.thrower(at: Vec2, raised: Double = 0.0) = man(at.x, at.y, FoeKind.GOLABAAZ).also {
        it.heading = headingOf(middle - at)
        it.raised = raised
    }

    /** Waits until the arm of the only foe goes back. */
    private fun World.windUp(): Boolean = (tick..600).any { play(1).any { it is Tell && it.act == Act.THROW } }

    /** The soldier shows himself here for a second and is somewhere else after that. */
    private fun shown(at: Vec2, raised: Double, then: Vec2, thenRaised: Double, thrower: Vec2 = yard, seed: Long = 1) = world(at, raised, seed).also {
        it.soldier.hp = 1e9
        it.thrower(thrower)
        it.play(30)
        it.put(then, thenRaised)
    }

    /** Plays until the grenade has burst, and gives that and whether it hurt the soldier. */
    private fun World.burst(input: (World) -> Input = { still }): Pair<Exploded, Boolean> {
        val events = (1..150).flatMap { play(1, input(this)) }
        val burst = events.filterIsInstance<Exploded>().single()
        assertTrue(Event.Noise(burst.by, burst.at, 150.0, burst.raised) in events)
        return burst to events.any { it is Event.Hit && it.cause == Cause.BLAST && it.target == soldier.id }
    }

    @Test
    fun `Roof · a grenade for a man seen on the roof bursts up there and not in the room below`() {
        var onRoof = 0
        val landings = mutableSetOf<Vec2>()
        for (seed in 1L..10L) for ((up, raised) in listOf(false to 0.0, true to 3.0)) {
            val world = shown(Vec2(82.2, 96.0), 3.0, behind, 0.0, seed = seed)
            assertTrue(world.windUp(), "He throws at the roof")
            world.put(middle, raised)
            val (burst, hurt) = world.burst()
            assertEquals(if (roof.box.gap(burst.at) == 0.0) 3.0 else 0.0, burst.raised)
            if (burst.raised == 0.0) continue
            onRoof++
            landings += burst.at
            assertEquals(up, hurt, "Seed $seed, $raised m up")
        }
        assertTrue(onRoof > 10)
        assertTrue(landings.size > 5, "They scatter up there too")
    }

    @Test
    fun `Roof · a grenade for a man seen on the stair lies on the slope and hurts him there`() {
        var onStair = 0
        for (seed in 1L..10L) {
            val world = shown(step, stair.height(step), Vec2(84.0, 104.0), 0.0, Vec2(87.65, 72.0), seed)
            assertTrue(world.windUp(), "He throws at the stair")
            world.put(step, stair.height(step))
            val (burst, hurt) = world.burst()
            if (stair.box.gap(burst.at) > 0.0) continue
            onStair++
            assertEquals(stair.height(burst.at), burst.raised)
            assertTrue(hurt, "Seed $seed")
        }
        assertTrue(onStair > 0)
    }

    @Test
    fun `Roof · one that a man drops on the roof stays up there`() {
        val world = hut.world(1)
        world.soldier.hp = 1e9
        world.piece(CoverKind.SANDBAG_WALL, 67.0, 81.0, 73.0, 81.6)
        val man = world.thrower(middle, 3.0).also { it.heading = headingOf(world.soldier.pos - middle) }
        world.play(30)
        world.put(behind, 0.0)
        assertTrue(world.windUp(), "He throws from the roof")
        Rules.BASE.with(Stage.FIRE) { shootAt(it, it.soldier, Weapon.INSAS, man, chance = 1.0) }.withPressure().step(world, still)
        val danger = world.events.filterIsInstance<Danger>().single()
        assertEquals(man.pos to 3.0, danger.at to danger.raised)
        world.put(middle, 0.0)
        val (burst, hurt) = world.burst()
        assertEquals(danger.at to 3.0, burst.at to burst.raised)
        assertEquals(false, hurt, "The roof holds the blast")
    }

    @Test
    fun `Roof · from the roof he throws over the walls below him, and near the place but not always at it`() {
        val landings = (1L..5L).map { seed ->
            val world = hut.world(seed)
            world.soldier.hp = 1e9
            world.piece(CoverKind.SANDBAG_WALL, 67.0, 81.0, 73.0, 81.6)
            val man = world.thrower(middle, 3.0).also { it.heading = headingOf(world.soldier.pos - middle) }
            world.play(30)
            world.put(behind, 0.0)
            val events = (1..300).flatMap {
                man.pos = middle
                man.raised = 3.0
                world.play(1)
            }
            events.filterIsInstance<Danger>().first().also { assertEquals(0.0, it.raised) }.at
        }
        assertEquals(5, landings.distinct().size)
    }

    @Test
    fun `Roof · he remembers the floor of the last sight and of the last shot he heard`() {
        val world = world(Vec2(82.2, 96.0), 3.0)
        world.soldier.hp = 1e9
        val man = world.thrower(yard)
        world.play(30)
        assertEquals(3.0, newest(world, man)?.raised)
        world.put(Vec2(75.0, 96.0), 0.0)
        world.play(1)
        assertEquals(Vec2(75.0, 96.0) to 0.0, newest(world, man)?.let { it.at to it.raised })
        world.put(Vec2(81.5, 96.0), 3.0)
        man.heading += PI
        Rules.BASE.with(Stage.FIRE) { shootAt(it, it.soldier, Weapon.INSAS, man, chance = 0.0) }.withPressure().step(world, still)
        assertEquals(3.0, Pressure.of(world).shots[man.id]?.raised)
    }

    /** What a grenade that lies here costs a soldier who stands or lies there. */
    private fun World.costs(at: Vec2, raised: Double, man: Vec2, manRaised: Double, stance: Stance = Stance.STAND): Double {
        put(man, manRaised)
        soldier.stance = stance
        soldier.hp = 1e9
        dropGrenade(this, by = 9, at, raised)
        play(150, Input(stance = stance, holdFire = true))
        return 1e9 - soldier.hp
    }

    @Test
    fun `Roof · a blast beside the hut does not come up through the roof, nor one on the roof down through it`() {
        fun fromYard(x: Double, man: Double, stance: Stance = Stance.STAND) = hut.world(1).costs(Vec2(x, 96.0), 0.0, Vec2(man, 96.0), 3.0, stance)
        assertEquals(0.0, fromYard(80.5, man = 84.0), "3 metres in from the edge")
        assertEquals(0.0, fromYard(79.7, man = 81.4, Stance.PRONE), "Lying near the edge")
        assertTrue(fromYard(79.7, man = 81.1) > 0, "Who stands at the very edge can be seen from below")
        fun fromRoof(x: Double) = hut.world(1).costs(Vec2(x, 96.0), 3.0, Vec2(79.5, 96.0), 0.0)
        assertEquals(0.0, fromRoof(84.0))
        assertTrue(fromRoof(81.1) > 0, "From the very edge it reaches down")
        val foot = Vec2(87.65, 93.0)
        val head = Vec2(87.65, 96.5)
        assertTrue(hut.world(1).costs(head, stair.height(head), foot, stair.height(foot)) > 0, "Down along the stair")
    }

    @Test
    fun `Roof · a blast weakens with the height between the two floors as with the distance`() {
        val below = hut.world(1).costs(Vec2(79.7, 96.0), 0.0, Vec2(81.1, 96.0), 3.0)
        val level = hut.world(1).costs(Vec2(60.0, 96.0), 0.0, Vec2(60.0 + hypot(1.4, 3.0), 96.0), 0.0)
        assertEquals(level, below, 1e-6)
        assertTrue(hut.world(1).costs(Vec2(81.1, 96.0), 3.0, Vec2(81.1 - 5.3, 96.0), 0.0) == 0.0, "5.3 metres off and 3 down is out of reach")
    }

    @Test
    fun `Roof · nobody remembers the floor for a man who is gone`() {
        val world = world(Vec2(82.2, 96.0), 3.0)
        world.soldier.hp = 1e9
        val man = world.thrower(yard)
        world.play(30)
        assertEquals(mapOf(man.id to 3.0), Pressure.of(world).floors.toMap())
        world.foes.clear()
        world.play(1)
        assertEquals(emptyMap(), Pressure.of(world).floors.toMap())
    }

    @Test
    fun `Roof · a grenade flies up over a building but through no ceiling`() {
        val world = hut.world(1)
        fun flies(from: Vec2, fromRaised: Double, to: Vec2, raised: Double) = canFly(world, from, fromRaised, to, raised)
        assertTrue(flies(yard, 0.0, middle, 3.0))
        assertTrue(flies(middle, 3.0, yard, 0.0))
        assertTrue(!flies(yard, 0.0, behind, 0.0), "Behind the hut")
        assertTrue(!flies(Vec2(82.0, 94.0), 0.0, middle, 3.0), "From the room to the roof")
        assertTrue(!flies(Vec2(82.0, 94.0), 3.0, middle, 0.0), "From the roof to the room")
        assertTrue(!flies(middle, 0.0, step, 1.5), "From the room to the stair")
    }

    @Test
    fun `Roof · what comes down lies on the floor there, on the stair or on the ground`() {
        val world = hut.world(1)
        assertEquals(3.0, world.lies(middle, 3.0))
        assertEquals(0.0, world.lies(middle, 0.0), "Under the roof")
        assertEquals(0.0, world.lies(yard, 3.0), "Beside the roof")
        assertEquals(stair.height(step), world.lies(step, 3.0), "Down on the stair")
        assertEquals(stair.height(step), world.lies(step, 0.0), "Never inside it")
        assertEquals(0.0, field().lies(middle, 0.7), "Without floors nobody stands on one")
    }

    @Test
    fun `Roof · whoever runs down the stair from one beside him gets away`() {
        for (seed in 1L..10L) for (from in listOf(middle, Vec2(82.0, 94.0), Vec2(86.0, 94.0), Vec2(82.0, 98.0))) {
            val world = world(from, 3.0, seed)
            throwGrenade(world, by = 9, yard, from, raised = 3.0)
            val stays = world.copy()
            val (burst, hurt) = world.burst(::down)
            // One that rolls onto the stair spares whoever stays on the roof.
            assertEquals(false, if (burst.raised == 3.0) hurt else stays.burst().second, "Seed $seed from $from")
        }
    }

    /** Over the roof to the gap, onto the landing and down the stair. */
    private fun down(world: World): Input {
        val here = world.soldier.pos
        val next = when {
            here.x < 86.3 && here.y < 97.8 -> Vec2(86.2, 98.05)
            here.x < 87.4 && here.y > 97.4 -> Vec2(87.65, 98.05)
            else -> Vec2(87.65, 85.0)
        }
        val way = (next - here) * (1 / distance(here, next))
        return Input(mx = way.x, my = way.y, holdFire = true, sprint = true)
    }
}

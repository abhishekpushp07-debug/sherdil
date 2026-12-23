package app.sherdil.ai.fight

import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Walk
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Civilian
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CrowdTest {
    /** Everybody walks to his goal. Answers in which tick each one got there, and how near two of them came. */
    private fun walk(world: World, goals: Map<Long, Vec2>, ticks: Int, look: () -> Unit = {}): Pair<Map<Long, Int>, Double> {
        val there = mutableMapOf<Long, Int>()
        var nearest = Double.MAX_VALUE
        val rules = Rules.EMPTY.withFighting().with(Stage.AI) { now ->
            for (foe in now.foes) {
                val goal = goals[foe.id] ?: continue
                Senses.of(now)[foe].asleep = true
                mindOf(now, foe).taken = true
                if (foe.id !in there && followPath(now, foe, goal, 1.8) == Walk.ARRIVED) there[foe.id] = now.tick.toInt()
            }
        }
        repeat(ticks) {
            rules.step(world, Input(holdFire = true))
            look()
            val men = world.foes.filter { it.hp > 0 }.map { it.pos } + world.soldier.pos + world.civilians.map { it.pos }
            for (a in men.indices) for (b in 0 until a) nearest = minOf(nearest, distance(men[a], men[b]))
        }
        return there to nearest
    }

    @Test
    fun `Nav · two men who meet pass each other, and nobody walks through one who stands`() {
        val world = map(40.0, 40.0)
        val (a, b, c) = listOf(Vec2(10.0, 10.0), Vec2(10.0, 30.0), Vec2(20.0, 10.0)).map { world.bandookchi(it.x, it.y) }
        world.bandookchi(20.0, 20.0)
        val (there, nearest) = walk(world, mapOf(a.id to b.pos, b.id to a.pos, c.id to Vec2(20.0, 30.0)), 600)
        assertEquals(setOf(a.id, b.id, c.id), there.keys)
        assertTrue(nearest > 2 * BODY_RADIUS - 0.01, "They came within $nearest m")
        // Twenty metres take eleven seconds.
        assertTrue(there.values.all { it < 450 }, "$there")
    }

    @Test
    fun `Nav · a man between a crate and a comrade goes round him on the free side at once`() {
        val world = map(40.0, 40.0, CoverKind.CRATE to Shape.Box(19.5, 30.0, 1.0, 1.5))
        val runner = world.bandookchi(19.0, 31.0)
        val comrade = world.bandookchi(19.1, 30.2)
        val (there, _) = walk(world, mapOf(runner.id to Vec2(19.0, 20.0), comrade.id to comrade.pos), 400)
        // Eleven metres take 184 ticks. The crate is on his right, and on his left there is nothing.
        assertTrue((there[runner.id] ?: 400) < 215, "He got there at tick ${there[runner.id]}")
    }

    @Test
    fun `Nav · men get through one door from both sides`() {
        val world = map(40.0, 40.0, CoverKind.BRICK_WALL to Shape.Box(0.0, 20.0, 19.0, 0.6), CoverKind.BRICK_WALL to Shape.Box(20.7, 20.0, 19.3, 0.6))
        val goals = (0..7).associate {
            val x = 16.0 + it % 4 * 2
            val north = it < 4
            world.bandookchi(x, if (north) 14.0 else 27.0).id to Vec2(x, if (north) 27.0 + 2 else 14.0 - 2)
        }
        val copy = world.copy()
        val (there, _) = walk(world, goals, 1800)
        assertEquals(goals.keys, there.keys)
        walk(copy, goals, 1800)
        assertEquals(world.fingerprint(), copy.fingerprint())
    }

    @Test
    fun `Nav · a prisoner or a civilian who stands on a goal keeps nobody from it`() {
        for (prisoner in listOf(true, false)) {
            val world = map(40.0, 40.0)
            val man = world.bandookchi(10.0, 10.0)
            val goal = Vec2(10.0, 19.0)
            if (prisoner) world.bandookchi(goal.x, goal.y).surrendered = true else world.civilians += Civilian(500, goal)
            // Nine metres take five seconds.
            val (there, _) = walk(world, mapOf(man.id to goal), 200)
            assertEquals(setOf(man.id), there.keys, "Prisoner $prisoner")
            assertTrue(distance(man.pos, goal) < 0.05, "Prisoner $prisoner: ${man.pos}")
        }
    }

    /** A wall across the map with one door, and so many men before it. Every other man stands behind it if they come from both sides. */
    private fun door(men: Int, height: Double, bothSides: Boolean): World {
        val world = map(41.0, height, CoverKind.BRICK_WALL to Shape.Box(0.0, 20.0, 20.1, 0.6), CoverKind.BRICK_WALL to Shape.Box(20.9, 20.0, 20.1, 0.6))
        repeat(men) {
            if (bothSides) world.bandookchi(14.0 + it / 2 % 6 * 2.2, if (it % 2 == 0) 14.0 - it / 12 * 2 else 27.0 + it / 12 * 2)
            else world.bandookchi(16.0 + it % 4 * 3, 14.0 - it / 4 * 2)
        }
        return world
    }

    @Test
    fun `Nav · men who squeezed through a door do not walk on inside each other`() {
        val world = door(12, 80.0, bothSides = false)
        val goals = world.foes.mapIndexed { index, foe -> foe.id to Vec2(17.0 + index % 4 * 2, 70.0 + index / 4 * 2) }.toMap()
        val together = mutableMapOf<Pair<Long, Long>, Int>()
        walk(world, goals, 1200) {
            for (a in world.foes) for (b in world.foes) if (a.id < b.id) {
                if (distance(a.pos, b.pos) < BODY_RADIUS) together.merge(a.id to b.id, 1, Int::plus) else together.remove(a.id to b.id)
                assertTrue((together[a.id to b.id] ?: 0) < 60, "${a.id} and ${b.id} in tick ${world.tick}")
            }
        }
    }

    @Test
    fun `Nav · whoever queues for a taken place gives up at last`() {
        val world = door(20, 41.0, bothSides = true)
        val (there, _) = walk(world, world.foes.associate { it.id to Vec2(20.5, 22.0) }, 1800)
        assertEquals(world.foes.map { it.id }.toSet(), there.keys)
    }

    @Test
    fun `Nav · somebody who walks over a goal does not take it`() {
        for (walks in listOf(true, false)) {
            val world = map(40.0, 40.0)
            val man = world.bandookchi(10.0, 10.0)
            val other = world.bandookchi(13.0, 9.0)
            val goal = Vec2(13.0, 10.0)
            val end = if (walks) Vec2(13.0, 30.0) else goal
            val rules = Rules.EMPTY.withFighting().with(Stage.AI) { now ->
                for (foe in now.foes) {
                    Senses.of(now)[foe].asleep = true
                    mindOf(now, foe).taken = true
                }
                followPath(now, other, end, 1.8)
            }
            repeat(60) { if (!walks || distance(other.pos, goal) > 0.06) rules.step(world, Input(holdFire = true)) }
            followPath(world, man, goal, 1.8)
            assertTrue(distance(other.pos, goal) < 0.1, "The other is at ${other.pos}")
            // He has waited for a long time in a crowd on his way.
            Fighting.of(world)[man].route.crowded = 100
            assertEquals(if (walks) Walk.WALKING else Walk.ARRIVED, followPath(world, man, goal, 1.8), "The other walks: $walks")
        }
    }

    @Test
    fun `Nav · nobody stands on a place where somebody stands`() {
        val world = map(40.0, 40.0)
        val men = (0..5).map { world.bandookchi(10.0 + 3 * it, 10.0) }
        val (there, nearest) = walk(world, men.associate { it.id to Vec2(18.0, 25.0) }, 900)
        assertEquals(6, there.size)
        assertTrue(nearest > 2 * BODY_RADIUS - 0.01, "They came within $nearest m")
        assertTrue(men.all { distance(it.pos, Vec2(18.0, 25.0)) < 3 }, "${men.map { it.pos }}")
    }

    @Test
    fun `Flank · nobody chooses the place where somebody stands`() {
        val world = map(40.0, 40.0, CoverKind.CRATE to Shape.Box(20.0, 18.0, 1.0, 1.0), CoverKind.CRATE to Shape.Box(26.0, 18.0, 1.0, 1.0))
        val threat = Vec2(20.5, 5.0)
        val foe = world.bandookchi(20.5, 24.0)
        val first = bestSpot(world, foe, threat)!!
        val other = world.bandookchi(first.at.x, first.at.y + 0.3)
        val second = bestSpot(world, foe, threat)!!
        assertTrue(distance(second.at, other.pos) >= 2 * BODY_RADIUS, "$second")
        other.hp = 0.0
        assertEquals(first, bestSpot(world, foe, threat))
    }

    /** The case of N039's owner. */
    @Test
    fun `Combat · two men who come the same way do not fight from inside each other`() {
        val world = map(20.0, 160.0)
        world.soldier.pos = Vec2(10.0, 5.0)
        world.soldier.hp = 1e9
        val men = listOf(150.0, 153.0).map { y -> world.foe(world.addFoe(FoeKind.BANDOOKCHI, Vec2(10.0, y), Routine.Patrol(listOf(Vec2(10.0, 10.0)))))!! }
        val rules = Rules.BASE.withFighting()
        var together = 0
        var fought = false
        repeat(150 * TICKS_PER_SECOND) {
            rules.step(world, Input(holdFire = true))
            val fight = men.all { mindOf(world, it).state is State.Combat }
            fought = fought || fight
            together = if (fight && distance(men[0].pos, men[1].pos) < BODY_RADIUS) together + 1 else 0
            assertTrue(together <= TICKS_PER_SECOND, "At tick ${world.tick} both stand at ${men[0].pos} and ${men[1].pos}")
        }
        assertTrue(fought)
    }

    @Test
    fun `Combat · nobody takes cover inside a prisoner or a civilian`() {
        val rules = Rules.BASE.withFighting()
        fun scene(seed: Long) = Scenario(
            "kept", Size(60.0, 60.0), Vec2(30.0, 50.0), listOf(ScenarioCover(CoverKind.STONE_WALL_LOW, Shape.Box(27.0 + seed % 5, 24.0, 1.2, 1.0))),
            foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, Vec2(30.0, 18.0))),
        ).world(seed)
        fun World.tick() {
            soldier.hp = 1e6
            foe(100)!!.hp = 1e6
            rules.step(this, Input())
        }
        var played = 0
        for (seed in 1L..8L) {
            val free = scene(seed)
            repeat(8 * 30) { free.tick() }
            val spot = fighterOf(free, free.foe(100)!!).spot ?: continue
            played++
            for (prisoner in listOf(true, false)) {
                val world = scene(seed)
                if (prisoner) world.bandookchi(spot.at.x, spot.at.y).surrendered = true else world.civilians += Civilian(500, spot.at)
                var together = 0
                repeat(30 * 30) {
                    world.tick()
                    if (distance(world.foe(100)!!.pos, spot.at) < BODY_RADIUS) together++
                }
                assertTrue(together < 60, "$seed, prisoner $prisoner: $together ticks inside each other")
            }
        }
        assertTrue(played >= 5, "Only $played")
    }
}

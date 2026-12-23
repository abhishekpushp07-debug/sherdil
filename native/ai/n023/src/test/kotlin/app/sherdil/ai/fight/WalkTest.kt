package app.sherdil.ai.fight

import app.sherdil.ai.minds.Walk
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
import app.sherdil.rules.Deck
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.STAIR_SPEED
import app.sherdil.rules.Rng
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Up
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.headingOf
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.slide
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class WalkTest {
    /** The fight, with a rule after it that walks every man towards his goal. */
    private class March(val speed: Double = 4.0, val goal: (Foe) -> Vec2) {
        val last = mutableMapOf<Long, Walk>()
        val rules = Rules.EMPTY.withFighting().with(Stage.AI) { world ->
            for (foe in world.foes) if (!Senses.of(world)[foe].far) {
                // Otherwise N022 walks him back to his post, or he notices the soldier and fights.
                Senses.of(world)[foe].asleep = true
                mindOf(world, foe).taken = true
                last[foe.id] = followPath(world, foe, goal(foe), speed)
            }
        }

        fun step(world: World) = rules.step(world, Input())
    }

    @Test
    fun `Nav · a foe walks round a long wall`() {
        for (speed in listOf(4.0, 5.2)) for (thick in listOf(0.2, 1.0)) {
            val world = map(30.0, 20.0, CoverKind.BRICK_WALL to Shape.Box(8.0, 10.0, 12.0, thick))
            val foe = world.bandookchi(14.0, 8.5)
            val spot = Vec2(14.2, 12.7)
            val march = March(speed) { spot }
            var metres = 0.0
            var ticks = 0
            var bent = 0
            while (march.last[foe.id] != Walk.ARRIVED && ticks < 600) {
                val from = foe.pos
                march.step(world)
                ticks++
                val step = foe.pos - from
                metres += step.length
                assertTrue(step.length <= speed / TICKS_PER_SECOND + 1e-9, "He moves ${step.length} m in one tick")
                assertTrue(distance(foe.velocity, Vec2(step.x * 30, step.y * 30)) < 1e-6)
                // The last few centimetres to a corner may go sideways.
                if (step.length > 0.12 && abs(turn(foe.heading, headingOf(step))) > PI / 9 + 1e-9) bent++
                assertTrue(gridOf(world).clear(foe.pos, foe.pos), "He leans into the wall at ${foe.pos}")
            }
            assertEquals(Walk.ARRIVED, march.last[foe.id])
            assertTrue(distance(foe.pos, spot) < 0.002, "He stops at ${foe.pos} and not on his spot")
            assertTrue(metres > 13, "$metres m")
            assertTrue(ticks < metres / speed * 30 + 60, "$ticks ticks for $metres m at $speed m/s")
            assertTrue(bent <= 6, "He walked backwards or sideways for $bent ticks")
            march.step(world)
            assertEquals(Vec2(0.0, 0.0), foe.velocity)
        }
    }

    @Test
    fun `Nav · he says so when there is no way`() {
        val world = map(20.0, 20.0, CoverKind.CRATE to Shape.Box(0.0, 9.0, 20.0, 1.0))
        val foe = world.bandookchi(5.5, 5.5)
        val march = March { Vec2(5.5, 15.5) }
        repeat(30) { march.step(world) }
        assertEquals(Walk.STUCK, march.last[foe.id])
        assertEquals(Vec2(5.5, 5.5), foe.pos)
        assertEquals(Vec2(0.0, 0.0), foe.velocity)
        world.removeCover(world.piece(CoverKind.CRATE).id)
        repeat(300) { march.step(world) }
        assertEquals(Walk.ARRIVED, march.last[foe.id], "The way is open now")
    }

    @Test
    fun `Nav · a wall that comes down on his way stops him and turns him round it`() {
        val world = map(30.0, 20.0)
        val foe = world.bandookchi(5.5, 10.5)
        val march = March { Vec2(25.5, 10.5) }
        repeat(60) { march.step(world) }
        assertTrue(foe.pos.x > 8)
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(foe.pos.x + 1.0, 5.0, 0.2, 11.0))
        repeat(400) {
            march.step(world)
            assertTrue(gridOf(world).clear(foe.pos, foe.pos))
        }
        assertEquals(Walk.ARRIVED, march.last[foe.id])
    }

    @Test
    fun `Nav · every man on a crowded map arrives or is truly shut in`() {
        var arrived = 0
        var shut = 0
        for (seed in 1L..40L) {
            val world = randomMap(seed)
            val grid = gridOf(world)
            val rng = Rng(seed)
            fun place() = generateSequence { Vec2(rng.between(1.0, 26.0), rng.between(1.0, 23.0)) }.first { grid.clear(it, it) }
            val goals = mutableMapOf<Long, Vec2>()
            repeat(4) {
                // He is pushed against the cover first, so some men stand a little inside it.
                val pushed = slide(world, place(), Vec2(rng.between(-2.0, 2.0), rng.between(-2.0, 2.0))).end
                goals[world.bandookchi(pushed.x, pushed.y).id] = place()
            }
            val march = March { goals.getValue(it.id) }
            repeat(900) { march.step(world) }
            for (foe in world.foes) {
                val goal = goals.getValue(foe.id)
                if (march.last[foe.id] == Walk.ARRIVED) {
                    arrived++
                    val taken = world.foes.any { it !== foe && distance(it.pos, goal) < 0.7 }
                    assertTrue(distance(foe.pos, goal) < 0.002 || taken && distance(foe.pos, goal) < 4, "seed $seed foe ${foe.id} at ${foe.pos}, not $goal")
                } else {
                    shut++
                    assertEquals(Walk.STUCK, march.last[foe.id], "seed $seed foe ${foe.id} from ${foe.pos} to $goal")
                    assertEquals(null, findPath(grid, foe.pos, goal), "seed $seed foe ${foe.id}")
                }
            }
        }
        assertTrue(arrived > 100 && shut > 3, "$arrived arrived and $shut shut in")
    }

    @Test
    fun `Nav · a man who starts inside cover steps out and goes on`() {
        for (at in listOf(Vec2(8.8, 9.5), Vec2(8.72, 8.72), Vec2(9.5, 10.28))) {
            val world = map(20.0, 20.0, CoverKind.CRATE to Shape.Box(9.0, 9.0, 1.0, 1.0))
            val foe = world.bandookchi(at.x, at.y)
            val march = March { Vec2(16.5, 9.5) }
            repeat(300) { march.step(world) }
            assertEquals(Walk.ARRIVED, march.last[foe.id], "from $at")
        }
    }

    @Test
    fun `Nav · a man standing in the middle of a round rock's way gets round it`() {
        val world = map(20.0, 20.0, CoverKind.ROCK to Shape.Circle(10.0, 10.0, 1.5))
        val foe = world.bandookchi(10.0, 10.0 - 1.5 - BODY_RADIUS)
        val march = March { Vec2(10.0, 15.0) }
        repeat(200) { march.step(world) }
        assertEquals(Walk.ARRIVED, march.last[foe.id])
    }

    @Test
    fun `Nav · a man carried elsewhere finds a new way from there`() {
        val world = map(30.0, 20.0, CoverKind.BRICK_WALL to Shape.Box(8.0, 10.0, 12.0, 0.2))
        val foe = world.bandookchi(14.5, 8.5)
        val march = March { Vec2(14.5, 12.5) }
        repeat(60) { march.step(world) }
        foe.pos = Vec2(14.5, 3.5)
        repeat(400) { march.step(world) }
        assertEquals(Walk.ARRIVED, march.last[foe.id])
    }

    @Test
    fun `Nav · walks end the same in a copied world and from a call before the first tick`() {
        val world = largeMap(foes = 20)
        // N022 may call this before our own rule has run once.
        followPath(world, world.foes[0], corner, 4.0)
        assertTrue(Fighting.of(world).waits(world.foes[0]))
        val march = March { corner }
        repeat(40) { march.step(world) }
        val copy = world.copy()
        repeat(200) {
            march.step(world)
            march.step(copy)
            assertEquals(world.fingerprint(), copy.fingerprint(), "tick ${world.tick}")
        }
    }

    @Test
    fun `Nav · in a fight he walks where the last known place cannot see him`() {
        // The .04 block: the way behind it is hidden and a little longer.
        val world = map(31.0, 40.0, CoverKind.STONE_WALL_HIGH to Shape.Box(7.0, 11.0, 17.0, 2.0))
        val foe = world.bandookchi(5.5, 10.5)
        val spot = Vec2(25.5, 10.5)
        val march = March { spot }
        val calm = world.copy()
        repeat(200) { march.step(calm) }
        assertEquals(Walk.ARRIVED, march.last[foe.id])
        assertEquals(10.5, calm.foes[0].pos.y, 1e-6)

        world.believes(foe, Vec2(15.5, 2.5))
        var deepest = 0.0
        var ticks = 0
        while (distance(foe.pos, spot) > 0.002 && ticks++ < 400) {
            followPath(world, foe, spot, 4.0)
            Fighting.attach(world).search(world)
            deepest = maxOf(deepest, foe.pos.y)
        }
        assertTrue(distance(foe.pos, spot) < 0.002)
        assertTrue(deepest > 13, "He went no further than $deepest")
    }

    @Test
    fun `Combat · on a stair he walks to his cover, out of it and back`() {
        // The whole map is one very flat stair, so everything he does in a fight he does on it.
        val stair = Deck.Stair(Shape.Box(0.0, 0.0, 60.0, 60.0), Up.NORTH, foot = 0.0, head = 0.1, treads = 17)
        val start = Vec2(33.0, 34.0)
        val foe = Foe(100, FoeKind.BANDOOKCHI, start, FoeKind.BANDOOKCHI.hp, Routine.Stand).also { it.raised = stair.height(start) }
        val soldier = Soldier(0, Vec2(30.0, 12.0), 1e6).also { it.raised = stair.height(it.pos) }
        val wall = Cover(1, CoverKind.STONE_WALL_HIGH, Shape.Box(29.0, 30.0, 2.0, 0.6), 1e6)
        val world = World(seed = 6, Size(60.0, 60.0), soldier, nextId = 200, foes = listOf(foe), cover = listOf(wall), decks = listOf(stair))
        var walked = 0.0
        var shots = 0
        repeat(1200) {
            val from = foe.pos
            Rules.BASE.withFighting().step(world, Input(holdFire = true))
            val metres = distance(from, foe.pos)
            assertTrue(metres <= STAIR_SPEED * DT + 1e-9, "He covers $metres m in tick $it")
            assertEquals(stair.height(foe.pos), foe.raised)
            walked += metres
            shots += world.events.count { event -> event is Event.Shot }
        }
        assertTrue(walked > 6.0 && shots > 3, "He walked $walked m and fired $shots times")
    }

    @Test
    fun `Flank · a prepared world has its grid before the first tick and plays the same fight`() {
        val rules = Rules.BASE.withFighting()
        val plain = largeMap(foes = 30)
        val prepared = plain.copy()
        prepareFight(prepared)
        val grid = assertNotNull(Fighting.of(prepared).grid)
        repeat(150) {
            rules.step(plain, Input())
            rules.step(prepared, Input())
            if (it == 0) assertTrue(Fighting.of(prepared).grid === grid, "The first tick builds nothing")
            assertEquals(plain.fingerprint(), prepared.fingerprint(), "tick $it")
        }
    }
}

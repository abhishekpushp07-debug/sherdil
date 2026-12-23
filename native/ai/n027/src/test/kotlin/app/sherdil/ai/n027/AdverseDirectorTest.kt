package app.sherdil.ai.n027

import app.sherdil.ai.squads.Arrived
import app.sherdil.ai.squads.DueSquad
import app.sherdil.ai.squads.Squads
import app.sherdil.ai.squads.fairEntry
import app.sherdil.ai.squads.fairPoint
import app.sherdil.rules.Civilian
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Player
import app.sherdil.rules.Rng
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import app.sherdil.rules.canSee
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Cases meant to break the director's first four pockets. */
class AdverseDirectorTest {
    private val soldier = Vec2(200.0, 200.0)
    private val rules = Rules.BASE.withDirector()

    private fun field(vararg cover: Shape, civilians: List<Civilian> = emptyList()) = World(
        seed = 7, size = Size(400.0, 400.0), soldier = Soldier(0, soldier, Player.HP), nextId = 1_000,
        cover = cover.mapIndexed { index, shape -> Cover(1L + index, CoverKind.STONE_WALL_HIGH, shape, 1_000.0) },
        civilians = civilians,
    )

    private fun due(id: Long, caller: Vec2, entries: List<Vec2>, men: Int) = DueSquad(id, caller, entries, men, since = 0)

    private fun Scenario.scaled(seed: Long, options: Options) = atLevel(seed, options.difficulty).world(seed, options)

    private val wall = Shape.Box(150.0, 180.0, 100.0, 1.0)

    @Test
    fun `Director · the two limits hold to the millimetre`() {
        val hidden = field(wall)
        assertFalse(fairPoint(hidden, Vec2(200.0, 175.001)))
        assertTrue(fairPoint(hidden, Vec2(200.0, 175.0)))
        val open = field()
        assertFalse(fairPoint(open, Vec2(200.0, 50.0)))
        assertTrue(fairPoint(open, Vec2(200.0, 49.999)))
    }

    /** Uses what the game itself shows, not the line that the rule draws. */
    @Test
    fun `Director · nobody the player could see ever arrives in five hundred random fields`() {
        var arrived = 0
        for (seed in 1L..500L) {
            val rng = Rng(seed)
            fun at() = Vec2(rng.next() * 400.0, rng.next() * 400.0)
            val kinds = CoverKind.entries
            val zones = if (seed % 2 == 0L) emptyList() else List(4) {
                Zone(Shape.Box(it % 2 * 200.0, it / 2 * 200.0, 200.0, 200.0), Surface.GROUND, rng.next() * 6.0)
            }
            val world = Scenario(
                "random", Size(400.0, 400.0), soldier, zones = zones,
                cover = List(60) {
                    val corner = Vec2(rng.next() * 370.0, rng.next() * 370.0)
                    val shape = if (it % 4 == 0) Shape.Circle(corner.x + 6, corner.y + 6, 1.0 + rng.next() * 4)
                    else Shape.Box(corner.x, corner.y, 1.0 + rng.next() * 28, 0.4 + rng.next() * 3)
                    ScenarioCover(kinds[rng.below(kinds.size)], shape)
                }.filter { soldier !in it.shape },
            ).world(seed)
            repeat(4) { world.expect(at(), List(8) { at() }, men = 1 + rng.below(9)) }
            val before = world.copy()
            rules.step(world, Input())
            arrived += world.foes.size
            for (foe in world.foes) {
                val metres = distance(world.soldier.pos, foe.pos)
                assertTrue(metres >= 25.0, "Seed $seed: ${foe.pos} is at $metres m")
                assertTrue(foe.pos in world.size && world.cover.none { foe.pos in it.shape }, "Seed $seed: ${foe.pos}")
                if (metres <= 150.0) for (stance in Stance.entries) {
                    world.soldier.stance = stance
                    assertFalse(canSee(world, world.soldier, foe), "Seed $seed: ${foe.pos} in sight, $stance")
                }
                world.soldier.stance = Stance.STAND
            }
            rules.step(before, Input())
            assertEquals(world.fingerprint(), before.fingerprint(), "Seed $seed: a copy brings in the same men")
        }
        assertTrue(arrived > 1_000, "Only $arrived men arrived")
    }

    @Test
    fun `Director · a man against a wall never makes it safe to appear in front of him`() {
        // He touches the wall, so he looks out through it although the line back is blocked.
        val world = field(Shape.Box(150.0, 199.0, 100.0, 1.0))
        assertFalse(fairPoint(world, Vec2(200.0, 150.0)))
    }

    @Test
    fun `Director · nobody lands on a civilian`() {
        val entry = Vec2(200.0, 160.0)
        val world = field(wall, civilians = listOf(Civilian(500, entry)))
        world.expect(entry)
        rules.step(world, Input())
        assertEquals(1, world.foes.size)
        assertTrue(distance(world.foes[0].pos, entry) >= 0.7, "He stands inside the civilian")
    }

    @Test
    fun `Director · a squad that must wait does not hold up the next one`() {
        val world = field(wall)
        val entry = Vec2(200.0, 160.0)
        val waiting = world.expect(entry, listOf(Vec2(200.0, 260.0)), men = 2)
        val next = List(2) { world.expect(entry, men = 2).id }
        rules.step(world, Input())
        assertEquals(next, world.events.filterIsInstance<Arrived>().map { it.squad })
        assertEquals(listOf(waiting), Squads.of(world).due)
        repeat(100) { rules.step(world, Input()) }
        assertEquals(4, world.foes.size)
    }

    /** Three squads wait, each for its own entrance, and all three entrances are in his sight. Then a wall goes up in front of one. */
    @Test
    fun `Director · clearing an entrance releases its own squad and no other`() {
        val entrances = listOf(Vec2(200.0, 120.0), Vec2(280.0, 200.0), Vec2(200.0, 280.0))
        val walls = listOf(Shape.Box(180.0, 140.0, 40.0, 1.0), Shape.Box(260.0, 180.0, 1.0, 40.0), Shape.Box(180.0, 260.0, 40.0, 1.0))
        for (cleared in entrances.indices) {
            val world = field()
            // One caller stands where all of them are equally good for him, so only the entrance decides.
            val squads = entrances.map { world.expect(caller = Vec2(200.0, 200.0), entries = listOf(it), men = 2) }
            repeat(60) { rules.step(world, Input()) }
            assertEquals(squads, Squads.of(world).due, "All of them wait")
            assertEquals(0, world.foes.size)

            world.addCover(CoverKind.BRICK_WALL, walls[cleared])
            rules.step(world, Input())
            assertEquals(listOf(Arrived(squads[cleared].id, entrances[cleared])), world.events.filterIsInstance<Arrived>())
            repeat(60) { rules.step(world, Input()) }
            assertEquals(squads - squads[cleared], Squads.of(world).due, "The others still wait")
            assertEquals(2, world.foes.size)
        }
    }

    @Test
    fun `Director · a squad comes in whole or not at all`() {
        // A yard with room for the entry and few others.
        val entry = Vec2(200.0, 160.0)
        val yard = field(
            Shape.Box(196.0, 162.6, 8.0, 0.4), Shape.Box(196.0, 157.0, 8.0, 0.4),
            Shape.Box(197.0, 157.0, 0.4, 6.0), Shape.Box(202.6, 157.0, 0.4, 6.0),
        )
        val room = (1..DueSquad.MOST_MEN).last { fairEntry(yard, due(1, entry, listOf(entry), it)) != null }
        assertEquals(9, room)
        assertNull(fairEntry(yard, due(1, entry, listOf(entry), room + 1)))
        assertEquals(room, fairEntry(yard, due(1, entry, listOf(entry), room))?.distinct()?.size)
        // Men on the map's edge.
        val corner = Vec2(0.0, 0.0)
        assertTrue(fairEntry(field(), due(1, corner, listOf(corner), 5))!!.all { it in Size(400.0, 400.0) })
    }

    @Test
    fun `Director · nobody arrives after the run is over, and a dead man leaves room`() {
        val entry = Vec2(200.0, 160.0)
        val over = field(wall)
        over.status = Status.LOST
        over.expect(entry)
        rules.step(over, Input())
        assertTrue(over.foes.isEmpty())

        val world = field(wall)
        world.foes += Foe(600, FoeKind.PEHREDAR, entry, 0.0, Routine.Stand)
        world.expect(entry)
        rules.step(world, Input())
        assertEquals(entry, world.foes.last().pos)
    }

    @Test
    fun `Director · the place is judged by where he is this tick, not the last`() {
        // At 25 m exactly; one step north by the soldier makes it too close.
        val entry = Vec2(200.0, 175.0)
        val world = field(wall)
        world.expect(entry)
        rules.step(world, Input(my = -1.0))
        assertTrue(world.soldier.pos.y < 200.0)
        assertTrue(world.foes.isEmpty() && world.events.none { it is Arrived })
    }

    @Test
    fun `Director · an arrival is there for the rules that follow in the same tick`() {
        val entry = Vec2(200.0, 160.0)
        val world = field(wall)
        world.expect(entry)
        var seen = emptyList<Event>()
        // N026 is composed before the director, so its rule is already in ITEMS.
        Rules.BASE.with(Stage.ITEMS) { seen = it.events.toList() }.withDirector().step(world, Input())
        assertEquals(1, seen.filterIsInstance<Arrived>().size)
    }

    private fun crowd(vararg men: Vec2, cover: List<Shape> = emptyList(), at: Vec2 = Vec2(50.0, 90.0)) = Scenario(
        "crowd", Size(100.0, 100.0), at,
        cover = cover.map { ScenarioCover(CoverKind.SANDBAG_WALL, it) },
        foes = men.mapIndexed { index, pos -> ScenarioFoe(1L + index, FoeKind.entries[index % 5], pos) },
    )

    @Test
    fun `Director · copies keep to the map, off cover, other men and the soldier`() {
        val corners = listOf(Vec2(0.0, 0.0), Vec2(100.0, 0.0), Vec2(0.0, 100.0), Vec2(100.0, 100.0), Vec2(50.0, 88.5), Vec2(50.0, 40.0), Vec2(51.0, 40.0), Vec2(30.0, 50.0))
        val low = Shape.Box(30.8, 40.0, 0.4, 20.0)
        for (seed in 1L..200L) for (level in Difficulty.entries) {
            val scenario = crowd(*corners.toTypedArray(), cover = listOf(low))
            val world = scenario.scaled(seed, Options(level))
            assertNull(world.problem())
            assertEquals(listOf(6, 8, 9, 10)[level.ordinal], world.foes.size)
            for (copy in world.foes.drop(8)) {
                assertTrue(corners.any { kotlin.math.abs(distance(it, copy.pos) - 2.0) < 1e-9 })
                assertTrue(copy.pos.x < 30.8 || copy.pos.x > 31.2 + 0.35, "Copy in the sandbags at ${copy.pos}")
                if (distance(copy.pos, Vec2(30.0, 50.0)) < 2.1) assertTrue(copy.pos.x < 30.8, "Seed $seed: beyond the low wall")
                assertTrue(world.foes.none { it !== copy && distance(it.pos, copy.pos) < 0.7 })
                assertTrue(distance(copy.pos, world.soldier.pos) >= 0.7)
            }
        }
    }

    @Test
    fun `Director · every kind of ordinary man can be the one who is added`() {
        val men = Array(5) { Vec2(10.0 + it * 15.0, 30.0) }
        val copied = (1L..100L).map { crowd(*men).scaled(it, Options(Difficulty.SHERDIL)).foes.last().kind }.toSet()
        assertEquals(FoeKind.entries.take(5).toSet(), copied)
        val left = (1L..100L).map { seed ->
            val there = crowd(*men).scaled(seed, Options(Difficulty.RANGROOT)).foes.map { it.id }
            (1L..5L).single { it !in there }
        }.toSet()
        assertEquals((1L..5L).toSet(), left)
    }

    @Test
    fun `Director · the level leaves the soldier alone`() {
        val men = Array(20) { Vec2(3.0 + it % 10 * 9.0, 10.0 + it / 10 * 20.0) }
        val worlds = Difficulty.entries.map { crowd(*men).scaled(7, Options(it)) }
        for (world in worlds) {
            assertEquals(worlds[1].soldier.gun?.weapon, world.soldier.gun?.weapon)
            assertEquals(worlds[1].soldier.hp, world.soldier.hp)
        }
    }

    @Test
    fun `Director · a slope is judged from a standing man's eyes`() {
        val world = Scenario(
            "slope", Size(400.0, 400.0), soldier,
            cover = listOf(ScenarioCover(CoverKind.STONE_WALL_HIGH, Shape.Box(150.0, 147.0, 100.0, 1.0))),
            zones = listOf(Zone(Shape.Box(190.0, 190.0, 20.0, 20.0), Surface.GROUND, ground = 3.0)),
        ).world(7)
        for (stance in Stance.entries) {
            world.soldier.stance = stance
            assertTrue(fairPoint(world, Vec2(200.0, 140.0)), "Behind the wall")
            assertFalse(fairPoint(world, Vec2(200.0, 120.0)), "He looks over the wall, $stance")
        }
        // Low cover just before a soldier in a dip: he looks out over it, though a man on the bank cannot see him.
        // When the bank reaches nearer to him, the ground itself hides the man.
        fun dip(edge: Double) = Scenario(
            "dip", Size(400.0, 400.0), soldier,
            cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(150.0, 197.6, 100.0, 1.0))),
            zones = listOf(
                Zone(Shape.Box(100.0, 144.0, 200.0, edge - 144.0), Surface.GROUND, ground = 2.9),
                Zone(Shape.Box(150.0, 197.0, 100.0, 2.0), Surface.GROUND, ground = 0.7),
            ),
        ).world(7)
        for (stance in Stance.entries) {
            val open = dip(edge = 184.0).also { it.soldier.stance = stance }
            assertFalse(fairPoint(open, Vec2(200.0, 174.0)), "He only has to stand up, $stance")
            val hidden = dip(edge = 194.0).also { it.soldier.stance = stance }
            assertTrue(fairPoint(hidden, Vec2(200.0, 174.0)), "The bank hides him, $stance")
        }
    }

    @Test
    fun `Director · men arrive a body clear of cover and of each other, and the event names the entry`() {
        val entry = Vec2(200.0, 160.0)
        // A wall 0.2 m east of the entry, and a boulder 0.2 m from the place north of it.
        val world = field(wall, Shape.Box(200.2, 159.0, 0.4, 2.0), Shape.Circle(200.0, 156.8, 1.0))
        // He stands 0.5 m from the place to the west.
        world.foes += Foe(600, FoeKind.PEHREDAR, Vec2(197.5, 160.0), 80.0, Routine.Stand)
        world.expect(entry, men = 5)
        rules.step(world, Input())
        val men = world.foes.drop(1)
        assertEquals(5, men.size)
        for (man in men) {
            assertTrue(man.pos.x <= 199.86 || man.pos.x >= 200.94 || man.pos.y !in 158.7..161.3, "In the wall: ${man.pos}")
            assertTrue(distance(man.pos, Vec2(200.0, 156.8)) >= 1.35, "In the boulder: ${man.pos}")
            assertTrue(distance(man.pos, world.foes[0].pos) >= 0.7, "On another man: ${man.pos}")
        }
        val open = field(wall)
        open.expect(entry, men = 5)
        rules.step(open, Input())
        assertEquals(listOf(Arrived(1, entry)), open.events.filterIsInstance<Arrived>())
    }

    @Test
    fun `Director · two copies never share a place, and the seed spreads them`() {
        val men = Array(8) { Vec2(39.0 + it * 2 * kotlin.math.sqrt(2.0), 40.0) }
        val directions = mutableSetOf<Vec2>()
        for (seed in 1L..300L) {
            val world = crowd(*men).scaled(seed, Options(Difficulty.SHERDIL))
            assertEquals(10, world.foes.size)
            for (copy in world.foes.drop(8)) assertTrue(world.foes.none { it !== copy && distance(it.pos, copy.pos) < 0.7 }, "Seed $seed: ${copy.pos}")
            // Neighbours are spaced so that one going north-east and the other north-west meet.
            directions += world.foes.drop(8).map { it.pos }
        }
        assertTrue(directions.size > 16, "Only ${directions.size} places")
    }

    @Test
    fun `Director · a man who touches a wall is not copied through it`() {
        val wall = Shape.Box(30.0, 40.0, 0.4, 20.0)
        for (seed in 1L..40L) {
            // The edge of a wall counts as inside it, and nobody may start there.
            val men = arrayOf(Vec2(29.999, 50.0), Vec2(10.0, 50.0))
            val copy = crowd(*men, cover = listOf(wall)).scaled(seed, Options(Difficulty.SHERDIL)).foes.last()
            assertTrue(copy.pos.x < 30.0, "Seed $seed: ${copy.pos}")
        }
    }

    @Test
    fun `Director · an impossible squad is refused at once`() {
        for (men in listOf(-1, 0, DueSquad.MOST_MEN + 1)) {
            assertFailsWith<IllegalArgumentException> { due(1, soldier, listOf(soldier), men) }
        }
    }
}

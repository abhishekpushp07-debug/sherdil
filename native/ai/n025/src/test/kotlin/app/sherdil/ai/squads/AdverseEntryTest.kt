package app.sherdil.ai.squads

import app.sherdil.rules.Civilian
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Rng
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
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

/** Cases meant to break the entry rule and the arrivals. They came from N027 with the rule. */
class AdverseEntryTest {
    private val soldier = Vec2(200.0, 200.0)
    private val rules = Rules.BASE.withSquads().withArrivals()

    private fun field(vararg cover: Shape, civilians: List<Civilian> = emptyList()) = World(
        seed = 7, size = Size(400.0, 400.0), soldier = Soldier(0, soldier, Player.HP), nextId = 1_000,
        cover = cover.mapIndexed { index, shape -> Cover(1L + index, CoverKind.STONE_WALL_HIGH, shape, 1_000.0) },
        civilians = civilians,
    )

    private fun due(id: Long, caller: Vec2, entries: List<Vec2>, men: Int) = DueSquad(id, caller, entries, men, since = 0)


    private fun World.expect(caller: Vec2, entries: List<Vec2>, men: Int) = expectSquad(this, List(men) { FoeKind.BANDOOKCHI }, caller, entries)

    private val wall = Shape.Box(150.0, 180.0, 100.0, 1.0)

    @Test
    fun `Squad · the two limits hold to the millimetre`() {
        val hidden = field(wall)
        assertFalse(fairPoint(hidden, Vec2(200.0, 175.001)))
        assertTrue(fairPoint(hidden, Vec2(200.0, 175.0)))
        val open = field()
        assertFalse(fairPoint(open, Vec2(200.0, 50.0)))
        assertTrue(fairPoint(open, Vec2(200.0, 49.999)))
    }

    @Test
    fun `Squad · nobody the player could see ever arrives in five hundred random fields`() {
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
    fun `Squad · a man against a wall never makes it safe to appear in front of him`() {
        // He touches the wall, so he looks out through it although the line back is blocked.
        val world = field(Shape.Box(150.0, 199.0, 100.0, 1.0))
        assertFalse(fairPoint(world, Vec2(200.0, 150.0)))
    }

    @Test
    fun `Squad · nobody lands on a civilian`() {
        val entry = Vec2(200.0, 160.0)
        val world = field(wall, civilians = listOf(Civilian(500, entry)))
        world.expect(entry, listOf(entry), men = 1)
        rules.step(world, Input())
        assertEquals(1, world.foes.size)
        assertTrue(distance(world.foes[0].pos, entry) >= 0.7, "He stands inside the civilian")
    }

    @Test
    fun `Squad · a squad that must wait does not hold up the next one`() {
        val world = field(wall)
        val entry = Vec2(200.0, 160.0)
        val waiting = world.expect(entry, listOf(Vec2(200.0, 260.0)), men = 2)
        repeat(2) { world.expect(entry, listOf(entry), men = 2) }
        rules.step(world, Input())
        assertEquals(listOf(2L, 3L), world.events.filterIsInstance<Arrived>().map { it.squad })
        assertEquals(listOf(waiting), Squads.of(world).due)
        repeat(100) { rules.step(world, Input()) }
        assertEquals(4, world.foes.size)
    }

    @Test
    fun `Squad · a squad comes in whole or not at all`() {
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
    fun `Squad · nobody arrives after the run is over, and a dead man leaves room`() {
        val entry = Vec2(200.0, 160.0)
        val over = field(wall)
        over.status = Status.LOST
        over.expect(entry, listOf(entry), men = 1)
        rules.step(over, Input())
        assertTrue(over.foes.isEmpty())

        val world = field(wall)
        world.foes += Foe(600, FoeKind.PEHREDAR, entry, 0.0, Routine.Stand)
        world.expect(entry, listOf(entry), men = 1)
        rules.step(world, Input())
        assertEquals(entry, world.foes.last().pos)
    }

    @Test
    fun `Squad · the place is judged by where he is this tick, not the last`() {
        // At 25 m exactly; one step north by the soldier makes it too close.
        val entry = Vec2(200.0, 175.0)
        val world = field(wall)
        world.expect(entry, listOf(entry), men = 1)
        rules.step(world, Input(my = -1.0))
        assertTrue(world.soldier.pos.y < 200.0)
        assertTrue(world.foes.isEmpty() && world.events.none { it is Arrived })
    }

    @Test
    fun `Squad · a slope is judged from a standing man's eyes`() {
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
        // Low cover just before a soldier in a dip: he looks out over it, though a man at the edge of the bank cannot see him.
        fun dip(top: Shape) = Scenario(
            "dip", Size(400.0, 400.0), soldier,
            cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(150.0, 197.6, 100.0, 1.0))),
            zones = listOf(
                Zone(top, Surface.GROUND, ground = 2.9),
                Zone(Shape.Box(150.0, 197.0, 100.0, 2.0), Surface.GROUND, ground = 0.7),
            ),
        ).world(7)
        val edge = dip(Shape.Box(100.0, 144.0, 200.0, 31.0))
        // The bank goes on for 19 m towards the soldier.
        val back = dip(Shape.Box(100.0, 144.0, 200.0, 50.0))
        for (stance in Stance.entries) {
            edge.soldier.stance = stance
            assertFalse(fairPoint(edge, Vec2(200.0, 174.0)), "He only has to stand up, $stance")
            back.soldier.stance = stance
            assertTrue(fairPoint(back, Vec2(200.0, 174.0)), "The hill hides him, $stance")
        }
    }

    @Test
    fun `Squad · men arrive a body clear of cover and of each other, and the event names the entry`() {
        val entry = Vec2(200.0, 160.0)
        // A wall 0.2 m east of the entry, and a boulder 0.2 m from the place north of it.
        val world = field(wall, Shape.Box(200.2, 159.0, 0.4, 2.0), Shape.Circle(200.0, 156.8, 1.0))
        // He stands 0.5 m from the place to the west.
        world.foes += Foe(600, FoeKind.PEHREDAR, Vec2(197.5, 160.0), 80.0, Routine.Stand)
        world.expect(entry, listOf(entry), men = 5)
        rules.step(world, Input())
        val men = world.foes.drop(1)
        assertEquals(5, men.size)
        for (man in men) {
            assertTrue(man.pos.x <= 199.86 || man.pos.x >= 200.94 || man.pos.y !in 158.7..161.3, "In the wall: ${man.pos}")
            assertTrue(distance(man.pos, Vec2(200.0, 156.8)) >= 1.35, "In the boulder: ${man.pos}")
            assertTrue(distance(man.pos, world.foes[0].pos) >= 0.7, "On another man: ${man.pos}")
        }
        val open = field(wall)
        open.expect(entry, listOf(entry), men = 5)
        rules.step(open, Input())
        assertEquals(listOf(Arrived(1, entry)), open.events.filterIsInstance<Arrived>())
    }

    @Test
    fun `Squad · an impossible squad is refused at once`() {
        for (men in listOf(-1, 0, DueSquad.MOST_MEN + 1)) {
            assertFailsWith<IllegalArgumentException> { due(1, soldier, listOf(soldier), men) }
        }
    }
}

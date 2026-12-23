package app.sherdil.ai.squads

import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Deck
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Up
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EdgeEntryTest {
    private val size = 200.0

    /** Four high walls round the soldier, so every border is out of his sight. */
    private fun yard() = Scenario(
        "yard", Size(size, size), soldier = Vec2(100.0, 100.0),
        cover = listOf(
            Shape.Box(90.0, 90.0, 20.0, 1.0), Shape.Box(90.0, 109.0, 20.0, 1.0), Shape.Box(90.0, 90.0, 1.0, 20.0), Shape.Box(109.0, 90.0, 1.0, 20.0),
        ).map { ScenarioCover(CoverKind.BRICK_WALL, it) },
    ).world(1)

    /** An author may put an entry on the border itself, and even in a corner of the map. */
    @Test
    fun `Entry · nobody stands half outside the map`() {
        val entries = listOf(
            Vec2(0.0, 100.0), Vec2(size, 100.0), Vec2(100.0, size), Vec2(0.0, size), Vec2(size, size), Vec2(size, 0.0),
            Vec2(0.2, 100.0), Vec2(2.1, 100.0), Vec2(100.0, 198.0),
        )
        for (entry in entries) {
            val world = yard()
            val squad = expectSquad(world, List(6) { FoeKind.BANDOOKCHI }, entry, listOf(entry))
            val spots = assertNotNull(fairEntry(world, squad), "Nobody can enter at $entry")
            assertEquals(6, spots.size)
            for (spot in spots) {
                val room = minOf(minOf(spot.x, size - spot.x), minOf(spot.y, size - spot.y))
                assertTrue(room >= BODY_RADIUS - 1e-6, "A man at $spot is $room m from the border, entry $entry")
                assertTrue(distance(spot, entry) <= 2 * APART + 1.0)
            }
            arrive(world, squad, spots)
            assertEquals(6, world.foes.size)
        }
        // A place that is already clear of the border stays where the author put it.
        val world = yard()
        assertEquals(Vec2(150.0, 100.0), fairEntry(world, expectSquad(world, listOf(FoeKind.DHAAVA), Vec2(0.0, 0.0), listOf(Vec2(150.0, 100.0))))!!.single())
        assertEquals(false, fits(world, Vec2(0.1, 100.0)))
        // An entry outside the map is a mistake, not a place to move inwards.
        assertNull(fairEntry(world, expectSquad(world, listOf(FoeKind.DHAAVA), Vec2(0.0, 0.0), listOf(Vec2(-5.0, 100.0)))))
    }

    @Test
    fun `Entry · an entry whose first place is inside cover is refused`() {
        // The entry itself is free, but no man fits before he is in the crate.
        val crate = ScenarioCover(CoverKind.CRATE, Shape.Box(0.2, 99.5, 1.0, 1.0))
        val scenario = Scenario("crate", Size(size, size), soldier = Vec2(100.0, 100.0), cover = listOf(crate))
        fun problems(y: Double) = SquadPlan(entries = listOf(EntryPoint(1, Vec2(0.0, y), EntryKind.EDGE))).problems(scenario)
        assertEquals(listOf("Entry 1 is inside cover"), problems(100.0))
        assertEquals(emptyList(), problems(103.0))
    }

    @Test
    fun `Entry · a map that is not square has its own borders, and there is room along them`() {
        assertEquals(Vec2(100.0, 249.65), insideBorder(Size(200.0, 250.0), Vec2(100.0, 250.0)))
        assertEquals(Vec2(199.65, 0.35), insideBorder(Size(200.0, 250.0), Vec2(200.0, 0.0)))
        // Two metres to either side along each border a man fits just as well.
        val world = Scenario("free", Size(200.0, 250.0), soldier = Vec2(100.0, 125.0)).world(1)
        val along = listOf(Vec2(100.0, 0.0) to 2, Vec2(100.0, 250.0) to 2, Vec2(0.0, 100.0) to 0, Vec2(200.0, 100.0) to 0)
        for ((border, direction) in along) for (side in listOf(direction, direction + 4)) {
            val at = beside(insideBorder(world.size, border), APART, side)
            assertTrue(fits(world, at), "$border, $side: $at")
        }
    }

    @Test
    fun `Entry · an entry in a thin wall along the border is refused too`() {
        val wall = ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(0.0, 90.0, 0.3, 20.0))
        val scenario = Scenario("thin", Size(200.0, 200.0), soldier = Vec2(100.0, 100.0), cover = listOf(wall))
        assertEquals(listOf("Entry 1 is inside cover"), SquadPlan(entries = listOf(EntryPoint(1, Vec2(0.1, 100.0), EntryKind.EDGE))).problems(scenario))
    }

    @Test
    fun `Entry · nobody comes in inside a stair or a solid platform`() {
        // The stair ends at a solid platform. The roof beside it is hollow, and there is room below it.
        val stair = Deck.Stair(Shape.Box(150.0, 94.0, 1.3, 5.1), Up.SOUTH, foot = 0.0, head = 3.0, treads = 17)
        val platform = Deck.Floor(Shape.Box(150.0, 99.1, 1.3, 3.0), height = 3.0, solid = true)
        val roof = Deck.Floor(Shape.Box(151.3, 99.1, 6.0, 6.0), height = 3.0)
        fun yard(vararg decks: Deck) = Scenario(
            "stair", Size(size, size), soldier = Vec2(100.0, 100.0), decks = decks.toList(),
            cover = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(120.0, 60.0, 1.0, 80.0))),
        )
        val entry = Vec2(148.0, 100.0)
        fun spots(scenario: Scenario) = scenario.world(1).let { world -> fairEntry(world, expectSquad(world, List(6) { FoeKind.BANDOOKCHI }, entry, listOf(entry))) }
        fun inside(at: Vec2) = at.x in 150.0 - BODY_RADIUS..151.3 + BODY_RADIUS && at.y in 94.0 - BODY_RADIUS..102.1 + BODY_RADIUS

        assertTrue(assertNotNull(spots(yard())).any(::inside), "Without the stair somebody stands there")
        val built = yard(stair, platform, roof)
        assertTrue(assertNotNull(spots(built)).none(::inside))
        val world = built.world(1)
        assertEquals(listOf(false, false, false, true, true), listOf(Vec2(150.6, 96.0), Vec2(150.6, 100.0), Vec2(149.8, 100.0), Vec2(149.6, 100.0), Vec2(154.0, 102.0)).map { fits(world, it) })

        // An entry there would never let anybody in, so its author hears of it.
        fun problems(at: Vec2) = SquadPlan(entries = listOf(EntryPoint(1, at, EntryKind.DOOR))).problems(built)
        for (at in listOf(Vec2(150.6, 96.0), Vec2(150.6, 100.0))) assertEquals(listOf("Entry 1 is inside a stair or a platform"), problems(at))
        for (at in listOf(entry, Vec2(154.0, 102.0))) assertEquals(emptyList(), problems(at))
    }
}

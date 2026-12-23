package app.sherdil.ai.squads

import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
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
}

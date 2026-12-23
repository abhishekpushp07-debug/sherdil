package app.sherdil.ai.minds

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.damageCover
import app.sherdil.rules.distance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SearchTest {
    private val last = Vec2(30.0, 30.0)

    /** He comes from the north. */
    private val searcher = Vec2(30.0, 10.0)

    private fun ground(vararg cover: Shape): World = field(searcher).also { world -> cover.forEach { world.addCover(CoverKind.CRATE, it) } }

    private fun crate(x: Double, y: Double) = Shape.Box(x - 0.5, y - 0.5, 1.0, 1.0)

    @Test
    fun `States · search points spread from the last place`() {
        val crates = listOf(Vec2(42.0, 30.0), Vec2(34.0, 30.0), Vec2(30.0, 38.0), Vec2(20.0, 30.0), Vec2(30.0, 24.0))
        val world = ground(*crates.map { crate(it.x, it.y) }.toTypedArray())
        val points = searchPoints(world, last, searcher)
        assertEquals(last, points.first())
        assertEquals(6, points.size)
        val ways = points.map { distance(last, it) }
        assertEquals(ways.sorted(), ways, "The nearest comes first")
        for (point in points) assertTrue(fits(point, world.size, world.cover.asSequence().map { it.shape }), "No body fits at $point")
        for (crate in crates) {
            val behind = points.drop(1).single { distance(it, crate) < 1.6 }
            assertTrue(distance(searcher, behind) > distance(searcher, crate) + 0.8, "$behind is not behind $crate")
        }
    }

    @Test
    fun `Search · from the other side he looks behind the other side`() {
        val world = ground(crate(33.0, 30.0))
        val north = searchPoints(world, last, searcher)[1]
        val south = searchPoints(world, last, Vec2(30.0, 50.0))[1]
        assertTrue(north.y > 30.5 && south.y < 29.5, "$north and $south")
    }

    @Test
    fun `Search · only cover within twenty metres counts, and never more than six points`() {
        // A crate begins half a metre before its middle.
        assertEquals(2, searchPoints(ground(crate(50.4, 30.0)), last, searcher).size)
        assertEquals(1, searchPoints(ground(crate(50.6, 30.0)), last, searcher).size)
        assertEquals(listOf(last), searchPoints(ground(), last, searcher))
        val many = ground(*Array(12) { crate(20.0 + 3 * (it % 4), 26.0 + 4 * (it / 4)) })
        assertEquals(6, searchPoints(many, last, searcher).size)
    }

    @Test
    fun `Search · nobody is sent where no body fits`() {
        // Behind this crate stands a wall, behind the next is the edge of the map, and the third is gone.
        assertEquals(listOf(last), searchPoints(ground(crate(30.0, 34.0), Shape.Box(28.0, 34.6, 4.0, 1.0)), last, searcher).filter { it.y < 35.0 })
        val edge = Vec2(30.0, 55.0)
        assertEquals(listOf(edge), searchPoints(ground(crate(30.0, 59.4)), edge, searcher))
        val world = ground(crate(33.0, 30.0))
        damageCover(world, world.cover.single().id, 1000.0)
        assertEquals(listOf(last), searchPoints(world, last, searcher))
    }

    @Test
    fun `Search · a long wall is searched where he was seen, not in its middle`() {
        val world = ground(Shape.Box(26.0, 33.0, 33.0, 0.5))
        val behind = searchPoints(world, last, searcher)[1]
        assertTrue(distance(behind, last) < 5.0, "$behind")
        assertTrue(behind.y > 33.5)
    }

    @Test
    fun `Search · pieces that stand side by side are one place to look`() {
        val world = ground(crate(30.0, 34.0), crate(31.0, 34.0))
        assertEquals(2, searchPoints(world, last, searcher).size)
    }
}

package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals

/** ZoneTerrain finds a zone through its grid. Here the answers are compared with a plain walk through the list. */
class ZoneGridTest {
    private val rng = Rng(11L)

    private fun shape(size: Double, thin: Boolean): Shape {
        val x = rng.between(-0.1 * size, size)
        val y = rng.between(-0.1 * size, size)
        return when {
            rng.next() < 0.3 -> Shape.Circle(x, y, rng.between(0.01, size / 4))
            thin -> Shape.Box(0.0, y, size, rng.between(0.01, 0.5))
            // Whole metres, so that edges meet and lie on the lines of the grid.
            rng.next() < 0.5 -> Shape.Box(x.toInt().toDouble(), y.toInt().toDouble(), 1.0 + rng.between(0.0, 9.0).toInt(), 1.0 + rng.between(0.0, 9.0).toInt())
            else -> Shape.Box(x, y, rng.between(0.01, size / 3), rng.between(0.01, size / 3))
        }
    }

    /** Every zone has a height of its own, so a wrong zone cannot hide. */
    private fun zones(shapes: List<Shape>) = shapes.mapIndexed { index, shape ->
        Zone(shape, Surface.entries[index % Surface.entries.size], ground = index + 1.0, ceiling = if (index % 3 == 0) 2.0 + index else null)
    }

    private fun near(value: Double) = listOf(value, Math.nextUp(value), Math.nextDown(value), value + 0.3, value - 0.3)

    /** The corners, the edges and the hair beside them, random places, and what is no place at all. */
    private fun places(shapes: List<Shape>, size: Double) = sequence {
        for (shape in shapes) {
            val (west, north, east, south) = shape.bounds
            val middle = Vec2((west + east) / 2, (north + south) / 2)
            for (x in near(west) + near(east) + middle.x) for (y in near(north) + near(south) + middle.y) yield(Vec2(x, y))
        }
        repeat(500) { yield(Vec2(rng.between(-0.3 * size, 1.3 * size), rng.between(-0.3 * size, 1.3 * size))) }
        val odd = listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.MAX_VALUE, -Double.MAX_VALUE, 1e10, -1e10, 0.0, -0.0)
        for (x in odd) for (y in odd) yield(Vec2(x, y))
    }

    private fun compare(name: String, shapes: List<Shape>, size: Double): Int {
        val zones = zones(shapes)
        val terrain = ZoneTerrain(zones)
        var found = 0
        for (at in places(shapes, size)) {
            val plain = zones.firstOrNull { at in it.shape }
            if (plain != null) found++
            assertEquals(plain?.ground ?: 0.0, terrain.height(at), "$name: height at $at")
            assertEquals(plain?.surface ?: Surface.GROUND, terrain.surface(at), "$name: surface at $at")
            assertEquals(plain?.ceiling, terrain.ceiling(at), "$name: ceiling at $at")
        }
        return found
    }

    @Test
    fun `The grid finds the zone that a walk through the list finds`() {
        var found = 0
        for (map in 0 until 300) {
            val size = listOf(8.0, 60.0, 300.0, 2_000.0)[map % 4]
            found += compare("map $map", List(listOf(1, 5, 20, 90)[map / 4 % 4]) { shape(size, thin = map % 3 == 0) }, size)
        }
        assertEquals(true, found > 100_000, "Too few places lie in a zone: $found")
    }

    @Test
    fun `Zones that no map should have are answered as before`() {
        val sound = List(12) { shape(60.0, thin = false) }
        val odd = listOf(
            Shape.Box(0.0, 0.0, Double.POSITIVE_INFINITY, 5.0), Shape.Box(Double.NaN, 0.0, 5.0, 5.0), Shape.Box(5.0, 5.0, -3.0, 2.0),
            Shape.Box(-1e300, -1e300, 2e300, 2e300), Shape.Box(3.0, 3.0, 0.0, 0.0), Shape.Circle(3.0, 3.0, -2.0),
            Shape.Circle(4.0, 4.0, Double.NaN), Shape.Circle(4.0, 4.0, 1e200), Shape.Circle(5.0, 5.0, 0.0), Shape.Box(0.0, 0.0, 9e6, 9e6),
        )
        for (one in odd) for (index in listOf(0, 6, 12)) compare("$one at $index", sound.take(index) + one + sound.drop(index), 60.0)
        compare("all", odd + sound, 60.0)
        compare("none", emptyList(), 60.0)
        compare("many large ones", List(3_000) { Shape.Box(0.0, 0.0, 1.0 + it, 1.0 + it) }.takeLast(40) + sound, 60.0)
    }

    @Test
    fun `A place on the rim of a circle is found although its edge is rounded`() {
        var beyond = 0
        for (round in 0 until 2_000) {
            // The rim touches a line between two cells.
            val line = 1.0 + rng.below(50)
            val radius = rng.between(0.1, 5.0)
            val shapes = listOf(Shape.Box(0.0, 0.0, 0.5, 0.5), Shape.Circle(line + radius, 10.0, radius))
            val rim = Vec2(Math.nextDown(shapes[1].bounds[0]), 10.0)
            if (rim in shapes[1]) beyond++
            assertEquals(if (rim in shapes[1]) 2.0 else 0.0, ZoneTerrain(zones(shapes)).height(rim), "Circle $shapes at $rim")
        }
        assertEquals(true, beyond > 20, "Too few places lie beyond the rounded edge: $beyond")
    }
}

package app.sherdil.ai.fight

import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Rng
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.contains
import app.sherdil.rules.damageCover
import app.sherdil.rules.distance
import app.sherdil.rules.fitsIn
import app.sherdil.rules.minus
import app.sherdil.rules.slide
import kotlin.math.abs
import kotlin.math.round
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class GridTest {
    /** Metres of free ground round a point, measured without the grid. */
    private fun World.room(at: Vec2): Double {
        val gaps = cover.map { piece ->
            when (val shape = piece.shape) {
                is Shape.Circle -> distance(at, Vec2(shape.x, shape.y)) - shape.r
                is Shape.Box -> distance(at, Vec2(at.x.coerceIn(shape.x, shape.x + shape.w), at.y.coerceIn(shape.y, shape.y + shape.h)))
            }
        }
        return (gaps + listOf(at.x, at.y, size.w - at.x, size.h - at.y)).min()
    }

    private fun World.roomAlong(from: Vec2, to: Vec2) = (0..200).minOf { room(between(from, to, it / 200.0)) }

    /** A small map of odd size. Its cover stands anywhere, on whole metres or on whole steps of 5 cm. */
    private fun random(seed: Long): World {
        val rng = Rng(seed)
        val size = Size(rng.between(6.0, 16.0), rng.between(6.0, 16.0))
        fun place(most: Double) = rng.between(1.0, most).let { if (rng.next() < 0.33) it else if (rng.next() < 0.5) round(it) else round(it * 20) / 20 }
        val cover = List(2 + rng.below(8)) {
            val x = place(size.w - 4)
            val y = place(size.h - 4)
            val thin = rng.between(0.05, 0.5)
            val long = rng.between(0.2, 2.9)
            when (rng.below(3)) {
                0 -> CoverKind.TREE to Shape.Circle(x + 1, y + 1, rng.between(0.1, 0.9))
                1 -> CoverKind.BRICK_WALL to Shape.Box(x, y, thin, long)
                else -> CoverKind.BRICK_WALL to Shape.Box(x, y, long, thin)
            }
        }
        return map(size.w, size.h, *cover.filter { it.second.fitsIn(size) && Vec2(0.5, 0.5) !in it.second }.toTypedArray())
    }

    @Test
    fun `Nav · every open cell and every step agrees with the feet of the engine`() {
        var steps = 0
        var refused = 0
        for (seed in 1L..60L) {
            val world = random(seed)
            val grid = gridOf(world)
            for (cell in 0 until grid.cells) {
                val at = grid.centre(cell)
                val column = cell % grid.columns
                val row = cell / grid.columns
                val room = world.room(at)
                if (abs(room - BODY_RADIUS) > 1e-5) assertEquals(room > BODY_RADIUS, grid.isOpen(column, row), "seed $seed at $at with $room m")
                for (way in 0 until 8) {
                    val x = column + STEP_X[way]
                    val y = row + STEP_Y[way]
                    val end = Vec2(x + 0.5, y + 0.5)
                    val cut = !grid.isOpen(x, row) || !grid.isOpen(column, y)
                    if (grid.leads(cell, way)) {
                        steps++
                        assertTrue(grid.isOpen(column, row) && grid.isOpen(x, y) && !cut, "seed $seed: $at to $end")
                        assertTrue(grid.leads(grid.neighbour(cell, way), (way + 4) % 8), "seed $seed: $at to $end has no way back")
                        assertTrue(distance(slide(world, at, end - at).end, end) < 1e-4, "seed $seed: he sticks between $at and $end")
                    } else if (grid.isOpen(column, row) && grid.isOpen(x, y)) {
                        refused++
                        assertTrue(cut || world.roomAlong(at, end) < BODY_RADIUS + 1e-3, "seed $seed: $at to $end is refused for nothing")
                    }
                }
            }
            val rng = Rng(seed + 9000)
            repeat(200) {
                val from = Vec2(rng.between(-0.5, world.size.w + 0.5), rng.between(-0.5, world.size.h + 0.5))
                val to = if (it % 10 == 0) from else Vec2(rng.between(0.0, world.size.w), rng.between(0.0, world.size.h))
                val room = world.roomAlong(from, to)
                if (room < BODY_RADIUS - 1e-3) assertFalse(grid.clear(from, to), "seed $seed: $from to $to with $room m")
                // The room is measured every few centimetres, so a line may pass a little closer than measured.
                if (room > BODY_RADIUS + 0.03) assertTrue(grid.clear(from, to), "seed $seed: $from to $to with $room m")
            }
        }
        assertTrue(steps > 25_000 && refused > 500, "$steps steps and $refused refused")
    }

    @Test
    fun `Nav · exactly enough room is enough`() {
        for (column in 1 until 40) {
            val grid = gridOf(map(45.0, 6.0, CoverKind.BRICK_WALL to Shape.Box(column + 0.5 - BODY_RADIUS - 0.2, 2.0, 0.2, 2.0)))
            assertTrue(grid.isOpen(column, 3), "column $column")
        }
    }

    @Test
    fun `Nav · copies of a world keep their own cover`() {
        val one = map(12.0, 9.0, CoverKind.CRATE to Shape.Box(3.0, 3.0, 1.0, 1.0), CoverKind.CRATE to Shape.Box(7.0, 3.0, 1.0, 1.0))
        Fighting.attach(one).refresh(one)
        val two = one.copy()
        val (left, right) = one.cover.map { it.id }
        one.removeCover(left)
        one.addCover(CoverKind.ROCK, Shape.Box(5.0, 6.0, 1.0, 1.0))
        two.removeCover(right)
        two.addCover(CoverKind.ROCK, Shape.Box(9.0, 6.0, 1.0, 1.0))
        for (world in listOf(one, two)) Fighting.attach(world).refresh(world)
        fun open(world: World) = listOf(3 to 3, 7 to 3, 5 to 6, 9 to 6).map { (column, row) -> gridOf(world).isOpen(column, row) }
        assertEquals(listOf(true, false, false, true), open(one))
        assertEquals(listOf(false, true, true, false), open(two))
    }

    @Test
    fun `Nav · cover with numbers out of order comes and goes unmistaken`() {
        val rocks = listOf(50L to 3.0, 5L to 7.0).map { (id, x) -> ScenarioCover(CoverKind.ROCK, Shape.Box(x, 3.0, 1.0, 1.0), id) }
        val world = Scenario("test", Size(12.0, 9.0), Vec2(0.5, 0.5), rocks).world(seed = 1)
        fun refreshed() = Fighting.attach(world).run { refresh(world); gridOf(world) }
        val first = refreshed()
        assertSame(first, refreshed())
        world.removeCover(5)
        assertFalse(first.lacks(world), "A piece that goes blocks nobody")
        assertFalse(first.matches(world))
        assertTrue(refreshed().isOpen(7, 3))
        world.addCover(CoverKind.ROCK, Shape.Box(5.0, 5.0, 1.0, 1.0))
        assertTrue(first.lacks(world))
        assertFalse(refreshed().isOpen(5, 5))
        for (piece in world.cover.toList()) world.removeCover(piece.id)
        assertTrue(refreshed().isOpen(3, 3) && refreshed().isOpen(5, 5))
        assertSame(refreshed(), refreshed())
    }

    @Test
    fun `Nav · a crate damaged before anybody looks still closes its cell`() {
        val world = map(12.0, 9.0, CoverKind.CRATE to Shape.Box(3.0, 3.0, 1.0, 1.0))
        damageCover(world, world.piece(CoverKind.CRATE).id, 1.0)
        assertFalse(gridOf(world).isOpen(3, 3))
    }
}

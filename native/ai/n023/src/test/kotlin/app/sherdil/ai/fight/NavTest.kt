package app.sherdil.ai.fight

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.damageCover
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class NavTest {
    private fun Grid.closed() = (0 until rows).flatMap { row -> (0 until columns).filter { !isOpen(it, row) }.map { it to row } }.toSet()

    @Test
    fun `Nav · cells under cover are closed`() {
        val world = map(20.0, 20.0, CoverKind.BRICK_WALL to Shape.Box(5.0, 4.0, 1.0, 6.0), CoverKind.CRATE to Shape.Box(12.0, 12.0, 1.0, 1.0))
        val wall = (4..9).map { 5 to it }.toSet()
        val grid = gridOf(world)
        assertEquals(20 to 20, grid.columns to grid.rows)
        assertEquals(wall + (12 to 12), grid.closed())
        assertSame(grid, gridOf(world), "The grid is built once while the cover stays")

        val crate = world.piece(CoverKind.CRATE)
        damageCover(world, crate.id, crate.hp - 1)
        assertSame(grid, gridOf(world), "Damage alone opens nothing")
        damageCover(world, crate.id, 1.0)
        assertEquals(wall, gridOf(world).closed())

        // One piece goes and another comes before anybody asks again.
        world.removeCover(world.piece(CoverKind.BRICK_WALL).id)
        world.addCover(CoverKind.ROCK, Shape.Circle(3.5, 3.5, 0.5))
        assertEquals(setOf(3 to 3), gridOf(world).closed())
    }

    @Test
    fun `Nav · a cell closes when a body in its middle would touch cover or leave the map`() {
        // A body reaches 0.35 m from its middle, so 0.36 m of room is enough and 0.34 m is not.
        val world = map(10.3, 10.0, CoverKind.TIN_SHEET to Shape.Box(2.86, 5.0, 0.3, 1.0), CoverKind.TIN_SHEET to Shape.Box(6.84, 5.0, 0.3, 1.0))
        val grid = gridOf(world)
        assertTrue(grid.isOpen(2, 5) && grid.isOpen(7, 5))
        assertFalse(grid.isOpen(3, 5) || grid.isOpen(6, 5))
        assertFalse(grid.isOpen(10, 0), "The last 0.3 m of map is too narrow to stand on")
        assertFalse(grid.isOpen(-1, 0) || grid.isOpen(0, 10))
    }

    @Test
    fun `Nav · a thin sheet between two open cells cannot be walked through`() {
        val world = map(10.0, 10.0, CoverKind.TIN_SHEET to Shape.Box(4.95, 4.0, 0.1, 2.0))
        val grid = gridOf(world)
        assertTrue(grid.isOpen(4, 5) && grid.isOpen(5, 5))
        assertFalse(grid.clear(Vec2(4.5, 5.5), Vec2(5.5, 5.5)))
        assertTrue(grid.clear(Vec2(4.5, 5.5), Vec2(4.5, 1.5)))
    }
}

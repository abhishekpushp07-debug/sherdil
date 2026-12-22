package app.sherdil.ai.fight

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Rng
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.between
import app.sherdil.rules.damageCover
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.slide
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class NavTest {
    private fun Grid.closed() = (0 until rows).flatMap { row -> (0 until columns).filter { !isOpen(it, row) }.map { it to row } }.toSet()

    @Test
    fun `Nav · cells under cover are closed`() {
        val world = map(20.0, 20.0, CoverKind.BRICK_WALL to Shape.Box(5.0, 4.0, 1.0, 6.0), CoverKind.CRATE to Shape.Box(12.0, 12.0, 1.0, 1.0))
        Fighting.attach(world).refresh(world)
        val wall = (4..9).map { 5 to it }.toSet()
        val grid = gridOf(world)
        assertEquals(20 to 20, grid.columns to grid.rows)
        assertEquals(wall + (12 to 12), grid.closed())
        assertSame(grid, gridOf(world), "The grid is built once while the cover stays")

        val crate = world.piece(CoverKind.CRATE)
        damageCover(world, crate.id, crate.hp - 1)
        Fighting.attach(world).refresh(world)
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

    @Test
    fun `Nav · a thin tree on a corner blocks the steps past it`() {
        val grid = gridOf(map(10.0, 7.0, CoverKind.TREE to Shape.Circle(5.0, 4.0, 0.2)))
        assertTrue(listOf(4 to 3, 5 to 3, 4 to 4, 5 to 4).all { (column, row) -> grid.isOpen(column, row) })
        fun leads(way: Int) = grid.leads(3 * grid.columns + 4, way)
        assertFalse(leads(1), "The slanted step runs into the trunk")
        assertFalse(leads(0) || leads(2), "Half a metre is less than the trunk and the man need")
        assertTrue(leads(4) && leads(6))
    }

    @Test
    fun `Nav · asking for the grid changes nothing in the world`() {
        val world = map(10.0, 10.0, CoverKind.CRATE to Shape.Box(5.0, 5.0, 1.0, 1.0))
        val before = world.fingerprint()
        gridOf(world)
        Fighting.of(world)
        assertEquals(before, world.fingerprint())
    }

    @Test
    fun `Nav · a path goes round a wall`() {
        val from = Vec2(4.5, 2.5)
        val to = Vec2(4.5, 17.5)
        val gap = map(20.0, 20.0, CoverKind.BRICK_WALL to Shape.Box(0.0, 9.0, 14.0, 1.0), CoverKind.BRICK_WALL to Shape.Box(15.0, 9.0, 5.0, 1.0))
        val path = assertNotNull(findPath(gridOf(gap), from, to))
        assertEquals(from to to, path.points.first() to path.points.last())
        assertTrue(path.points.zipWithNext().any { (a, b) -> a.y < 9 && b.y > 10 && a.x == 14.5 && b.x == 14.5 }, "${path.points}")
        assertWalkable(gap, path)
        assertEquals(path.points, findPath(gridOf(gap), from, to)?.points)

        val sealed = map(20.0, 20.0, CoverKind.BRICK_WALL to Shape.Box(0.0, 9.0, 20.0, 0.1))
        assertNull(findPath(gridOf(sealed), from, to))
        assertNull(findPath(gridOf(gap), from, Vec2(4.5, 9.5)), "Nobody can stand inside the wall")
        assertNull(findPath(gridOf(gap), from, Vec2(4.5, 20.5)), "Nor outside the map")
    }

    @Test
    fun `Nav · a path keeps only its corners`() {
        val world = map(20.0, 20.0, CoverKind.BRICK_WALL to Shape.Box(5.0, 9.0, 10.0, 1.0))
        assertEquals(listOf(Vec2(2.5, 1.5), Vec2(2.5, 18.5)), findPath(gridOf(world), Vec2(2.5, 1.5), Vec2(2.5, 18.5))?.points)
        assertEquals(0.0, findPath(gridOf(world), Vec2(2.5, 1.5), Vec2(2.5, 1.5))?.metres)
        val round = assertNotNull(findPath(gridOf(world), Vec2(10.0, 8.0), Vec2(10.0, 11.0)))
        assertTrue(round.points.size <= 6, "${round.points}")
    }

    /** The true shortest way over the grid, found by trying every cell again and again. */
    private fun shortest(grid: Grid, from: Int, to: Int): Double? {
        val best = DoubleArray(grid.cells) { Double.MAX_VALUE }
        best[from] = 0.0
        do {
            var better = false
            for (cell in 0 until grid.cells) if (best[cell] < Double.MAX_VALUE) for (way in 0 until 8) if (grid.leads(cell, way)) {
                val next = grid.neighbour(cell, way)
                val metres = best[cell] + distance(grid.centre(cell), grid.centre(next))
                if (metres < best[next] - 1e-9) {
                    best[next] = metres
                    better = true
                }
            }
        } while (better)
        return best[to].takeIf { it < Double.MAX_VALUE }
    }

    @Test
    fun `Nav · every path on two hundred random maps is walkable and as short as the grid allows`() {
        var found = 0
        var none = 0
        for (seed in 1L..200L) {
            val world = randomMap(seed)
            val grid = gridOf(world)
            val rng = Rng(seed)
            val open = (0 until grid.cells).filter { grid.isOpen(it % grid.columns, it / grid.columns) }
            repeat(3) {
                val from = rng.pick(open)
                val to = rng.pick(open)
                val best = shortest(grid, from, to)
                val path = findPath(grid, grid.centre(from), grid.centre(to))
                // A man may squeeze out through a gap that the cells cannot show, so a path without a best one is fine.
                if (path != null) assertWalkable(world, path)
                if (path == null) none++
                if (best != null) {
                    assertNotNull(path, "seed $seed from $from to $to")
                    found++
                    // A slanted step counts as 99 parts of 70, which is a little under 0.01 percent too long.
                    assertTrue(path.metres <= best * 1.0001, "seed $seed: ${path.metres} m instead of $best m")
                }
            }
        }
        assertTrue(found >= 300 && none >= 20, "$found found and $none sealed off")
    }

    @Test
    fun `Nav · a man pressed against cover walks from any place to any other`() {
        var checked = 0
        for (seed in 1L..200L) {
            val world = randomMap(seed)
            val grid = gridOf(world)
            val rng = Rng(seed)
            fun place(): Vec2 {
                // Walk him blindly until he is stopped, so he ends flush against something.
                var at = generateSequence { Vec2(rng.between(1.0, 26.0), rng.between(1.0, 23.0)) }.first { grid.clear(it, it) }
                val way = Vec2(rng.between(-1.0, 1.0), rng.between(-1.0, 1.0))
                for (step in 1..20) {
                    val moved = slide(world, at, way)
                    at = moved.end
                    if (moved.bumped) break
                }
                return at
            }
            val path = findPath(grid, place(), place()) ?: continue
            assertWalkable(world, path)
            checked++
        }
        assertTrue(checked >= 80, "$checked")
    }

    /** Map authors must know this: a doorway of 1.7 m always lets a man through, and a narrower one only when it lines up with the cells. */
    @Test
    fun `Nav · a doorway of one metre seventy works wherever it stands`() {
        fun passes(door: Double, at: Double): Boolean {
            val world = map(20.0, 9.0, CoverKind.HUT_WALL to Shape.Box(0.0, 4.4, at, 0.2), CoverKind.HUT_WALL to Shape.Box(at + door, 4.4, 20 - at - door, 0.2))
            return findPath(gridOf(world), Vec2(3.5, 1.5), Vec2(3.5, 7.5)) != null
        }
        for (step in 0..40) assertTrue(passes(1.7, 9 + step / 40.0), "door at ${9 + step / 40.0}")
        assertTrue(passes(1.0, 9.0))
        assertFalse(passes(1.0, 9.5))
        assertFalse(passes(0.6, 9.2), "A man is 0.7 m wide")
    }

    @Test
    fun `Nav · a slanted step never cuts past a closed cell, even with room to spare`() {
        // The pole closes its cell but stands a metre from the slant beside it.
        val grid = gridOf(map(10.0, 10.0, CoverKind.TREE to Shape.Circle(5.8, 3.3, 0.1)))
        assertFalse(grid.isOpen(5, 3))
        assertTrue(grid.clear(Vec2(4.5, 3.5), Vec2(5.5, 4.5)))
        assertFalse(grid.leads(3 * 10 + 4, 1))
        assertTrue(grid.leads(4 * 10 + 4, 0))
    }

    @Test
    fun `Nav · changing the grid near one piece equals building it all again`() {
        for (seed in 1L..30L) {
            val world = randomMap(seed)
            val rng = Rng(seed)
            var grid = Grid(world.size, world.cover)
            repeat(20) {
                repeat(rng.below(3)) { world.removeCover(rng.pick(world.cover).id) }
                if (rng.next() < 0.5) world.addCover(CoverKind.CRATE, Shape.Box(rng.between(1.0, 25.0), rng.between(0.0, 22.0), rng.between(0.1, 2.0), rng.between(0.1, 2.0)))
                grid = grid.changed(world.cover)
                val whole = Grid(world.size, world.cover)
                val numbers = mutableSetOf<Pair<Int, Int>>()
                for (cell in 0 until grid.cells) {
                    assertEquals(whole.isOpen(cell % grid.columns, cell / grid.columns), grid.isOpen(cell % grid.columns, cell / grid.columns))
                    for (way in 0 until 8) assertEquals(whole.leads(cell, way), grid.leads(cell, way), "seed $seed cell $cell way $way")
                    numbers += whole.area(cell) to grid.area(cell)
                }
                assertEquals(numbers.size, numbers.map { it.first }.toSet().size, "One area was split in two")
                assertEquals(numbers.size, numbers.map { it.second }.toSet().size, "Two areas were taken for one")
            }
        }
    }

    private val start = Vec2(5.5, 10.5)
    private val end = Vec2(25.5, 10.5)
    private val watcher = Vec2(15.5, 2.5)

    /** Twenty metres in plain view of the watcher, or round the back of a block of rock that hides a man. */
    private fun block(depth: Double) = map(31.0, 40.0, CoverKind.STONE_WALL_HIGH to Shape.Box(7.0, 11.0, 17.0, depth))

    /** How long the way round the back is when nothing else is left. */
    private fun roundTheBack(depth: Double, to: Vec2): Double {
        val world = block(depth)
        world.addCover(CoverKind.STONE_WALL_HIGH, Shape.Box(15.0, 0.0, 1.0, 11.0))
        return assertNotNull(findPath(gridOf(world), start, to)).metres
    }

    @Test
    fun `Nav · a covered path wins under half again longer`() {
        val ratios = mutableListOf<Double>()
        for (depth in 1..9) for (extra in 0..20) {
            val to = Vec2(end.x + extra / 5.0, end.y)
            val world = block(depth.toDouble())
            val path = assertNotNull(coveredPath(world, start, to, watcher))
            assertWalkable(world, path)
            val ratio = roundTheBack(depth.toDouble(), to) / (to.x - start.x)
            ratios += ratio
            val covered = path.points.any { it.y > 11 + depth }
            if (covered) assertTrue(path.metres < 1.5 * (to.x - start.x), "The hidden way is $ratio times as long")
            // Two paths over the same cells can differ by a few centimetres at their ends.
            else assertTrue(ratio > 1.49, "The hidden way is only $ratio times as long")
            if (!covered) assertEquals(to.x - start.x, path.metres, 1e-9)
        }
        for (wanted in listOf(1.4, 1.49, 1.51, 1.6)) assertTrue(ratios.any { it in wanted - 0.01..wanted + 0.01 }, "No case near $wanted: $ratios")
    }

    @Test
    fun `Nav · he hides from the place he knows and not from the real soldier`() {
        val world = block(2.0)
        val hidden = coveredPath(world, start, end, watcher)?.points
        world.soldier.pos = Vec2(15.5, 30.5)
        assertEquals(hidden, coveredPath(world, start, end, watcher)?.points)
        // Seen from the south, the straight way along the north face is the hidden one.
        assertEquals(listOf(start, end), coveredPath(world, start, end, Vec2(15.5, 14.0))?.points)
    }

    @Test
    fun `Nav · low cover does not hide a running man, so he takes the short way`() {
        val low = map(31.0, 40.0, CoverKind.SANDBAG_WALL to Shape.Box(7.0, 11.0, 17.0, 2.0))
        assertEquals(listOf(start, end), coveredPath(low, start, end, watcher)?.points)
        val none = map(31.0, 40.0)
        assertEquals(listOf(start, end), coveredPath(none, start, end, watcher)?.points)
    }
}

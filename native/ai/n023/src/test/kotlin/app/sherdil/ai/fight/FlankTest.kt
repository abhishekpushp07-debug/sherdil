package app.sherdil.ai.fight

import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rng
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.minus
import app.sherdil.rules.between
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.headingOf
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FlankTest {
    /** Metres of the path that lie in front of a man who looks that way, 60 degrees to each side. */
    private fun ahead(path: Path, avoid: Avoid, reach: Double) = (0..(path.metres * 10).toInt()).map { path.at(it / 10.0) }.count {
        distance(avoid.at, it) <= reach && abs(turn(avoid.heading, headingOf(it - avoid.at))) <= PI / 3
    } / 10.0

    /** An open field with one long wall. The soldier in the middle looks north, across the straight way from west to east. */
    private val field = map(80.0, 80.0, CoverKind.BRICK_WALL to Shape.Box(30.0, 48.0, 20.0, 1.0))
    private val west = Vec2(20.5, 28.5)
    private val east = Vec2(60.5, 28.5)
    private val looksNorth = Avoid(Vec2(40.5, 40.5), 0.0)

    @Test
    fun `Flank · the route avoids the front`() {
        val straight = assertNotNull(findPath(gridOf(field), west, east))
        assertTrue(ahead(straight, looksNorth, 20.0) > 15)
        val round = assertNotNull(findPath(field, west, east, looksNorth))
        assertWalkable(field, round)
        assertEquals(0.0, ahead(round, looksNorth, 20.0))
        // Looking the other way he leaves the straight way free.
        val behind = assertNotNull(findPath(field, west, east, looksNorth.copy(heading = PI)))
        assertTrue(behind.metres < round.metres)
    }

    @Test
    fun `Flank · the way round is taken however long it is`() {
        // He stands with his back to a wall, and another at his side, so the way out of his sight leads round behind both.
        val world = map(80.0, 80.0, CoverKind.BRICK_WALL to Shape.Box(22.0, 41.5, 38.0, 8.0), CoverKind.BRICK_WALL to Shape.Box(41.5, 30.0, 0.5, 11.5))
        val from = Vec2(24.5, 28.5)
        val to = Vec2(56.5, 28.5)
        val avoid = Avoid(Vec2(40.5, 41.0), 0.0)
        val round = assertNotNull(findPath(world, from, to, avoid))
        val plain = assertNotNull(findPath(gridOf(world), from, to))
        assertTrue(round.metres > 1.5 * plain.metres, "${round.metres} m instead of ${plain.metres} m")
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(39.0, 0.0, 1.0, 80.0))
        assertNull(findPath(world, from, to, avoid))
    }

    @Test
    fun `Flank · the route is the cheapest at six for the front and three for in view, never both`() {
        var both = 0
        for (seed in 1L..25L) {
            val world = randomMap(seed)
            val grid = gridOf(world)
            val rng = Rng(seed + 100)
            val open = (0 until grid.cells).filter { grid.isOpen(it % grid.columns, it / grid.columns) }
            val avoid = Avoid(grid.centre(rng.pick(open)), rng.between(-3.0, 3.0))
            val price = (0 until grid.cells).map { cell ->
                val at = grid.centre(cell)
                val front = distance(at, avoid.at) <= 25 && (at == avoid.at || abs(turn(avoid.heading, headingOf(at - avoid.at))) <= PI / 3)
                val seen = lineOfSight(world, avoid.at, 1.6, at, 1.6)
                if (front && seen) both++
                if (front) 6.0 else if (seen) 3.0 else 1.0
            }
            fun leg(from: Int, to: Int) = price[from] * distance(grid.centre(from), grid.centre(to))
            val from = rng.pick(open)
            val to = rng.pick(open)
            val best = DoubleArray(grid.cells) { Double.MAX_VALUE }
            best[from] = 0.0
            repeat(grid.cells) {
                var better = false
                for (cell in open) if (best[cell] < Double.MAX_VALUE) for (way in 0 until 8) if (grid.leads(cell, way)) {
                    val next = grid.neighbour(cell, way)
                    if (best[cell] + leg(cell, next) < best[next] - 1e-9) {
                        best[next] = best[cell] + leg(cell, next)
                        better = true
                    }
                }
                if (!better) return@repeat
            }
            val path = findPath(world, grid.centre(from), grid.centre(to), avoid) ?: continue
            if (best[to] == Double.MAX_VALUE) continue
            var cost = 0.0
            for ((a, b) in path.points.zipWithNext()) {
                val steps = maxOf(abs(b.x - a.x), abs(b.y - a.y)).toInt()
                for (step in 0 until steps) cost += leg(grid.cellAt(between(a, b, step.toDouble() / steps)), grid.cellAt(between(a, b, (step + 1.0) / steps)))
            }
            assertTrue(cost <= best[to] * 1.0002, "seed $seed: the route costs $cost and the best ${best[to]}")
        }
        assertTrue(both > 500)
    }

    @Test
    fun `Flank · each man avoids what he saw himself, and a changed view starts a new search`() {
        val world = field.copy()
        val one = world.bandookchi(west.x, west.y)
        val two = world.bandookchi(west.x, west.y)
        val fighting = searching(world)
        fighting[one].avoid = looksNorth
        fighting[two].avoid = looksNorth.copy(heading = PI)
        for (foe in world.foes) fighting.ask(foe, east)
        val copy = world.copy()
        for (each in listOf(world, copy)) while (each.foes.any(Fighting.of(each)::waits)) assertTrue(Fighting.attach(each).search(each) <= 1500)
        assertEquals(world.fingerprint(), copy.fingerprint())
        assertEquals(findPath(world, west, east, looksNorth)?.points, fighting.pathOf(one))
        assertEquals(findPath(world, west, east, looksNorth.copy(heading = PI))?.points, fighting.pathOf(two))
        assertNotEquals(fighting.pathOf(one), fighting.pathOf(two))

        val before = world.fingerprint()
        fighting[one].avoid = looksNorth.copy(heading = 0.1)
        assertNotEquals(before, world.fingerprint())
        assertEquals(world.fingerprint(), world.copy().fingerprint())
        fighting.ask(one, east)
        assertTrue(fighting.waits(one))
        Senses.of(world)[one].far = true
        fight.step(world, Input())
        assertNull(fighting[one].avoid)
    }
}

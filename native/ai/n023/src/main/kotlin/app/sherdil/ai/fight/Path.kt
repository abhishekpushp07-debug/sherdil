package app.sherdil.ai.fight

import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A way to walk, from the first point to the last in straight legs. */
class Path(val points: List<Vec2>) {
    val metres get() = points.zipWithNext(::distance).sum()
}

/** The shortest way round the cover, or null when there is none. */
fun findPath(grid: Grid, from: Vec2, to: Vec2): Path? = PathSearch().run {
    begin(grid, from, to)
    advance(Int.MAX_VALUE)
    path
}

/** Whole numbers keep every sum exact. 99 to 70 is the root of two to within 0.01 percent. */
private const val STRAIGHT = 70
private const val SLANTED = 99

/** The way back from a cell where the search began. */
private const val START: Byte = 8

/** One A-star search that can stop after any node and go on later. It keeps its memory for the next search. */
internal class PathSearch {
    private lateinit var grid: Grid
    private lateinit var from: Vec2
    private lateinit var to: Vec2
    private var goals = emptyList<Int>()
    private var goalCell = 0

    /** Cells of leeway round the goal, for a goal that only its neighbours can reach. */
    private var leeway = 0

    /** What is known of a cell counts only when it was seen in this round. */
    private var round = 0
    private var seen = IntArray(0)
    private var cost = IntArray(0)
    private var cameBy = ByteArray(0)
    private val frontier = Frontier()

    /** Nodes opened since the beginning. */
    var spent = 0
        private set
    var finished = false
        private set
    var path: Path? = null
        private set

    fun begin(grid: Grid, from: Vec2, to: Vec2) {
        this.grid = grid
        this.from = from
        this.to = to
        spent = 0
        if (grid.clear(from, to)) return finish(Path(listOf(from, to)))
        val starts = grid.cellsAround(from)
        val ends = grid.cellsAround(to).filter { end -> starts.any { grid.area(it) == grid.area(end) } }
        if (ends.isEmpty()) return finish(null)
        goalCell = grid.cellAt(to)
        goals = if (goalCell in ends) listOf(goalCell) else ends
        leeway = if (goalCell in ends) 0 else 1
        finished = false
        path = null
        if (seen.size != grid.cells) {
            seen = IntArray(grid.cells)
            cost = IntArray(grid.cells)
            cameBy = ByteArray(grid.cells)
            round = 0
        }
        round++
        frontier.clear()
        for (cell in starts) reach(cell, (distance(from, grid.centre(cell)) * STRAIGHT).roundToInt(), START)
    }

    private fun finish(found: Path?) {
        path = found
        finished = true
    }

    /** Goes on until this many nodes are spent since the beginning, or until it is finished. */
    fun advance(until: Int) {
        while (!finished && spent < until) {
            if (frontier.isEmpty) return finish(null)
            val cell = frontier.cell
            val stale = frontier.cost != cost[cell]
            frontier.removeFirst()
            if (stale) continue
            spent++
            if (cell in goals) return finish(Path(corners(cell)))
            for (way in 0 until 8) if (grid.leads(cell, way)) {
                reach(grid.neighbour(cell, way), cost[cell] + if (way % 2 == 0) STRAIGHT else SLANTED, way.toByte())
            }
        }
    }

    private fun reach(cell: Int, atCost: Int, way: Byte) {
        if (seen[cell] == round && cost[cell] <= atCost) return
        seen[cell] = round
        cost[cell] = atCost
        cameBy[cell] = way
        frontier.add(cell, atCost, atLeast(cell))
    }

    /** The least that the rest of the way can cost. */
    private fun atLeast(cell: Int): Int {
        val x = max(0, abs(cell % grid.columns - goalCell % grid.columns) - leeway)
        val y = max(0, abs(cell / grid.columns - goalCell / grid.columns) - leeway)
        return STRAIGHT * max(x, y) + (SLANTED - STRAIGHT) * min(x, y)
    }

    /** The way back from the goal, without the points in the middle of a straight run. */
    private fun corners(goal: Int): List<Vec2> {
        val back = mutableListOf(to)
        var cell = goal
        while (true) {
            val way = cameBy[cell].toInt()
            back += grid.centre(cell)
            if (way == START.toInt()) break
            do cell -= STEP_Y[way] * grid.columns + STEP_X[way] while (cameBy[cell].toInt() == way)
        }
        back += from
        val points = back.asReversed().toMutableList()
        // The first and the last cell are only where he joins and leaves the grid. He skips them when he can.
        if (points.size > 3 && grid.clear(points[0], points[2])) points.removeAt(1)
        if (points.size > 3 && grid.clear(points[points.size - 3], to)) points.removeAt(points.size - 2)
        return points.filterIndexed { index, point -> index == 0 || point != points[index - 1] }
    }
}

/** Reached cells, cheapest first. Equal ones go by distance to the goal and then by cell, so every run agrees. */
private class Frontier {
    private var keys = LongArray(256)
    private var cells = IntArray(256)
    private var size = 0

    val isEmpty get() = size == 0
    val cell get() = cells[0]

    /** What the first cell had cost when it was added. */
    val cost get() = (keys[0] ushr 32).toInt() - keys[0].toInt()

    fun clear() {
        size = 0
    }

    fun add(cell: Int, cost: Int, rest: Int) {
        if (size == keys.size) {
            keys = keys.copyOf(size * 2)
            cells = cells.copyOf(size * 2)
        }
        val key = (cost + rest).toLong() shl 32 or rest.toLong()
        var at = size++
        while (at > 0) {
            val parent = (at - 1) / 2
            if (!before(key, cell, parent)) break
            move(parent, at)
            at = parent
        }
        keys[at] = key
        cells[at] = cell
    }

    fun removeFirst() {
        val key = keys[--size]
        val cell = cells[size]
        var at = 0
        while (true) {
            var child = at * 2 + 1
            if (child >= size) break
            if (child + 1 < size && before(keys[child + 1], cells[child + 1], child)) child++
            if (before(key, cell, child)) break
            move(child, at)
            at = child
        }
        keys[at] = key
        cells[at] = cell
    }

    private fun before(key: Long, cell: Int, other: Int) = key < keys[other] || key == keys[other] && cell < cells[other]

    private fun move(from: Int, to: Int) {
        keys[to] = keys[from]
        cells[to] = cells[from]
    }
}

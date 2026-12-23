package app.sherdil.ai.fight

import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import kotlin.math.roundToInt

/** Nobody goes farther than this for cover, however near it looks. */
internal const val LONGEST_WALK = 20.0

/** What one flood can spend at most: every cell he can reach on foot in the longest walk. */
internal const val FLOOD_NODES = 1250

/** No cell of so short a walk lies farther than this from his own, so a small square of numbers holds them all. */
private const val SIDE = LONGEST_WALK.toInt() + 2
private const val WIDE = 2 * SIDE + 1

/** How far a man walks to each of a few places near him. One flood from his feet answers for all of them. */
internal class Walks(private val grid: Grid, private val from: Vec2, places: List<Vec2>) {
    /** Cells opened. */
    var spent = 0
        private set

    // Straight ways need no search. The others are asked for by the cells next to them.
    private val straight = places.filter { grid.clear(from, it) }.toSet()
    private val ends = (places - straight).distinct().associateWith(grid::endsAt)
    private val left = grid.cellAt(from) % grid.columns - SIDE
    private val top = grid.cellAt(from) / grid.columns - SIDE

    /** What it costs to get to a cell once it was opened, by its place in the square. */
    private val reached = IntArray(WIDE * WIDE) { Int.MAX_VALUE }

    init {
        val wanted = ends.values.flatten().toHashSet()
        val open = Frontier()
        val cost = IntArray(WIDE * WIDE) { Int.MAX_VALUE }
        fun reach(cell: Int, atCost: Int) {
            if (atCost > LONGEST_WALK * STRAIGHT || atCost >= cost[square(cell)]) return
            cost[square(cell)] = atCost
            open.add(cell, atCost, rest = 0)
        }
        if (wanted.isNotEmpty()) {
            val starts = grid.startsAt(from)
            // A place he cannot get to at all would make him look everywhere.
            wanted.retainAll { cell -> starts.any { grid.area(it) == grid.area(cell) } }
            for (cell in starts) reach(cell, (distance(from, grid.centre(cell)) * STRAIGHT).roundToInt())
        }
        while (wanted.isNotEmpty() && !open.isEmpty) {
            val cell = open.cell
            val atCost = open.cost
            open.removeFirst()
            val at = square(cell)
            if (cost[at] != atCost || reached[at] != Int.MAX_VALUE) continue
            reached[at] = atCost
            spent++
            wanted -= cell
            for (way in 0 until 8) if (grid.leads(cell, way)) {
                reach(grid.neighbour(cell, way), atCost + if (way % 2 == 0) STRAIGHT else SLANTED)
            }
        }
    }

    private fun square(cell: Int) = (cell / grid.columns - top) * WIDE + cell % grid.columns - left

    /** Null outside the square and for a cell that was never opened. */
    private fun reachedAt(cell: Int): Int? {
        val inside = cell % grid.columns - left in 0 until WIDE && cell / grid.columns - top in 0 until WIDE
        return if (inside) reached[square(cell)].takeIf { it != Int.MAX_VALUE } else null
    }

    /** Metres to one of the places, or null when it is too far or out of reach. */
    fun metres(to: Vec2): Double? {
        val metres = if (to in straight) distance(from, to)
        else ends.getValue(to).mapNotNull { cell -> reachedAt(cell)?.let { it / STRAIGHT.toDouble() + distance(grid.centre(cell), to) } }.minOrNull()
        return metres?.takeIf { it <= LONGEST_WALK }
    }
}

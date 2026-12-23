package app.sherdil.ai.fight

import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import kotlin.math.roundToInt

/** Nobody goes farther than this for cover, however near it looks. */
internal const val LONGEST_WALK = 20.0

/** What one flood can spend at most: every cell he can reach on foot in the longest walk. */
internal const val FLOOD_NODES = 1250

/** How far a man walks to each of a few places near him. One flood from his feet answers for all of them. */
internal class Walks(private val grid: Grid, private val from: Vec2, places: List<Vec2>) {
    /** Cells opened. */
    var spent = 0
        private set

    // Straight ways need no search. The others are asked for by the cells next to them.
    private val straight = places.filter { grid.clear(from, it) }.toSet()
    private val ends = (places - straight).distinct().associateWith(grid::endsAt)
    private val reached = HashMap<Int, Int>()

    init {
        val wanted = ends.values.flatten().toHashSet()
        val open = Frontier()
        val cost = HashMap<Int, Int>()
        fun reach(cell: Int, atCost: Int) {
            if (atCost > LONGEST_WALK * STRAIGHT || atCost >= (cost[cell] ?: Int.MAX_VALUE)) return
            cost[cell] = atCost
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
            if (cost[cell] != atCost || reached.put(cell, atCost) != null) continue
            spent++
            wanted -= cell
            for (way in 0 until 8) if (grid.leads(cell, way)) {
                reach(grid.neighbour(cell, way), atCost + if (way % 2 == 0) STRAIGHT else SLANTED)
            }
        }
    }

    /** Metres to one of the places, or null when it is too far or out of reach. */
    fun metres(to: Vec2): Double? {
        val metres = if (to in straight) distance(from, to)
        else ends.getValue(to).mapNotNull { cell -> reached[cell]?.let { it / STRAIGHT.toDouble() + distance(grid.centre(cell), to) } }.minOrNull()
        return metres?.takeIf { it <= LONGEST_WALK }
    }
}

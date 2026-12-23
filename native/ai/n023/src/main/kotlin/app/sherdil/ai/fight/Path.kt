package app.sherdil.ai.fight

import app.sherdil.rules.Digest
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.length
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.minus
import app.sherdil.rules.row
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A way to walk, from the first point to the last in straight legs. */
class Path(val points: List<Vec2>) {
    val metres = points.zipWithNext(::distance).sum()

    /** The place this many metres along the way. */
    fun at(metres: Double): Vec2 {
        var left = metres
        for ((from, to) in points.zipWithNext()) {
            val leg = distance(from, to)
            if (left < leg) return between(from, to, left / leg)
            left -= leg
        }
        return points.last()
    }
}

/** The shortest way round the cover, or null when there is none. */
fun findPath(grid: Grid, from: Vec2, to: Vec2): Path? = PathSearch().run {
    begin(grid, from, to)
    advance(null, Int.MAX_VALUE)
    path
}

/** The way that keeps a man out of sight of the threat, or the shortest one when hiding makes it half as long again. */
fun coveredPath(world: World, from: Vec2, to: Vec2, threat: Vec2): Path? = PathSearch().run {
    begin(gridOf(world), from, to, threat)
    advance(world, Int.MAX_VALUE)
    path
}

/** A man whose front a foe keeps out of: where he was last seen and which way he looked. */
data class Avoid(val at: Vec2, val heading: Double) {
    /** Whether a place lies in his front, near enough to matter. The edges count. */
    internal fun isAhead(at: Vec2): Boolean {
        val away = at - this.at
        val look = forward(heading)
        return away.length <= FRONT_METRES && away.x * look.x + away.y * look.y >= away.length * COS_FRONT - 1e-9
    }

    internal fun digest(into: Digest) = with(into) {
        add(at)
        add(heading)
    }
}

/** The way that best keeps out of the front and the sight of someone, however long it is. */
fun findPath(world: World, from: Vec2, to: Vec2, avoid: Avoid): Path? = PathSearch().run {
    begin(gridOf(world), from, to, avoid = avoid)
    advance(world, Int.MAX_VALUE)
    path
}

/** Whole numbers keep every sum exact. 99 to 70 is the root of two to within 0.01 percent. */
internal const val STRAIGHT = 70
internal const val SLANTED = 99

/** The way back from a cell where the search began. */
private const val START: Byte = 8

/** A covered way must be shorter than this many times the plain one. */
private const val LONGEST_DETOUR = 1.5

/** How many hidden metres one metre is worth in view, and in front of the man to avoid. */
private const val IN_VIEW = 3
private const val IN_FRONT = 6
private const val FRONT_METRES = 25.0
private const val COS_FRONT = 0.5

/** One look costs the budget as much as this many nodes. The evidence of N023.04 has the measurement. */
private const val LOOK = 2

/** Beginning a search costs as much as this many nodes, even when the answer is known at once. */
internal const val BEGINNING = 25

/**
 * One A-star search that can stop after any node and go on later. It keeps its memory for the next search.
 * With a threat it first finds the shortest way, then counts how much of it the threat can see, then looks for a better hidden one.
 * With someone to avoid it looks for the hidden way at once.
 */
internal class PathSearch {
    internal enum class Stage { SHORTEST, LOOKING, HIDDEN }

    internal lateinit var grid: Grid
        private set
    private lateinit var from: Vec2
    private lateinit var to: Vec2
    private var threat: Vec2? = null
    private var avoid: Avoid? = null
    private var starts = emptyList<Int>()
    private var goals = emptyList<Int>()
    private var goalCell = 0

    /** Cells of leeway round the goal, for a goal that only its neighbours can reach. */
    private var leeway = 0

    /** What is known of a cell counts only when it was seen in this round. */
    private var round = 0
    private var seen = IntArray(0)
    private var cost = IntArray(0)

    /** The way so far, without what being seen adds to its cost. */
    private var length = IntArray(0)
    private var cameBy = ByteArray(0)
    private val frontier = Frontier()

    private var stage = Stage.SHORTEST
    private var longest = Int.MAX_VALUE

    /** Metres of the shortest way looked at, and how many of them the threat can see. */
    private var looked = 0
    private var inView = 0

    /** Nodes opened so far, with the beginning and every look at their own price. */
    var spent = 0
        private set
    var finished = false
        private set
    var path: Path? = null
        private set

    /** A cell that was reached, and whether the search still has to go on from it. */
    internal class Reached(val cell: Int, val cost: Int, val length: Int, val way: Int, val waits: Boolean)

    /** How far an unfinished search has come, for a save. */
    internal class Progress(val stage: Stage, val longest: Int, val looked: Int, val inView: Int, val spent: Int, val path: Path?, val reached: List<Reached>)

    internal fun progress(): Progress {
        val waiting = frontier.cellsAt { cost[it] }
        // While it looks at the way it has found, it needs none of the cells.
        val known = if (stage == Stage.LOOKING) emptyList() else seen.indices.filter { seen[it] == round }
        return Progress(stage, longest, looked, inView, spent, path, known.map { Reached(it, cost[it], length[it], cameBy[it].toInt(), it in waiting) })
    }

    /** Takes up a search where a save left it. */
    internal fun resume(progress: Progress, grid: Grid, from: Vec2, to: Vec2, threat: Vec2?, avoid: Avoid?) {
        begin(grid, from, to, threat, avoid)
        openNone(progress.stage, progress.longest)
        looked = progress.looked
        inView = progress.inView
        spent = progress.spent
        path = progress.path
        finished = false
        for (known in progress.reached) {
            seen[known.cell] = round
            cost[known.cell] = known.cost
            length[known.cell] = known.length
            cameBy[known.cell] = known.way.toByte()
            if (known.waits) frontier.add(known.cell, known.cost, atLeast(known.cell))
        }
    }

    /** The same search at the same point, for a copy of the world. */
    fun copy() = PathSearch().also {
        if (spent == 0) return@also
        it.grid = grid
        it.from = from
        it.to = to
        it.threat = threat
        it.avoid = avoid
        it.starts = starts
        it.goals = goals
        it.goalCell = goalCell
        it.leeway = leeway
        it.round = round
        it.seen = seen.copyOf()
        it.cost = cost.copyOf()
        it.length = length.copyOf()
        it.cameBy = cameBy.copyOf()
        it.frontier.follow(frontier)
        it.stage = stage
        it.longest = longest
        it.looked = looked
        it.inView = inView
        it.spent = spent
        it.finished = finished
        it.path = path
    }

    fun begin(grid: Grid, from: Vec2, to: Vec2, threat: Vec2? = null, avoid: Avoid? = null) {
        this.grid = grid
        this.from = from
        this.to = to
        this.threat = threat
        this.avoid = avoid
        spent = BEGINNING
        finished = false
        path = null
        findEnds()
        when {
            avoid != null && goals.isNotEmpty() -> openAll(Stage.HIDDEN, Int.MAX_VALUE)
            grid.clear(from, to) -> found(Path(listOf(from, to)))
            goals.isEmpty() -> finished = true
            else -> openAll(Stage.SHORTEST, Int.MAX_VALUE)
        }
    }

    private fun findEnds() {
        val near = grid.cellsNear(from)
        val far = grid.cellsAround(to)
        starts = grid.ends(from, near.filter { cell -> far.any { grid.area(it) == grid.area(cell) } })
        goals = grid.ends(to, far.filter { cell -> near.any { grid.area(it) == grid.area(cell) } })
        goalCell = grid.cellAt(to)
        leeway = if (goalCell in goals) 0 else 1
    }

    private fun openAll(stage: Stage, longest: Int) {
        openNone(stage, longest)
        for (cell in starts) {
            val metres = (distance(from, grid.centre(cell)) * STRAIGHT).roundToInt()
            reach(cell, metres, metres, START)
        }
    }

    private fun openNone(stage: Stage, longest: Int) {
        this.stage = stage
        this.longest = longest
        if (seen.size != grid.cells) {
            seen = IntArray(grid.cells)
            cost = IntArray(grid.cells)
            length = IntArray(grid.cells)
            cameBy = ByteArray(grid.cells)
            round = 0
        }
        round++
        frontier.clear()
    }

    /** The shortest way is known. Without a threat that is the answer. */
    private fun found(shortest: Path) {
        path = shortest
        finished = threat == null
        stage = Stage.LOOKING
        looked = 0
        inView = 0
    }

    /** Goes on until this much is spent since the beginning, or until it is finished. Only a search with a threat needs the world. */
    fun advance(world: World?, until: Int) {
        while (!finished) {
            // Nothing is begun without room for a look, so the budget holds exactly.
            if (spent + (if (stage == Stage.SHORTEST) 1 else 1 + LOOK) > until) return
            if (stage == Stage.LOOKING) look(checkNotNull(world)) else open(world)
        }
    }

    /** What each metre from this place costs. The higher price counts alone, so the front needs no look. */
    private fun price(world: World, at: Vec2) = when {
        avoid?.isAhead(at) == true -> IN_FRONT
        isSeen(world, at) -> IN_VIEW
        else -> 1
    }

    private fun isSeen(world: World, at: Vec2): Boolean {
        spent += LOOK
        return lineOfSight(world, checkNotNull(avoid?.at ?: threat), Stance.STAND.row.eyes, at, Stance.STAND.row.eyes)
    }

    /** Looks at the next metre of the shortest way. */
    private fun look(world: World) {
        val shortest = checkNotNull(path)
        when {
            // The last check is in metres. The ends of a path can be a little shorter than their cells, so the search may go a little further.
            looked < shortest.metres -> if (isSeen(world, shortest.at((looked++).toDouble()))) inView++
            inView == 0 || goals.isEmpty() -> finished = true
            else -> openAll(Stage.HIDDEN, (shortest.metres * LONGEST_DETOUR * STRAIGHT).toInt() + 2 * SLANTED)
        }
    }

    private fun open(world: World?) {
        if (frontier.isEmpty) {
            finished = true
            return
        }
        val cell = frontier.cell
        val stale = frontier.cost != cost[cell]
        frontier.removeFirst()
        if (stale) return
        spent++
        if (cell in goals) return reached(cell)
        val price = if (stage == Stage.HIDDEN) price(checkNotNull(world), grid.centre(cell)) else 1
        for (way in 0 until 8) if (grid.leads(cell, way)) {
            val step = if (way % 2 == 0) STRAIGHT else SLANTED
            reach(grid.neighbour(cell, way), cost[cell] + step * price, length[cell] + step, way.toByte())
        }
    }

    private fun reached(goal: Int) {
        val way = Path(corners(goal))
        if (stage == Stage.SHORTEST) return found(way)
        finished = true
        val shortest = path
        val better = shortest == null || way.metres < shortest.metres * LONGEST_DETOUR &&
            cost[goal] < (shortest.metres + (IN_VIEW - 1) * inView) * STRAIGHT
        if (better) path = way
    }

    private fun reach(cell: Int, atCost: Int, atLength: Int, way: Byte) {
        if (seen[cell] == round && cost[cell] <= atCost) return
        val rest = atLeast(cell)
        if (atLength + rest > longest) return
        seen[cell] = round
        cost[cell] = atCost
        length[cell] = atLength
        cameBy[cell] = way
        frontier.add(cell, atCost, rest)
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
internal class Frontier {
    private var keys = LongArray(256)
    private var cells = IntArray(256)
    private var size = 0

    val isEmpty get() = size == 0
    val cell get() = cells[0]

    /** What the first cell had cost when it was added. */
    val cost get() = costAt(0)

    private fun costAt(at: Int) = (keys[at] ushr 32).toInt() - keys[at].toInt()

    /** The cells that wait with this cost. One that was reached more cheaply since then is passed over. */
    fun cellsAt(cost: (Int) -> Int): Set<Int> = (0 until size).filter { costAt(it) == cost(cells[it]) }.mapTo(hashSetOf()) { cells[it] }

    fun clear() {
        size = 0
    }

    /** Takes over what another one holds. */
    fun follow(other: Frontier) {
        keys = other.keys.copyOf()
        cells = other.cells.copyOf()
        size = other.size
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

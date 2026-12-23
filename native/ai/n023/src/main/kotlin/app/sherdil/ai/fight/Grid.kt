package app.sherdil.ai.fight

import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Cover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.crossing
import app.sherdil.rules.distance
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** A man pressed against a wall touches it. Only more than this counts as being inside it. */
private const val TOUCHING = 1e-6
private const val ROOM = BODY_RADIUS - TOUCHING

/** The eight ways out of a cell. A way and its opposite are four places apart. */
internal val STEP_X = intArrayOf(1, 1, 0, -1, -1, -1, 0, 1)
internal val STEP_Y = intArrayOf(0, 1, 1, 1, 0, -1, -1, -1)

/**
 * Where a man can stand and step, in cells of one metre. It never changes: new cover makes a new grid.
 * A doorway of 1.7 m always lets a man through. A narrower one may fall between the cells.
 */
class Grid private constructor(
    internal val size: Size,
    internal val pieces: List<Piece>,
    private val open: BooleanArray,
    /** One bit for each way out of a cell. */
    private val exits: ByteArray,
    /** Cells with the same number are joined by some way. Zero marks a closed cell. */
    private val areas: IntArray,
) {
    val columns = ceil(size.w).toInt()
    val rows = ceil(size.h).toInt()
    internal val cells get() = open.size
    private val masonry = pieces.filter { it.id < 0 }
    private val newest = pieces.maxOfOrNull { it.id } ?: -1

    private constructor(size: Size, pieces: List<Piece>, cells: Int) : this(size, pieces, BooleanArray(cells), ByteArray(cells), IntArray(cells)) {
        for (cell in 0 until cells) open[cell] = onMap(centre(cell))
        for (cell in 0 until cells) exits[cell] = waysOut(cell, emptyList())
        settle(pieces)
    }

    constructor(size: Size, cover: List<Cover>) : this(cover.map(::Piece), size)

    /** Solid floors and stairs stand first and never change. */
    internal constructor(world: World) : this(masonry(world) + world.cover.map(::Piece), world.size)

    /** A save brings only the pieces and the size. */
    internal constructor(pieces: List<Piece>, size: Size) : this(size, pieces, ceil(size.w).toInt() * ceil(size.h).toInt())

    /**
     * The grid after pieces came or went. Only the cells near them are worked out again, because a full build is too slow for one tick.
     * onRenamed hears when every area had to be named again, which takes as long as many nodes of a search.
     */
    internal fun changed(cover: List<Cover>, onRenamed: () -> Unit = {}): Grid {
        val old = pieces.associateBy { it.id }
        val now = masonry + cover.map { old[it.id] ?: Piece(it) }
        val kept = now.mapTo(hashSetOf()) { it.id }
        val changes = pieces.filter { it.id !in kept } + now.filter { it.id !in old }
        return Grid(size, now, open.copyOf(), exits.copyOf(), areas.copyOf()).also {
            if (it.settle(changes, onlyGone = now.size + changes.size == pieces.size)) onRenamed()
        }
    }

    /** Answers whether it had to name every area again. */
    private fun settle(changes: List<Piece>, onlyGone: Boolean = false): Boolean {
        for (change in changes) {
            val near = pieces.filter(change::isNear)
            eachCellNear(change) { cell ->
                val at = centre(cell)
                open[cell] = onMap(at) && near.none { it.touches(at, at) }
            }
        }
        for (change in changes) {
            val near = pieces.filter(change::isNear)
            eachCellNear(change) { exits[it] = waysOut(it, near) }
        }
        if (onlyGone && changes.all(::joinsOneArea)) return false
        nameAreas()
        return true
    }

    /** A piece that goes usually opens ground beside one area only. Then the new cells take its name. */
    private fun joinsOneArea(gone: Piece): Boolean {
        val cells = buildList { eachCellNear(gone) { if (open[it]) add(it) } }
        val area = cells.firstOrNull { areas[it] != 0 }?.let { areas[it] } ?: return false
        if (cells.any { areas[it] != 0 && areas[it] != area }) return false
        do {
            val joined = cells.filter { cell -> areas[cell] == 0 && (0 until 8).any { leads(cell, it) && areas[neighbour(cell, it)] == area } }
            for (cell in joined) areas[cell] = area
        } while (joined.isNotEmpty())
        return cells.none { areas[it] == 0 }
    }

    private fun nameAreas() {
        areas.fill(0)
        val waiting = IntArray(cells)
        var area = 0
        for (first in 0 until cells) {
            if (!open[first] || areas[first] != 0) continue
            areas[first] = ++area
            waiting[0] = first
            var count = 1
            while (count > 0) {
                val cell = waiting[--count]
                for (way in 0 until 8) if (leads(cell, way)) {
                    val next = neighbour(cell, way)
                    if (areas[next] != 0) continue
                    areas[next] = area
                    waiting[count++] = next
                }
            }
        }
    }

    /** Every cell from which one step could touch this piece. */
    private inline fun eachCellNear(piece: Piece, act: (Int) -> Unit) {
        for (row in max(0, floor(piece.top).toInt() - 2)..min(rows - 1, floor(piece.bottom).toInt() + 2)) {
            for (column in max(0, floor(piece.left).toInt() - 2)..min(columns - 1, floor(piece.right).toInt() + 2)) act(row * columns + column)
        }
    }

    /** A thin sheet can stand between two open cells, so each step is tried with a whole body. */
    private fun waysOut(cell: Int, near: List<Piece>): Byte {
        var ways = 0
        for (way in 0 until 8) if (allows(cell % columns, cell / columns, way)) {
            if (near.none { it.touches(centre(cell), centre(neighbour(cell, way))) }) ways = ways or (1 shl way)
        }
        return ways.toByte()
    }

    /** Both ends must be open, and a slanted step must not cut a corner. */
    private fun allows(column: Int, row: Int, way: Int) = isOpen(column, row) && isOpen(column + STEP_X[way], row + STEP_Y[way]) &&
        isOpen(column + STEP_X[way], row) && isOpen(column, row + STEP_Y[way])

    fun isOpen(column: Int, row: Int) = column in 0 until columns && row in 0 until rows && open[row * columns + column]

    internal fun leads(cell: Int, way: Int) = exits[cell].toInt() shr way and 1 == 1

    internal fun neighbour(cell: Int, way: Int) = cell + STEP_Y[way] * columns + STEP_X[way]

    internal fun centre(cell: Int) = Vec2(cell % columns + 0.5, cell / columns + 0.5)

    internal fun area(cell: Int) = areas[cell]

    internal fun cellAt(at: Vec2) = min(rows - 1, at.y.toInt()) * columns + min(columns - 1, at.x.toInt())

    /** The cells a man at this place can step to, his own and the eight round it. None if no man can stand there. */
    internal fun cellsAround(at: Vec2): List<Int> {
        if (!onMap(at)) return emptyList()
        val near = pieces.filter { it.isNear(at) }
        return if (near.any { it.touches(at, at) }) emptyList() else cellsAround(at) { to -> near.none { it.touches(at, to) } }
    }

    /** The cells into which a man can step who stands a little inside cover. The engine can leave one there in a tight corner. */
    internal fun cellsOut(at: Vec2): List<Int> {
        val (inside, beside) = pieces.filter { it.isNear(at) }.partition { it.touches(at, at) }
        return cellsAround(at) { to -> beside.none { it.touches(at, to) } && inside.none { it.isCrossed(at, to) } }
    }

    internal fun cellsNear(from: Vec2) = cellsAround(from).ifEmpty { cellsOut(from) }

    /** His own cell if it will do, or else its neighbours. */
    internal fun ends(at: Vec2, cells: List<Int>) = cellAt(at).let { own -> if (own in cells) listOf(own) else cells }

    internal fun startsAt(from: Vec2) = ends(from, cellsNear(from))

    internal fun endsAt(to: Vec2) = ends(to, cellsAround(to))

    /** Whether there is any way at all between two places. */
    internal fun joins(from: Vec2, to: Vec2): Boolean {
        val far = cellsAround(to)
        return clear(from, to) || cellsNear(from).any { cell -> far.any { area(it) == area(cell) } }
    }

    private inline fun cellsAround(at: Vec2, isFree: (Vec2) -> Boolean): List<Int> = buildList {
        val middle = cellAt(at)
        for (row in middle / columns - 1..middle / columns + 1) for (column in middle % columns - 1..middle % columns + 1) {
            val cell = row * columns + column
            if (isOpen(column, row) && isFree(centre(cell))) add(cell)
        }
    }

    private fun onMap(at: Vec2) = at.x >= ROOM && at.y >= ROOM && at.x <= size.w - ROOM && at.y <= size.h - ROOM

    /** True when a man can walk straight from one place to the other without touching anything. */
    fun clear(from: Vec2, to: Vec2) = onMap(from) && onMap(to) && pieces.none { it.touches(from, to) }

    /** New cover always has the highest id and stands last, so the count and the newest id show every change. */
    internal fun matches(world: World) = pieces.size == masonry.size + world.cover.size && !lacks(world)

    /** True when cover has come since this grid was made. An old path may then run into it. */
    internal fun lacks(world: World) = world.cover.isNotEmpty() && world.cover.last().id > newest
}

/** A piece of cover with its edges at hand, so most questions end after four comparisons. */
internal class Piece(val id: Long, val shape: Shape) {
    constructor(cover: Cover) : this(cover.id, cover.shape)

    val left = when (shape) { is Shape.Box -> shape.x; is Shape.Circle -> shape.x - shape.r }
    val top = when (shape) { is Shape.Box -> shape.y; is Shape.Circle -> shape.y - shape.r }
    val right = when (shape) { is Shape.Box -> shape.x + shape.w; is Shape.Circle -> shape.x + shape.r }
    val bottom = when (shape) { is Shape.Box -> shape.y + shape.h; is Shape.Circle -> shape.y + shape.r }

    /** Whether the other piece could touch a step that starts near this one. Such steps reach less than four metres out. */
    fun isNear(other: Piece) = other.left < right + 4 && other.right > left - 4 && other.top < bottom + 4 && other.bottom > top - 4

    /** Whether a man at this place could touch the piece with one step to a neighbouring cell. */
    fun isNear(at: Vec2) = at.x > left - 2 && at.x < right + 2 && at.y > top - 2 && at.y < bottom + 2

    /** Whether a body would overlap this piece anywhere on a straight walk. */
    fun touches(from: Vec2, to: Vec2): Boolean {
        if (max(from.x, to.x) + ROOM <= left || min(from.x, to.x) - ROOM >= right) return false
        if (max(from.y, to.y) + ROOM <= top || min(from.y, to.y) - ROOM >= bottom) return false
        return when (shape) {
            is Shape.Circle -> gap(Vec2(shape.x, shape.y), from, to) < shape.r + ROOM
            is Shape.Box -> crossing(from, to, shape) != null || gapToBox(from) < ROOM || gapToBox(to) < ROOM ||
                gap(Vec2(left, top), from, to) < ROOM || gap(Vec2(right, top), from, to) < ROOM ||
                gap(Vec2(left, bottom), from, to) < ROOM || gap(Vec2(right, bottom), from, to) < ROOM
        }
    }

    /** Whether the line itself, without a body, runs into the piece. */
    fun isCrossed(from: Vec2, to: Vec2) = crossing(from, to, shape) != null

    private fun gapToBox(at: Vec2) = distance(at, Vec2(at.x.coerceIn(left, right), at.y.coerceIn(top, bottom)))
}

/** Metres between a point and the nearest place on a line. */
private fun gap(point: Vec2, from: Vec2, to: Vec2): Double {
    val x = to.x - from.x
    val y = to.y - from.y
    val square = x * x + y * y
    if (square == 0.0) return distance(point, from)
    val along = ((point.x - from.x) * x + (point.y - from.y) * y) / square
    return distance(point, between(from, to, along.coerceIn(0.0, 1.0)))
}

/** The grid of this world, as its cover stands now. */
fun gridOf(world: World): Grid = Fighting.of(world).gridFor(world)

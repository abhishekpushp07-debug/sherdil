package app.sherdil.rules

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

private const val CELL = 10.0

/** Cells on each side of the grid. Beyond 640 metres it starts again from the first, which only adds pieces to check. */
private const val WRAP = 64

private fun cell(metres: Double) = floor(metres / CELL).toInt()

/** Finds the few pieces near a line or a point. It is thrown away whenever a piece comes or goes. */
internal class CoverGrid(pieces: List<Cover>) {
    private class Entry(val piece: Cover) {
        var seen = 0
    }

    private val cells = arrayOfNulls<ArrayList<Entry>>(WRAP * WRAP)
    private val empty = pieces.isEmpty()
    private val matches = ArrayList<Cover>()
    private var query = 0

    private fun index(column: Int, row: Int) = column.mod(WRAP) * WRAP + row.mod(WRAP)

    init {
        for (piece in pieces) {
            val entry = Entry(piece)
            val (left, top, right, bottom) = piece.shape.bounds
            // The margin keeps a piece on a border or a corner from being lost to rounding.
            for (column in cell(left - HAIR)..cell(right + HAIR)) for (row in cell(top - HAIR)..cell(bottom + HAIR)) {
                val index = index(column, row)
                (cells[index] ?: ArrayList<Entry>(2).also { cells[index] = it }) += entry
            }
        }
    }

    /** Every piece that could touch the line. The list is reused, so finish with it before asking again. */
    fun along(from: Vec2, to: Vec2): List<Cover> {
        matches.clear()
        if (empty) return matches
        query++
        val a = if (from.x <= to.x) from else to
        val b = if (from.x <= to.x) to else from
        val last = cell(b.x)
        var row = cell(a.y)
        for (column in cell(a.x)..last) {
            // Both columns look at the row they share, even when the line passes exactly through a corner.
            val end = if (column == last) cell(b.y) else cell(a.y + ((column + 1) * CELL - a.x) * (b.y - a.y) / (b.x - a.x))
            for (each in min(row, end)..max(row, end)) collect(column, each)
            row = end
        }
        return matches
    }

    /** Every piece within this many metres, and some a little farther off. The list is reused here too. */
    fun around(at: Vec2, metres: Double): List<Cover> {
        matches.clear()
        query++
        for (column in cell(at.x - metres)..cell(at.x + metres)) for (row in cell(at.y - metres)..cell(at.y + metres)) collect(column, row)
        return matches
    }

    private fun collect(column: Int, row: Int) {
        cells[index(column, row)]?.forEach { entry ->
            if (entry.seen != query) {
                entry.seen = query
                matches += entry.piece
            }
        }
    }
}

/** Only wood, tin, ice and thin walls wear away. The last hit removes the piece and says so once. */
fun damageCover(world: World, id: Long, amount: Double) {
    if (!positive(amount)) return
    val piece = world.cover.find { it.id == id } ?: return
    if (piece.kind.hp == 0.0) return
    piece.hp = max(0.0, piece.hp - amount)
    if (piece.hp > 0.0) return
    world.removeCover(id)
    world.events += Event.CoverBroken(id)
}

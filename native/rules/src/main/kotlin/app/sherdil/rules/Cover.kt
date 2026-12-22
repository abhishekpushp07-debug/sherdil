package app.sherdil.rules

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

private const val CELL = 10.0

/** A piece this close to a cell belongs to it too, so rounding on a border or a corner never loses the piece. */
private const val HAIR = 1e-9

private fun cell(metres: Double) = floor(metres / CELL).toInt()

/** Finds the few pieces near a line. It is thrown away whenever a piece comes or goes. */
internal class CoverGrid(pieces: List<Cover>) {
    private class Entry(val piece: Cover) {
        var seen = 0
    }

    private val cells = HashMap<Long, MutableList<Entry>>()
    private val matches = ArrayList<Cover>()
    private var query = 0

    private fun key(column: Int, row: Int) = column.toLong() shl 32 or (row.toLong() and 0xffffffff)

    init {
        for (piece in pieces) {
            val entry = Entry(piece)
            val (left, top, right, bottom) = piece.shape.bounds
            for (column in cell(left - HAIR)..cell(right + HAIR)) for (row in cell(top - HAIR)..cell(bottom + HAIR)) {
                cells.getOrPut(key(column, row)) { ArrayList(2) } += entry
            }
        }
    }

    /** Every piece that could touch the line. The list is reused, so finish with it before asking again. */
    fun along(from: Vec2, to: Vec2): List<Cover> {
        matches.clear()
        if (cells.isEmpty()) return matches
        query++
        val a = if (from.x <= to.x) from else to
        val b = if (from.x <= to.x) to else from
        val last = cell(b.x)
        var row = cell(a.y)
        for (column in cell(a.x)..last) {
            // Both columns look at the row they share, even when the line passes exactly through a corner.
            val end = if (column == last) cell(b.y) else cell(a.y + ((column + 1) * CELL - a.x) * (b.y - a.y) / (b.x - a.x))
            for (each in min(row, end)..max(row, end)) cells[key(column, each)]?.forEach { entry ->
                if (entry.seen != query) {
                    entry.seen = query
                    matches += entry.piece
                }
            }
            row = end
        }
        return matches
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

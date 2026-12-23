package app.sherdil.firstnight

import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Cover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.between
import app.sherdil.rules.distance
import java.util.PriorityQueue

private const val CELL = 0.25

fun metresTo(shape: Shape, at: Vec2) = when (shape) {
    is Shape.Circle -> maxOf(0.0, distance(at, Vec2(shape.x, shape.y)) - shape.r)
    is Shape.Box -> distance(at, Vec2(at.x.coerceIn(shape.x, shape.x + shape.w), at.y.coerceIn(shape.y, shape.y + shape.h)))
}

fun List<Vec2>.metres() = zipWithNext { a, b -> distance(a, b) }.sum()

/** The place so many metres along the way, or its end. */
fun List<Vec2>.along(metres: Double): Vec2 {
    var left = metres
    for ((from, to) in zipWithNext()) {
        val length = distance(from, to)
        if (left < length) return between(from, to, left / length)
        left -= length
    }
    return last()
}

/** The shortest walks for a body of real width on a fine grid. It shares nothing with the game's own path finding. */
class Walks(size: Size, cover: List<Cover>) {
    private val columns = (size.w / CELL).toInt() + 1
    private val rows = (size.h / CELL).toInt() + 1
    private val open = BooleanArray(columns * rows) { cell ->
        val at = place(cell)
        at.x in BODY_RADIUS..size.w - BODY_RADIUS && at.y in BODY_RADIUS..size.h - BODY_RADIUS &&
            cover.none { metresTo(it.shape, at) < BODY_RADIUS }
    }

    private fun place(cell: Int) = Vec2(cell % columns * CELL, cell / columns * CELL)
    private fun cell(at: Vec2) = Math.round(at.y / CELL).toInt() * columns + Math.round(at.x / CELL).toInt()

    /** Every place on the shortest walk, or null when there is no way through. */
    fun find(from: Vec2, to: Vec2): List<Vec2>? {
        val metres = DoubleArray(open.size) { Double.MAX_VALUE }
        val before = IntArray(open.size) { -1 }
        val queue = PriorityQueue<Pair<Double, Int>>(compareBy({ it.first }, { it.second }))
        metres[cell(from)] = 0.0
        queue += 0.0 to cell(from)
        while (queue.isNotEmpty()) {
            val (soFar, cell) = queue.poll()
            if (cell == cell(to)) return generateSequence(cell) { before[it].takeIf { last -> last >= 0 } }.map(::place).toList().reversed()
            if (soFar > metres[cell]) continue
            for (row in -1..1) for (column in -1..1) {
                if (cell % columns + column !in 0 until columns || cell / columns + row !in 0 until rows) continue
                val next = cell + row * columns + column
                val there = soFar + distance(place(cell), place(next))
                if (!open[next] || there >= metres[next]) continue
                metres[next] = there
                before[next] = cell
                queue += there to next
            }
        }
        return null
    }
}

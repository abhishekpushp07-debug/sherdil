package app.sherdil.game.terrain

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

/** Closed segments in metres, backed by the same row-major vertex heights as the walking surface. */
internal class GridSight(
    private val columns: Int,
    private val rows: Int,
    private val spacing: Double,
    private val heightAtIndex: (Int) -> Double,
) {
    init {
        require(columns >= 2 && rows >= 2 && columns.toLong() * rows <= Int.MAX_VALUE)
        require(spacing.isFinite() && spacing > 0.0)
    }

    /** All touched cells, including both sides of a boundary and all four cells at a corner. */
    fun cells(x0: Double, z0: Double, x1: Double, z1: Double, visit: (col: Int, row: Int) -> Unit) {
        traverse(x0 / spacing, z0 / spacing, x1 / spacing, z1 / spacing) { col, row, _, _ ->
            visit(col, row)
        }
    }

    /** First fraction in [0,1] touching or below the terrain. Null means clear over the whole map. */
    fun firstHit(x0: Double, z0: Double, y0: Double, x1: Double, z1: Double, y1: Double): Double? {
        val x = x0 / spacing
        val z = z0 / spacing
        val endX = x1 / spacing
        val endZ = z1 / spacing
        val dx = endX - x
        val dz = endZ - z
        val dy = y1 - y0
        require(dy.isFinite())

        traverse(x, z, endX, endZ) { col, row, enter, leave ->
            val i = row * columns + col
            val nw = heightAtIndex(i)
            val ne = heightAtIndex(i + 1)
            val sw = heightAtIndex(i + columns)
            val se = heightAtIndex(i + columns + 1)
            val u = x - col
            val v = z - row
            // Height is affine on either side of the NE–SW diagonal (u + v = 1).
            val split = if (dx + dz == 0.0) Double.POSITIVE_INFINITY else (1 - u - v) / (dx + dz)
            var t = enter
            var gap = y0 + dy * t - height(u + dx * t, v + dz * t, nw, ne, sw, se)
            if (gap <= CONTACT) return t
            while (t < leave) {
                val next = if (split > t && split < leave) split else leave
                val nextGap = y0 + dy * next - height(u + dx * next, v + dz * next, nw, ne, sw, se)
                if (nextGap <= CONTACT) {
                    if (nextGap >= 0.0) return next
                    return t + (next - t) * (gap / (gap - nextGap))
                }
                gap = nextGap
                t = next
            }
        }
        return null
    }

    private fun height(u: Double, v: Double, nw: Double, ne: Double, sw: Double, se: Double) =
        if (u + v <= 1.0) nw + u * (ne - nw) + v * (sw - nw)
        else se + (1 - u) * (sw - se) + (1 - v) * (ne - se)

    // Walk one strip at a time on the dominant axis. Inside a strip the ray moves at most
    // one cell on the other axis. Clip against closed cell bounds in travel order, so even
    // a zero-length corner contact appears once without a visited set or accumulating steps.
    private inline fun traverse(
        x: Double, z: Double, endX: Double, endZ: Double,
        visit: (col: Int, row: Int, enter: Double, leave: Double) -> Unit,
    ) {
        val dx = endX - x
        val dz = endZ - z
        require(dx.isFinite() && dz.isFinite())
        val swap = abs(dz) > abs(dx)
        val a = if (swap) z else x
        val b = if (swap) x else z
        val endA = if (swap) endZ else endX
        val da = if (swap) dz else dx
        val db = if (swap) dx else dz
        val lastA = (if (swap) rows else columns) - 2
        val lastB = (if (swap) columns else rows) - 2
        val low = maxOf(0, (ceil(minOf(a, endA)) - 1).toInt())
        val high = minOf(lastA, floor(maxOf(a, endA)).toInt())
        for (step in low..high) {
            val i = if (da < 0) high - step + low else step
            val near = if (da < 0) i + 1 else i
            val far = if (da < 0) i else i + 1
            val start = if (da == 0.0) 0.0 else maxOf(0.0, (near - a) / da)
            val stop = if (da == 0.0) 1.0 else minOf(1.0, (far - a) / da)
            val left = b + db * start
            val right = b + db * stop
            // Include one adjacent candidate for rounding at exact corners. The interval
            // comparison below rejects near misses without widening the ray.
            val first = maxOf(0, (floor(minOf(left, right)) - 1).toInt())
            val last = minOf(lastB, ceil(maxOf(left, right)).toInt())
            for (offset in first..last) {
                val j = if (db < 0) last - offset + first else offset
                var enter = start
                var leave = stop
                if (db == 0.0) {
                    if (b < j || b > j + 1) continue
                } else {
                    val t0 = (j - b) / db
                    val t1 = (j + 1 - b) / db
                    enter = maxOf(start, minOf(t0, t1))
                    leave = minOf(stop, maxOf(t0, t1))
                    if (enter > leave) continue
                }
                if (swap) visit(j, i, enter, leave) else visit(i, j, enter, leave)
            }
        }
    }

    private companion object {
        const val CONTACT = 1e-11 // metres, to absorb roundoff at a tangential crest
    }
}

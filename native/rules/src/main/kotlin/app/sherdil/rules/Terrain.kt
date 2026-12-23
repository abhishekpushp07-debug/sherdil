package app.sherdil.rules

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** The one ground that feet, eyes and bullets share. The mountain mesh replaces the map's flat zones behind this. */
interface Terrain {
    /** Metres above sea level. */
    fun height(at: Vec2): Double
    fun surface(at: Vec2): Surface

    /** Metres of room above the ground there, or null under the open sky. */
    fun ceiling(at: Vec2): Double? = null

    /** True when the whole map is level, so sight can skip looking up heights. */
    val level: Boolean get() = false

    /**
     * How far along the line it first comes down to this height above the ground, looking only from start to end, or null.
     * Both ends are above sea level. This answer samples the ground every quarter metre, so it is slow and can miss a sharp edge.
     * Zones have an exact answer below, and a mountain mesh needs its own too.
     */
    fun meets(from: Vec2, fromZ: Double, to: Vec2, toZ: Double, above: Double, start: Double = 0.0, end: Double = 1.0): Double? {
        val steps = max(1, ceil(distance(from, to) * (end - start) / SAMPLE_METRES).toInt())
        for (step in 0..steps) {
            val t = start + (end - start) * step / steps
            if (fromZ + (toZ - fromZ) * t <= height(between(from, to, t)) + above + HAIR) return t
        }
        return null
    }

    private companion object {
        const val SAMPLE_METRES = 0.25
    }
}

class ZoneTerrain(zones: List<Zone>) : Terrain {
    /** Copies of a world share this list, so it never changes. It is read by index, because an iterator is garbage every time. */
    private val zones = zones.toList()
    override val level = this.zones.all { it.ground == 0.0 }
    private val highest = this.zones.maxOfOrNull { it.ground }?.coerceAtLeast(0.0) ?: 0.0
    override fun height(at: Vec2) = zoneAt(at)?.ground ?: 0.0
    override fun surface(at: Vec2) = zoneAt(at)?.surface ?: Surface.GROUND
    override fun ceiling(at: Vec2) = zoneAt(at)?.ceiling

    private val grid = ZoneGrid.of(this.zones)

    private fun zoneAt(at: Vec2): Zone? {
        val grid = grid
        if (grid == null) {
            for (index in zones.indices) if (at in zones[index].shape) return zones[index]
            return null
        }
        val cell = grid.cell(at)
        if (cell < 0) return null
        for (index in grid.starts[cell] until grid.starts[cell + 1]) {
            val zone = zones[grid.touching[index]]
            if (at in zone.shape) return zone
        }
        return null
    }

    /** Goes from one change of ground to the next, so no ridge is too narrow. Flat ground lies between them. */
    override fun meets(from: Vec2, fromZ: Double, to: Vec2, toZ: Double, above: Double, start: Double, end: Double): Double? {
        // Nothing on the map is as high as the lowest part of the line.
        if (min(fromZ + (toZ - fromZ) * start, fromZ + (toZ - fromZ) * end) > highest + above + HAIR) return null
        val dx = to.x - from.x
        val dy = to.y - from.y
        var t = start
        while (true) {
            var ground = 0.0
            var next = end
            if (!level) for (index in zones.indices) {
                val zone = zones[index]
                val enter = zone.shape.enter(from, dx, dy)
                val leave = zone.shape.leave(from, dx, dy)
                if (leave - enter <= SLIVER || leave <= t + SLIVER) continue
                if (enter > t + SLIVER) {
                    next = min(next, enter)
                    continue
                }
                ground = zone.ground
                next = min(next, leave)
                // The zones after this one lie under it.
                break
            }
            val top = ground + above + HAIR
            val z = fromZ + (toZ - fromZ) * t
            if (z <= top) return t
            if (fromZ + (toZ - fromZ) * next <= top) return (t + (z - top) / (fromZ - toZ)).coerceIn(t, next)
            if (!(next < end - SLIVER)) return null
            t = next
        }
    }
}

/**
 * Square cells over all the zones, each with the zones that touch it, in the order of the map. Feet ask for heights hundreds of
 * times a tick, and a hillside has hundreds of zones. It never changes, so all copies of a world share it.
 */
private class ZoneGrid(private val west: Double, private val north: Double, private val metres: Double, private val columns: Int, private val rows: Int, bounds: List<DoubleArray>) {
    /** The zones of cell n are touching[starts[n]] up to touching[starts[n + 1]], without the last. */
    val starts = IntArray(columns * rows + 1)
    val touching: IntArray

    init {
        for (edges in bounds) eachCell(edges) { starts[it + 1]++ }
        for (cell in 1 until starts.size) starts[cell] += starts[cell - 1]
        touching = IntArray(starts.last())
        val filled = starts.copyOf()
        bounds.forEachIndexed { index, edges -> eachCell(edges) { touching[filled[it]++] = index } }
    }

    /** The cell of a place, or -1 when no zone is near. */
    fun cell(at: Vec2): Int {
        val column = column(at.x)
        val row = row(at.y)
        return if (column in 0 until columns && row in 0 until rows) row * columns + column else -1
    }

    // A place and an edge are rounded alike, so a place inside the edges is never put into a cell outside them.
    private fun column(x: Double) = ((x - west) / metres).toInt()
    private fun row(y: Double) = ((y - north) / metres).toInt()

    private inline fun eachCell(edges: DoubleArray, use: (Int) -> Unit) {
        for (row in row(edges[1])..row(edges[3])) for (column in column(edges[0])..column(edges[2])) use(row * columns + column)
    }

    companion object {
        private const val FINEST_METRES = 1.0
        private const val MOST_CELLS_A_SIDE = 256
        private const val MOST_ENTRIES = 1_000_000L

        /** Farther out than any map. There the edge of a circle is not exact enough any more. */
        private const val FAR = 100_000.0

        /** The edge of a circle is rounded, so its cells reach this much farther. */
        private const val SPARE = 1e-6

        /** Null when there is nothing to find, or when a zone is no zone of a map. Then the list itself is walked. */
        fun of(zones: List<Zone>): ZoneGrid? {
            val bounds = zones.map { zone -> zone.shape.bounds.also { it[0] -= SPARE; it[1] -= SPARE; it[2] += SPARE; it[3] += SPARE } }
            if (bounds.isEmpty() || !bounds.all { edges -> edges.all { it in -FAR..FAR } && edges[0] < edges[2] && edges[1] < edges[3] }) return null
            val west = bounds.minOf { it[0] }
            val north = bounds.minOf { it[1] }
            val width = bounds.maxOf { it[2] } - west
            val depth = bounds.maxOf { it[3] } - north
            val metres = max(FINEST_METRES, max(width, depth) / MOST_CELLS_A_SIDE)
            // Two cells more than fit, for the edges on both sides.
            val entries = bounds.sumOf { ((it[2] - it[0]) / metres + 2).toLong() * ((it[3] - it[1]) / metres + 2).toLong() }
            if (entries > MOST_ENTRIES) return null
            return ZoneGrid(west, north, metres, (width / metres).toInt() + 1, (depth / metres).toInt() + 1, bounds)
        }
    }
}

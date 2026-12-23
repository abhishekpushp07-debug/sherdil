package app.sherdil.game.bake

import app.sherdil.game.ridges.RidgeMesh
import app.sherdil.game.terrain.Chowki7
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt

/** Eight independently cullable 45° batches, clockwise from true north around the post. */
internal fun ridgeSectors(ridge: RidgeMesh): List<Geometry> {
    val p = ridge.positions
    val colors = ridge.colors
    val uv = ridge.duskUv
    val sectors = List(8) { Geometry(layer = 85) }
    val local = Array(8) { IntArray(p.size / 3) { -1 } }

    // Reuse within a sector. Neighbours copy the exact same source position and baked colour.
    fun vertex(sector: Int, source: Int): Int {
        val known = local[sector][source]
        if (known >= 0) return known
        val i = source * 3
        val rgb = (displayChannel(colors[i]) shl 16) or
            (displayChannel(colors[i + 1]) shl 8) or displayChannel(colors[i + 2])
        val id = sectors[sector].vertex(p[i], p[i + 1], p[i + 2], rgb,
            uv?.get(2 * source) ?: 0f, uv?.get(2 * source + 1) ?: 0f)
        local[sector][source] = id
        return id
    }

    // Assign whole triangles by centroid bearing. Keep the original winding even across north.
    val centre = Chowki7.post
    fun index(i: Int) = ridge.indices[i].toInt() and 65535
    for (i in ridge.indices.indices step 3) {
        val a = index(i)
        val b = index(i + 1)
        val c = index(i + 2)
        val east = p[a * 3] + p[b * 3] + p[c * 3] - 3 * centre.east
        val south = p[a * 3 + 2] + p[b * 3 + 2] + p[c * 3 + 2] - 3 * centre.south
        val sector = floor(atan2(east, -south) * 4.0 / PI).toInt() and 7
        sectors[sector].face(vertex(sector, a), vertex(sector, b), vertex(sector, c))
    }
    return sectors
}

private fun displayChannel(value: Float): Int {
    val c = if (value < 0.0031308) 12.92 * value else 1.055 * value.toDouble().pow(1.0 / 2.4) - 0.055
    return (255 * c).roundToInt().coerceIn(0, 255)
}

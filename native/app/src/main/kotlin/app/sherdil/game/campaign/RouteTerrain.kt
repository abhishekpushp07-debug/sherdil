package app.sherdil.game.campaign

import app.sherdil.game.expedition.Batch
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** A stitched strip under the walkable route. Two metre samples in the valley;
 * quadratic spacing outside it reserves the silhouette for the far range. */
internal fun routeTerrain(operation: Int): Batch {
    require(operation in 2..4)
    val columns = 139
    val rows = 181
    val crossing = operation == 4
    val vertices = columns * rows + 4 + if (crossing) CUT_X.size * CUT_Y.size else 0
    val cutFaces = (CUT_X.size - 1) * (CUT_Y.size - 1) - 6 * 3
    val faces = (columns - 1) * (rows - 1) * 6 + 6 + if (crossing) cutFaces * 6 else 0
    val points = ByteBuffer.allocateDirect(20 * vertices).order(ByteOrder.nativeOrder())
    val indices = ByteBuffer.allocateDirect(2 * faces).order(ByteOrder.nativeOrder())
    val seed = operation * 7.13
    val wall = when (operation) {
        2 -> .55
        3 -> 1.05
        else -> .72
    }
    for (row in 0 until rows) for (column in 0 until columns) {
        val x0 = 2.0 * (column - columns / 2)
        val away = maxOf(.0, abs(x0) - 62)
        val x = x0 * (1 + away * away * .00067)
        val end = maxOf(.0, row - 132.0)
        val north = row * 2 - 38 + .12 * end * end
        val side = maxOf(0.0, abs(x) - 18.0)
        val rise = maxOf(0.0, north - 192.0)
        val ribs = sin(x * .135 + north * .109 + seed) * .13 +
            cos(x * .27 - north * .043 + seed) * .085 + sin(x * .41 + north * .289) * .05
        val grain = sin(12.23 * x + north * 19.057 + seed) * 43758.5
        val chip = grain - kotlin.math.floor(grain)
        val crest = (1 - abs(sin(north * .029 + seed + x * .021))) * .32
        val spur = minOf(side, 148.0) * wall * (.53 + ribs + crest + chip * .08)
        val pass = minOf(rise, 210.0) * (.4 + ribs + chip * .08 + crest)
        val elevation = maxOf(spur, pass) + .25 * minOf(spur, pass)
        points.putFloat((80 + x).toFloat()).putFloat(elevation.toFloat()).putFloat((430 - north).toFloat())
        val light = (181 + chip * 52 + 17 * ribs).toInt().toByte()
        points.put(light).put(light).put(light).put(180.toByte()).putInt(0)
        // Keep the original grid layout for scenery sampling. Only replace the
        // eighteen quads between [-6,6] and [58,64], leaving no lid over the cut.
        if (crossing && x0 in -4.0..6.0 && north in 60.0..64.0) continue
        if (row > 0 && column > 0) {
            val p = row * columns + column
            val a = (p - columns - 1).toShort()
            val b = (p - columns).toShort()
            val c = (p - 1).toShort()
            val d = p.toShort()
            indices.putShort(a).putShort(b).putShort(c).putShort(c).putShort(b).putShort(d)
        }
    }
    // An actual far plane behind the peaks for the wide corners of the lens.
    val base = rows * columns
    for (y in listOf(-30f, 400f)) for (x in listOf(-1100f, 1100f)) {
        points.putFloat(x + 80f).putFloat(y).putFloat(-210f)
        points.putInt(-1).putInt(0)
    }
    for (index in intArrayOf(0, 1, 2, 2, 1, 3)) indices.putShort((base + index).toShort())
    if (crossing) bridgeCut(base + 4, points, indices)
    check(points.position() == vertices * 20 && indices.position() == faces * 2)
    points.flip()
    indices.flip()
    return Batch(floatArrayOf(80f, 190f, 130f, 1110f, 230f, 350f), vertices, faces, points, indices)
}

/** Trees belong to fixed terrain cells. Entering a cell never moves an existing trunk. */
internal fun routeDressing(operation: Int, north: Double, out: SceneSink, playerNorth: Double = north) {
    val first = kotlin.math.floor(north / 6.0).toInt() - 1
    // Extend toward the trailing group without sacrificing cells visible ahead of the soldier.
    val last = kotlin.math.floor(maxOf(north, playerNorth) / 6.0).toInt() + 12
    for (i in first..last) for (side in -1..1 step 2) {
        val seed = 23.5 * i + 18.31 * side + operation * 4.79
        if (operation == 4 && sin(seed) < -.16) continue
        val h = 1.29 + .66 * sin(seed * 9.71)
        val x = side * (15.3 + 2.6 * sin(seed))
        val y = i * 6.0 + 2.41 * cos(seed * 4.17)
        if (operation == 3 && y in 61.0..69.0) continue
        out.put(Feature.TREE, x, y, h)
        if (sin(seed * 3.4) > .23) out.put(Feature.TREE, 17.7 * side, y + 2.68, h * .72)
        if (operation == 2 && i % 4 == side && y > 3.0) out.put(Feature.HOUSE, 11.9 * side, y + 3.9, .85)
    }
}

// Additional samples let the narrow gorge descend below both suspended leaves
// while the rest of the ridge retains its two-metre terrain spacing.
private val CUT_X = doubleArrayOf(-6.0, -5.0, -4.74, -4.4, -4.0, -3.0, -2.0, -1.0,
    .0, 1.0, 2.0, 3.0, 4.0, 4.4, 4.74, 5.0, 6.0)
private val CUT_Y = doubleArrayOf(58.0, BRIDGE_SOUTH_BANK, 58.68, 59.0, 59.7,
    60.0, 60.5, 61.0, 61.6, 62.0, 62.32, BRIDGE_NORTH_BANK, 64.0)

private fun bridgeCut(base: Int, points: ByteBuffer, indices: ByteBuffer) {
    for ((row, north) in CUT_Y.withIndex()) for ((col, east) in CUT_X.withIndex()) {
        val depth = minOf((5.0 - abs(east)) / .6, (2.0 - abs(north - ROPE_NORTH)) / .5)
            .coerceIn(.0, 1.0)
        val chip = cos(col * 19.7 + row * 7.1) * sin(row * .8 - col * 2.81)
        val bed = -depth * (3.02 + .14 * chip)
        points.putFloat((80 + east).toFloat()).putFloat(bed.toFloat()).putFloat((430 - north).toFloat())
        val light = (194 + chip * 26 - depth * 129).toInt()
        points.put(light.toByte()).put((light + 2).toByte()).put((light + 4).toByte())
        points.put(180.toByte()).putInt(0)
        if (row == 0 || col == 0) continue
        val d = base + row * CUT_X.size + col
        val b = (d - CUT_X.size).toShort()
        val c = (d - 1).toShort()
        indices.putShort((d - CUT_X.size - 1).toShort()).putShort(b).putShort(c)
        indices.putShort(c).putShort(b).putShort(d.toShort())
    }
}

package app.sherdil.game.bake

import app.sherdil.game.terrain.HeightField
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

private const val WEST = 56.0
private const val COLUMNS = 768
private const val ROWS = 1152
private const val SCALE = 16
private const val CAST_X = 2.05
private const val CAST_Z = .465

/** R8 sunlight on the soil from east 56..104 m, south 0..72 m, with row zero at the north edge. */
internal fun trailLight(ground: HeightField, bank: Geometry): ByteArray {
    require(ground.width >= WEST + COLUMNS / SCALE && ground.depth >= ROWS / SCALE)
    if (bank.size == 0) return ByteArray(COLUMNS * ROWS) { 255.toByte() }
    val source = ByteBuffer.wrap(bank.encode()).order(ByteOrder.LITTLE_ENDIAN)
    val count = source.int
    val indices = source.int
    require(source.remaining() == count * 20 + indices * 2)
    val light = TrailShadow(ground, count)
    repeat(count) { vertex ->
        light.project(vertex, source.float.toDouble(), source.float.toDouble(), source.float.toDouble())
        source.position(source.position() + 8) // RGBA and normalised UVs
    }
    fun index() = source.short.toInt() and 65535
    repeat(indices / 3) { light.cast(index(), index(), index()) }
    return light.visibility()
}

private class TrailShadow(val ground: HeightField, count: Int) {
    // Project each shared vertex only once. All coordinates except lift are in texels.
    private val x = FloatArray(count)
    private val z = FloatArray(count)
    private val lift = FloatArray(count)
    private val endX = FloatArray(count)
    private val endZ = FloatArray(count)
    private val contact = FloatArray(COLUMNS * ROWS)
    private val samples = IntArray(COLUMNS * ROWS)
    private val polygon = FloatArray(8)

    private fun floor(east: Double, south: Double) = requireNotNull(
        ground.floor(east.coerceIn(0.0, ground.width), south.coerceIn(0.0, ground.depth)),
    ).up

    fun project(i: Int, east: Double, up: Double, south: Double) {
        x[i] = ((east - WEST) * SCALE).toFloat()
        z[i] = (south * SCALE).toFloat()
        lift[i] = (up - floor(east, south)).toFloat()
        if (lift[i] <= 0f) return
        // Bracket the first ground hit along a descending ray, including casters west
        // of the crop. A ray past the east or south margin cannot re-enter the map.
        val limit = minOf((105.0 - east) / CAST_X, (73.0 - south) / CAST_Z).coerceAtLeast(0.0)
        var low = 0.0
        var high = minOf(.5, lift[i].toDouble(), limit)
        fun above(t: Double) = up - t > floor(east + CAST_X * t, south + CAST_Z * t)
        while (high < limit && above(high)) {
            low = high
            high = minOf(limit, high + .5)
        }
        repeat(8) {
            val mid = (low + high) * .5
            if (above(mid)) low = mid else high = mid
        }
        endX[i] = x[i] + (high * CAST_X * SCALE).toFloat()
        endZ[i] = z[i] + (high * CAST_Z * SCALE).toFloat()
    }

    fun cast(a: Int, b: Int, c: Int) {
        val height = maxOf(lift[a], lift[b], lift[c])
        if (height <= 0f) return
        // Clip buried geometry at the soil before casting. The two cut points
        // give the true contact line of each blade or slab, even on a cross-slope.
        var start = -1
        var size = 0
        var from = c
        for (side in 0..2) {
            val to = if (side == 0) a else if (side == 1) b else c
            if ((lift[from] > 0f) != (lift[to] > 0f)) {
                val t = lift[from] / (lift[from] - lift[to])
                polygon[size] = x[from] + (x[to] - x[from]) * t
                polygon[size + 1] = z[from] + (z[to] - z[from]) * t
                if (start < 0) start = size else shadeContact(start, size, minOf(4.5f, 1.8f + height * 4f))
                size += 2
            }
            if (lift[to] > 0f) {
                polygon[size++] = endX[to]
                polygon[size++] = endZ[to]
            }
            from = to
        }
        triangle(2, 4)
        if (size == 8) triangle(4, 6)
    }

    private fun shadeContact(a: Int, b: Int, radius: Float) {
        val ax = polygon[a] - .5f
        val az = polygon[a + 1] - .5f
        val bx = polygon[b] - .5f
        val bz = polygon[b + 1] - .5f
        val dx = bx - ax
        val dz = bz - az
        val length2 = maxOf(1e-8f, dx * dx + dz * dz)
        val left = maxOf(0, (minOf(ax, bx) - radius).toInt())
        val right = minOf(COLUMNS - 1, (maxOf(ax, bx) + radius).toInt())
        val top = maxOf(0, (minOf(az, bz) - radius).toInt())
        val bottom = minOf(ROWS - 1, (maxOf(az, bz) + radius).toInt())
        for (row in top..bottom) for (col in left..right) {
            val t = (((col - ax) * dx + (row - az) * dz) / length2).coerceIn(0f, 1f)
            val u = col - ax - dx * t
            val v = row - az - dz * t
            val falloff = maxOf(0f, 1f - (u * u + v * v) / (radius * radius))
            val i = row * COLUMNS + col
            contact[i] = maxOf(contact[i], falloff * falloff)
        }
    }

    // One bit per subpixel. The union preserves thin grass and overlapping
    // triangles without darkening a patch twice or allocating a 4x image.
    private fun triangle(b: Int, c: Int) {
        val ax = polygon[0] * 4f - .5f
        val az = polygon[1] * 4f - .5f
        val bx = polygon[b] * 4f - .5f
        val bz = polygon[b + 1] * 4f - .5f
        val cx = polygon[c] * 4f - .5f
        val cz = polygon[c + 1] * 4f - .5f
        val area = (bx - ax) * (cz - az) - (bz - az) * (cx - ax)
        if (abs(area) < 1e-6f) return
        val left = maxOf(0, minOf(ax, bx, cx).toInt())
        val right = minOf(COLUMNS * 4 - 1, maxOf(ax, bx, cx).toInt())
        val top = maxOf(0, minOf(az, bz, cz).toInt())
        val bottom = minOf(ROWS * 4 - 1, maxOf(az, bz, cz).toInt())
        for (row in top..bottom) for (col in left..right) {
            val u = ((col - ax) * (cz - az) - (row - az) * (cx - ax)) / area
            val v = ((row - az) * (bx - ax) - (col - ax) * (bz - az)) / area
            if (u < 0f || v < 0f || u + v > 1f) continue
            val i = (row shr 2) * COLUMNS + (col shr 2)
            val bit = (row and 3) * 4 + (col and 3)
            samples[i] = samples[i] or (1 shl bit)
        }
    }

    fun visibility(): ByteArray {
        for (i in samples.indices) samples[i] = samples[i].countOneBits()
        return ByteArray(samples.size) { i ->
            val col = i % COLUMNS
            val west = if (col == 0) i else i - 1
            val east = if (col == COLUMNS - 1) i else i + 1
            val north = if (i < COLUMNS) i else i - COLUMNS
            val south = if (i + COLUMNS >= samples.size) i else i + COLUMNS
            val covered = 4 * samples[i] + samples[west] + samples[east] + samples[north] + samples[south]
            val sun = 255f - 130f * (covered / 128f)
            (sun + (60f - sun) * contact[i] + .5f).toInt().toByte()
        }
    }
}

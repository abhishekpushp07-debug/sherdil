package app.sherdil.game.bake

import app.sherdil.game.terrain.HeightField
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

private const val WIDTH = 512
private const val HEIGHT = 704
private const val TEXEL = 160f / WIDTH
private const val STRIDE = 20
private const val EAST = 0.88f / 0.43f
private const val SOUTH = 0.20f / 0.43f

/** Unsigned R8 visibility. Row zero is north and the first column is west. */
internal fun canopyLight(ground: HeightField, forest: List<Geometry>): ByteArray {
    require(ground.width == 160.0 && ground.depth == 220.0)
    if (forest.isEmpty()) return ByteArray(WIDTH * HEIGHT) { 255.toByte() }

    val trees = forest.map { ByteBuffer.wrap(it.encode()).order(ByteOrder.LITTLE_ENDIAN) }
    val receivers = FloatArray(WIDTH * HEIGHT) { i ->
        val x = (i % WIDTH + 0.5) * TEXEL
        val z = (i / WIDTH + 0.5) * TEXEL
        checkNotNull(ground.floor(x, z)).up.toFloat()
    }
    val contact = FloatArray(receivers.size)
    val blocked = FloatArray(receivers.size)
    val sun = SunMap(ground)

    // Centre and rim of a small solar disc. Its projection is longer along the slope of the ray.
    val east = floatArrayOf(0f, .084f, .042f, -.042f, -.084f, -.042f, .042f)
    val south = floatArrayOf(0f, 0f, .038f, .038f, 0f, -.038f, -.038f)
    for (sample in east.indices) {
        val dx = EAST + east[sample]
        val dz = SOUTH + south[sample]
        sun.clear()
        for (tree in trees) {
            val count = tree.getInt(0)
            val indexCount = tree.getInt(4)
            val firstIndex = 8 + count * STRIDE
            require(tree.limit() == firstIndex + indexCount * 2)
            val projected = FloatArray(count * 3)
            for (vertex in 0 until count) {
                val offset = 8 + vertex * STRIDE
                val x = tree.getFloat(offset)
                val y = tree.getFloat(offset + 4)
                val z = tree.getFloat(offset + 8)
                if (sample == 0) {
                    // Silhouette trees outside the map still cast shadows onto the playable edge.
                    val floor = ground.floor(x.toDouble(), z.toDouble())
                    if (floor != null && y < floor.up) rootShade(contact, x, z)
                }
                projected[vertex * 3] = sun.project(x, y, dx)
                projected[vertex * 3 + 1] = y
                projected[vertex * 3 + 2] = sun.project(z, y, dz)
            }
            fun index(offset: Int) = (tree.getShort(offset).toInt() and 65535) * 3
            for (i in firstIndex until tree.limit() step 6) {
                sun.triangle(projected, index(i), index(i + 2), index(i + 4))
            }
        }
        for (i in receivers.indices) {
            val y = receivers[i]
            val x = sun.project((i % WIDTH + .5f) * TEXEL, y, dx)
            val z = sun.project((i / WIDTH + .5f) * TEXEL, y, dz)
            blocked[i] += sun.coverage(x, z, y)
        }
    }
    return ByteArray(receivers.size) { i ->
        // Retain diffuse skylight beneath the crown. Contact also occludes part of the sky.
        val direct = 1f - .49f * blocked[i] / east.size
        (255f * direct * (1f - .45f * contact[i]) + .5f).toInt().toByte()
    }
}

// Only the buried trunk flare contributes. Max keeps a dense ring from darkening twice.
private fun rootShade(contact: FloatArray, east: Float, south: Float) {
    val cx = east / TEXEL - .5f
    val cz = south / TEXEL - .5f
    for (z in maxOf(0, cz.toInt() - 6)..minOf(HEIGHT - 1, cz.toInt() + 6)) {
        for (x in maxOf(0, cx.toInt() - 6)..minOf(WIDTH - 1, cx.toInt() + 6)) {
            val d2 = (x - cx) * (x - cx) + (z - cz) * (z - cz)
            val falloff = (1f - d2 / 36f).coerceAtLeast(0f)
            val i = z * WIDTH + x
            contact[i] = maxOf(contact[i], falloff * falloff * falloff)
        }
    }
}

/** Shear along the light so a ray has constant projected X,Z. Highest Y is nearest the sun. */
private class SunMap(ground: HeightField) {
    private val base = ground.report.lowest.up.toFloat()
    private val range = ground.report.crest.up.toFloat() - base
    private val width = (WIDTH + range * (EAST + .09f) / TEXEL).toInt() * 2 + 4
    private val height = (HEIGHT + range * (SOUTH + .04f) / TEXEL).toInt() * 2 + 4
    private val depth = FloatArray(width * height)

    fun clear() = depth.fill(Float.NEGATIVE_INFINITY)
    fun project(axis: Float, y: Float, slope: Float) = (axis + (y - base) * slope) * (2f / TEXEL)

    fun triangle(p: FloatArray, a: Int, b: Int, c: Int) {
        val ax = p[a]
        val az = p[a + 2]
        val bx = p[b] - ax
        val bz = p[b + 2] - az
        val cx = p[c] - ax
        val cz = p[c + 2] - az
        val area = bx * cz - bz * cx
        if (abs(area) < 1e-6f) return
        val left = maxOf(0, minOf(ax, p[b], p[c]).toInt())
        val right = minOf(width - 1, maxOf(ax, p[b], p[c]).toInt())
        val top = maxOf(0, minOf(az, p[b + 2], p[c + 2]).toInt())
        val bottom = minOf(height - 1, maxOf(az, p[b + 2], p[c + 2]).toInt())
        for (z in top..bottom) for (x in left..right) {
            val u = ((x - ax) * cz - (z - az) * cx) / area
            val v = ((z - az) * bx - (x - ax) * bz) / area
            if (u < 0f || v < 0f || u + v > 1f) continue
            val y = p[a + 1] + u * (p[b + 1] - p[a + 1]) + v * (p[c + 1] - p[a + 1])
            val i = z * width + x
            depth[i] = maxOf(depth[i], y)
        }
    }

    // Filter the four visibility comparisons, so empty space never interpolates a false depth.
    fun coverage(x: Float, z: Float, y: Float): Float {
        val i = z.toInt() * width + x.toInt()
        val u = x - x.toInt()
        val v = z - z.toInt()
        fun blocked(at: Int) = if (depth[at] > y + .02f) 1f else 0f
        val top = (1 - u) * blocked(i) + u * blocked(i + 1)
        val bottom = (1 - u) * blocked(i + width) + u * blocked(i + width + 1)
        return (1 - v) * top + v * bottom
    }
}

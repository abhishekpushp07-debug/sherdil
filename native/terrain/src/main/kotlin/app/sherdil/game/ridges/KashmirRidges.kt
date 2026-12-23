package app.sherdil.game.ridges

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/** Render-only triangle belt. XYZ metres, linear RGB for an unlit material and unsigned 16-bit indices. */
class RidgeMesh internal constructor(
    val positions: FloatArray,
    val colors: FloatArray,
    val indices: ShortArray,
)

/** A stationary, fictional alpine basin. Generate once at scene load and upload in near-to-far order. */
object KashmirRidges {
    // Bearing in degrees clockwise from north, then apparent rise per 100 m of run.
    // The split north summit, long east spur, southern fans and west pass each have
    // their own shoulder lines. The three combs overlap differently as the eye moves.
    private val foothills = intArrayOf(
        0, 11, 14, 16, 24, 14, 35, 24, 43, 21, 56, 9, 73, 13, 80, 12, 91, 22,
        99, 18, 111, 19, 130, 10, 146, 15, 160, 12, 179, 8, 187, 13, 211, 16,
        219, 13, 231, 24, 236, 23, 251, 13, 257, 15, 271, 7, 287, 18, 300, 13,
        318, 24, 326, 23, 342, 9, 355, 13, 360, 11,
    )
    private val escarpment = intArrayOf(
        0, 24, 10, 27, 19, 38, 22, 34, 26, 35, 32, 27, 43, 30, 55, 17, 70, 29,
        79, 26, 85, 34, 93, 29, 101, 31, 119, 18, 137, 26, 153, 20, 167, 14,
        173, 17, 192, 10, 206, 22, 220, 26, 237, 25, 248, 35, 255, 31, 268, 13,
        273, 14, 280, 27, 288, 35, 294, 29, 307, 21, 321, 31, 337, 19, 353, 29, 360, 24,
    )
    private val divide = intArrayOf(
        0, 39, 3, 48, 6, 46, 9, 40, 13, 39, 18, 32, 27, 36, 36, 29, 45, 38,
        49, 35, 51, 36, 60, 26, 72, 34, 79, 35, 84, 43, 89, 37, 97, 36, 106, 29,
        113, 27, 120, 20, 133, 25, 141, 32, 151, 24, 165, 21, 181, 17, 195, 23,
        207, 19, 216, 28, 231, 30, 245, 26, 250, 34, 257, 41, 260, 36, 267, 23,
        271, 22, 275, 25, 283, 39, 286, 36, 291, 38, 303, 24, 314, 33, 323, 27,
        333, 37, 339, 34, 349, 46, 352, 45, 356, 53, 358, 50, 360, 39,
    )

    fun build(centerX: Float = 80f, centerZ: Float = 110f): List<RidgeMesh> {
        require(centerX.isFinite() && centerZ.isFinite())
        return listOf(
            belt(foothills, 960, 13, 0f, 162f, centerX, centerZ),
            belt(escarpment, 1296, 17, 160f, 235f, centerX, centerZ),
            belt(divide, 1728, 20, 236f, 325f, centerX, centerZ),
        )
    }

    private fun belt(
        profile: IntArray, columns: Int, crest: Int, base: Float, radius: Float,
        centerX: Float, centerZ: Float,
    ): RidgeMesh {
        val rows = crest + 2
        val p = FloatArray(3 * columns * rows)
        val colors = FloatArray(p.size)
        val indices = ShortArray(6 * columns * (rows - 1))
        var key = 0
        for (col in 0 until columns) {
            val degrees = 360f * col / columns
            while (degrees > profile[key + 2]) key += 2
            val fraction = (degrees - profile[key]) / (profile[key + 2] - profile[key])
            val angle = 2 * PI * col / columns
            val dx = sin(angle).toFloat()
            val dz = -cos(angle).toFloat()
            val u = dx * radius
            val v = dz * radius
            // The rectangular foot lies just beyond the map, beneath the visual terrain apron.
            val foot = if (base == 0f) minOf(80.5f / abs(dx), 110.5f / abs(dz)) else base
            val top = radius + 17f * noise(u / 45f, v / 45f) + 4f * noise(u / 13f, v / 13f)
            val slope = mix(profile[key + 1].toFloat(), profile[key + 3].toFloat(), fraction)
            val peak = top * .01f * (slope + 1.8f * noise(u / 9f, v / 9f) + noise(u / 3f, v / 3f))
            for (row in 0 until rows) {
                val t = row.toFloat() / crest
                val r = if (row > crest) top + 34f else mix(foot, top, t)
                val i = 3 * (row * columns + col)
                p[i] = dx * r
                p[i + 2] = dz * r
                p[i + 1] = when (row) {
                    0, crest + 1 -> -8f
                    crest -> peak
                    else -> face(u, v, dx * r, dz * r, peak, t)
                }
                if (row == 0) continue
                // Shared vertices across true north, including the normals used for lighting.
                val a = (row - 1) * columns + col
                val b = (row - 1) * columns + (col + 1) % columns
                val c = a + columns
                val d = b + columns
                val k = 6 * a
                indices[k] = a.toShort()
                indices[k + 1] = b.toShort()
                indices[k + 2] = c.toShort()
                indices[k + 3] = c.toShort()
                indices[k + 4] = b.toShort()
                indices[k + 5] = d.toShort()
            }
        }
        illuminate(p, colors, columns, crest)
        for (i in p.indices step 3) {
            p[i] += centerX
            p[i + 2] += centerZ
        }
        return RidgeMesh(p, colors, indices)
    }

    private fun face(u: Float, v: Float, x: Float, z: Float, peak: Float, t: Float): Float {
        // Flutes follow the fall line. A lateral warp bends their outlets into eroded fans.
        val bend = 8f * noise(x / 31f, z / 31f) + 2f * noise(x / 9f, z / 9f)
        val ribs = .5f - abs(noise((u + bend) / 14f, (v - bend) / 14f))
        val channels = .4f - abs(noise((u - bend) / 5f, (v + bend) / 5f))
        val cuts = noise(x / 13f, z / 13f) + .45f * noise(x / 4f, z / 4f)
        val relief = .27f * ribs + .12f * channels + .09f * cuts
        val section = t * (.53f + .47f * t) + 4f * t * (1f - t) * relief
        return maxOf(.6f, peak * section)
    }

    private fun illuminate(p: FloatArray, rgb: FloatArray, columns: Int, crest: Int) {
        val stride = 3 * columns
        for (i in p.indices step 3) {
            val row = i / stride
            val col = i % stride
            val a = if (col == 0) i + stride - 3 else i - 3
            val b = if (col == stride - 3) i - stride + 3 else i + 3
            val c = if (row == 0) i else i - stride
            val d = if (row >= crest) i else i + stride
            val ux = p[b] - p[a]
            val uy = p[b + 1] - p[a + 1]
            val uz = p[b + 2] - p[a + 2]
            val vx = p[d] - p[c]
            val vy = p[d + 1] - p[c + 1]
            val vz = p[d + 2] - p[c + 2]
            val nx = uy * vz - uz * vy
            val ny = uz * vx - ux * vz
            val nz = ux * vy - uy * vx
            val length = sqrt(nx * nx + ny * ny + nz * nz)
            val up = ny / length
            val sun = ((-.86f * nx + .39f * ny + .33f * nz) / length).coerceIn(0f, 1f)
            val x = p[i]
            val h = p[i + 1]
            val z = p[i + 2]
            val fleck = noise(x / 4f, z / 4f)
            val bedding = noise(.18f * h + .042f * x - .07f * z, .024f * z + .033f * x)
            val ledge = (up - .65f) * 2f
            val frostLine = 75f + 13f * bedding + 8f * fleck + 10f * sun - ledge * 19f
            val snow = smooth((h - frostLine) / 14f) *
                smooth((up - .42f + .12f * fleck + (h - 100f) * .002f) / .22f)
            val rock = (.79f + .21f * bedding + .13f * fleck + .11f * ledge).coerceAtLeast(.3f)
            val haze = (.06f + .42f * smooth((sqrt(x * x + z * z) - 140f) / 190f) - .001f * h)
                .coerceIn(.015f, .55f)
            val red = mix(rock * (.029f + .20f * sun), .26f + .74f * sun, snow)
            val green = mix(rock * (.038f + .16f * sun), .39f + .58f * sun, snow)
            val blue = mix(rock * (.057f + .12f * sun), .57f + .32f * sun, snow)
            rgb[i] = mix(red, .265f, haze)
            rgb[i + 1] = mix(green, .38f, haze)
            rgb[i + 2] = mix(blue, .50f, haze)
        }
    }

    // Sample in world coordinates so even the smallest detail is continuous at 360 degrees.
    private fun noise(x: Float, z: Float): Float {
        val a = floor(x).toInt()
        val b = floor(z).toInt()
        val tx = smooth(x - a)
        val tz = smooth(z - b)
        return mix(
            mix(sample(a, b), sample(a + 1, b), tx),
            mix(sample(a, b + 1), sample(a + 1, b + 1), tx),
            tz,
        )
    }

    private fun sample(x: Int, z: Int): Float {
        var bits = x * 374761393 + z * 668265263
        bits = (bits xor (bits ushr 13)) * 1274126177
        return (bits xor (bits ushr 16)) / 2147483648f
    }

    private fun smooth(value: Float): Float {
        val t = value.coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
}

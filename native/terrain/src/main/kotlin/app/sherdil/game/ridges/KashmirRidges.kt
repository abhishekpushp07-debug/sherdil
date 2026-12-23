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
    /** Dusk only. Direct light after local occlusion and the upward normal component. */
    internal val duskUv: FloatArray?,
)

/** A stationary, fictional alpine basin. Generate once at scene load and upload in near-to-far order. */
object KashmirRidges {
    // Bearing in degrees clockwise from north, then relative prominence within the range.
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
        0, 38, 3, 48, 4, 45, 6, 46, 9, 39, 11, 41, 13, 39, 18, 32, 27, 36, 36, 29, 45, 38,
        49, 35, 51, 36, 60, 26, 72, 34, 79, 35, 84, 43, 89, 37, 97, 36, 106, 29,
        113, 27, 120, 20, 133, 25, 141, 32, 151, 24, 165, 21, 181, 17, 195, 23,
        207, 19, 216, 28, 231, 30, 245, 26, 250, 34, 257, 41, 260, 36, 267, 23,
        271, 22, 275, 25, 283, 39, 286, 36, 291, 38, 303, 24, 314, 33, 323, 27,
        333, 37, 339, 34, 343, 41, 346, 40, 349, 46, 352, 44, 356, 53, 358, 49, 360, 38,
    )

    // A broad run up to the crest leaves room for slumped debris and snow benches.
    private enum class Range(val base: Float, val radius: Float, val rise: Float) {
        WOODS(0f, 177f, .54f),
        // Circular feet must clear the rectangular map's 136.02 m corner radius.
        ROCK(139f, 254f, .69f),
        ICE(174f, 338f, .89f),
    }

    fun build(centerX: Float = 80f, centerZ: Float = 110f, dusk: Boolean = false): List<RidgeMesh> {
        require(centerX.isFinite() && centerZ.isFinite())
        return listOf(
            belt(foothills, 960, 13, Range.WOODS, centerX, centerZ, dusk),
            belt(escarpment, 1296, 17, Range.ROCK, centerX, centerZ, dusk),
            belt(divide, 1728, 20, Range.ICE, centerX, centerZ, dusk),
        )
    }

    private fun belt(
        profile: IntArray, columns: Int, crest: Int, range: Range,
        centerX: Float, centerZ: Float, dusk: Boolean,
    ): RidgeMesh {
        val rows = crest + 2
        val p = FloatArray(3 * columns * rows)
        val colors = FloatArray(p.size)
        val indices = ShortArray(6 * columns * (rows - 1))
        for (col in 0 until columns) {
            val degrees = 360f * col / columns
            val angle = 2 * PI * col / columns
            val dx = sin(angle).toFloat()
            val dz = -cos(angle).toFloat()
            val u = dx * range.radius
            val v = dz * range.radius
            // The rectangular foot lies just beyond the map, beneath the visual terrain apron.
            val foot = if (range == Range.WOODS) minOf(80.5f / abs(dx), 110.5f / abs(dz)) else range.base
            val top = range.radius + 14f * noise(u / 61f, v / 61f) + 3f * noise(u / 25f, v / 25f)
            val slope = prominence(profile, degrees)
            val flank = .5f * slope + .25f * (prominence(profile, degrees - 3f) + prominence(profile, degrees + 3f))
            val mass = top * .01f * range.rise * (flank + 1.2f * noise(u / 40f, v / 40f))
            val serration = if (range == Range.ICE) 1.65f else .55f
            val peak = top * .01f * range.rise * (slope + 1.45f * noise(u / 12f, v / 12f) +
                serration * noise(u / 3.8f, v / 3.8f))
            for (row in 0 until rows) {
                val t = row.toFloat() / crest
                val r = if (row > crest) top + 34f else mix(foot, top, t)
                val i = 3 * (row * columns + col)
                p[i] = dx * r
                p[i + 2] = dz * r
                p[i + 1] = when (row) {
                    0, crest + 1 -> -8f
                    crest -> peak
                    // Erosion widens the lower slopes. Only the last ledges inherit
                    // the fine teeth of the skyline, so they don't form vertical ribs.
                    else -> face(dx * r, dz * r, mix(mass, peak, smooth((t - .86f) / .14f)), t, range)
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
        val duskUv = if (dusk) FloatArray(2 * columns * rows) else null
        illuminate(p, colors, columns, crest, range, duskUv)
        for (i in p.indices step 3) {
            p[i] += centerX
            p[i + 2] += centerZ
        }
        return RidgeMesh(p, colors, indices, duskUv)
    }

    private fun prominence(profile: IntArray, bearing: Float): Float {
        val degrees = (bearing + 360f) % 360f
        var key = 0
        while (degrees > profile[key + 2]) key += 2
        val fraction = (degrees - profile[key]) / (profile[key + 2] - profile[key])
        return mix(profile[key + 1].toFloat(), profile[key + 3].toFloat(), fraction)
    }

    private fun face(x: Float, z: Float, peak: Float, t: Float, range: Range): Float {
        val weathering = 4f * t * (1f - t)
        val shoulder = noise(x / 43f, z / 43f)
        if (range == Range.WOODS) {
            val rolling = t * (1.45f - .45f * t) + weathering * (.14f * shoulder + .04f * noise(x / 14f, z / 14f))
            return maxOf(.6f, peak * rolling)
        }
        // Erosion acts in world space, crossing the radial mesh. A sloping bed of
        // resistant rock interrupts each broad cirque and forms shelves in the scree.
        val channel = abs(noise((x + 16f * shoulder) / 24f, (z - 13f * shoulder) / 29f))
        val slope = t * (.78f + .22f * t)
        val bowl = peak * (slope + weathering * (.105f * shoulder + .056f * (.37f - channel)))
        val bed = bedding(x, bowl, z)
        return maxOf(.6f, bowl + weathering * (4.8f * bed + 1.4f * noise(x / 10f, z / 10f)))
    }

    private fun bedding(x: Float, h: Float, z: Float): Float {
        val dip = .13f * x - .09f * z + 13f * noise(x / 58f, z / 58f)
        return noise((h + dip) / 10f, (x + z) / 45f)
    }

    private fun illuminate(
        p: FloatArray, rgb: FloatArray, columns: Int, crest: Int, range: Range, duskUv: FloatArray?,
    ) {
        val stride = 3 * columns
        // Match the visible sun in valley.mat, in east, up, south coordinates.
        val duskLength = sqrt(.88f * .88f + .43f * .43f + .20f * .20f)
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
            val direct = if (duskUv == null) {
                ((-.91f * nx + .36f * ny + .18f * nz) / length).coerceIn(0f, 1f)
            } else {
                ((-.88f * nx + .43f * ny - .20f * nz) / (length * duskLength)).coerceIn(0f, 1f)
            }
            val x = p[i]
            val h = p[i + 1]
            val z = p[i + 2]
            val fleck = noise(x / 5f, z / 5f)
            val hollow = smooth(((p[a + 1] + p[b + 1]) * .5f - h) * .65f)
            val sun = direct * (1f - .55f * hollow)
            if (duskUv != null) {
                val uv = 2 * (i / 3)
                duskUv[uv] = sun
                duskUv[uv + 1] = up.coerceIn(0f, 1f)
            }
            if (range == Range.WOODS) {
                val grove = noise(x / 14f, z / 14f)
                val grass = smooth((grove + .4f * fleck + sun - .67f) * 1.75f)
                val light = (.54f + .68f * sun + .17f * fleck) * (1f - .38f * hollow)
                rgb[i] = .009f + light * mix(.027f, .17f, grass)
                rgb[i + 1] = .017f + light * mix(.068f, .18f, grass)
                rgb[i + 2] = .019f + light * mix(.044f, .085f, grass)
                continue
            }
            val bed = bedding(x, h, z)
            val high = smooth((h - 46f) / 77f)
            val frostLine = 44f + 11f * sun + 13f * bed - 17f * up - 7f * fleck
            val retention = up + .24f * high - .21f * bed + .095f * fleck
            val snow = smooth((h - frostLine) / 17f) * smooth((retention - .61f) / .21f)
            val grit = (.83f + .28f * bed + .16f * fleck) * (1f - .33f * hollow)
            val iron = smooth((bed + fleck * .4f) * 1.4f)
            val rockR = grit * (.033f + (.13f + .13f * iron) * sun)
            val rockG = grit * (.062f + (.14f + .06f * iron) * sun)
            val rockB = grit * (.102f + (.16f - .05f * iron) * sun)
            val bounce = (.09f + sqrt(sun)) * (1f - .38f * hollow)
            val red = mix(rockR, .26f + .66f * bounce, snow)
            val green = mix(rockG, .40f + .53f * bounce, snow)
            val blue = mix(rockB, .59f + .35f * bounce, snow)
            // Cool valley air is densest below the snowfields and clears at the divide.
            val haze = if (range == Range.ROCK) .16f + .24f * (1f - smooth(h / 70f))
                else .22f + .33f * (1f - high)
            rgb[i] = mix(red, .275f, haze)
            rgb[i + 1] = mix(green, .409f, haze)
            rgb[i + 2] = mix(blue, .55f, haze)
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

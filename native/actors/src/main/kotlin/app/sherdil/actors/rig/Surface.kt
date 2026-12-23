package app.sherdil.actors.rig

import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/** What a thing is made of. [height] is its fine relief, shared by the pictures and by the small tiling textures of the phone. */
enum class Surface(val roughness: Double, val metal: Double = 0.0) {
    CANVAS(0.92), WEBBING(0.82), RUBBER(0.55), METAL(0.38, 0.85), SKIN(0.70), GLOVE(0.62), GLASS(0.06), WOOD(0.58), CAMOUFLAGE(0.92);

    /**
     * Height in metres at a place given in metres along the material. It repeats every [TILE].
     * Relief finer than about two [pixel]s fades out, so nothing sparkles from afar.
     */
    fun height(u: Double, v: Double, pixel: Double = 0.0): Double {
        fun wave(at: Double, length: Double) = if (length < 2 * pixel) 0.0 else sin(2 * PI * at / length) * shown(length, pixel)
        fun rough(length: Double, seed: Int = 0) = if (length < 2 * pixel) 0.0 else noise(u, v, length, seed) * shown(length, pixel)
        return when (this) {
            CANVAS, CAMOUFLAGE -> 0.00006 * wave(u, 0.002) * wave(v, 0.002) + 0.0007 * rough(0.032) + 0.00025 * rough(0.008, 1)
            WEBBING -> 0.00028 * wave(v, 0.004) + 0.00006 * wave(u, 0.002)
            RUBBER -> 0.00012 * rough(0.004)
            METAL -> 0.00001 * rough(0.002)
            SKIN -> 0.00009 * rough(0.002) + 0.00015 * rough(0.008, 1)
            GLOVE -> 0.0002 * rough(0.004) + 0.0004 * rough(0.016, 1)
            GLASS -> 0.0
            WOOD -> 0.00012 * wave(u + 0.004 * noise(u, v, 0.064, 2), 0.004)
        }
    }

    /** The colour of the bare material, which a vertex colour multiplies. White for all but printed cloth, whose print repeats every [PRINT]. */
    fun colour(u: Double, v: Double): Vec3 = if (this == CAMOUFLAGE) camouflage(u, v) else WHITE

    companion object {
        /** Every wavelength above divides this evenly. */
        const val TILE = 0.128
        const val PRINT = 0.512
        private val WHITE = Vec3(1.0, 1.0, 1.0)
    }
}

private fun shown(length: Double, pixel: Double) = if (pixel == 0.0) 1.0 else smooth(2 * pixel, 5 * pixel, length)

/** Goes gently from 0 at [from] to 1 at [to], which may be the smaller of the two. */
fun smooth(from: Double, to: Double, x: Double): Double {
    val t = ((x - from) / (to - from)).coerceIn(0.0, 1.0)
    return t * t * (3 - 2 * t)
}

/** A screen colour in linear light. */
fun colour(hex: Int): Vec3 {
    fun channel(shift: Int) = ((hex shr shift and 255) / 255.0).let { if (it < 0.04045) it / 12.92 else Math.pow((it + 0.055) / 1.055, 2.4) }
    return Vec3(channel(16), channel(8), channel(0))
}

private val OLIVE = colour(0x4d4d3d)
private val EARTH = colour(0x544d40)
private val MOSS = colour(0x3f4334)
private val BARK = colour(0x3e3930)

/** Printed blotches of olive and earth with frayed edges, washed pale and grey. */
private fun camouflage(u: Double, v: Double): Vec3 {
    fun blotch(length: Double, seed: Int) =
        noise(u, v, length, seed, Surface.PRINT) + 0.45 * noise(u, v, length / 4, seed + 1, Surface.PRINT) + 0.25 * noise(u, v, length / 16, seed + 2, Surface.PRINT)
    var c = mix(OLIVE, EARTH, smooth(0.0, 0.10, blotch(0.128, 3)))
    c = mix(c, MOSS, smooth(0.30, 0.40, blotch(0.064, 6)))
    c = mix(c, BARK, smooth(0.42, 0.52, blotch(0.064, 9)))
    return c * (1 + 0.06 * noise(u, v, 0.004, 12, Surface.PRINT))
}

/** Smooth bumps of about one [length] between -1 and 1, repeating every [tile]. */
private fun noise(u: Double, v: Double, length: Double, seed: Int, tile: Double = Surface.TILE): Double {
    val cells = Math.round(tile / length).toInt()
    val x = floor(u / length)
    val y = floor(v / length)
    val fx = smooth(0.0, 1.0, u / length - x)
    val fy = smooth(0.0, 1.0, v / length - y)
    fun corner(dx: Int, dy: Int): Double {
        var h = Math.floorMod(x.toLong() + dx, cells) * 73856093 xor Math.floorMod(y.toLong() + dy, cells) * 19349663 xor seed * 83492791
        h = (h xor (h ushr 13)) * 1274126177
        return ((h xor (h ushr 16)) and 0xffff) / 32767.5 - 1
    }
    return mix(mix(corner(0, 0), corner(1, 0), fx), mix(corner(0, 1), corner(1, 1), fx), fy)
}

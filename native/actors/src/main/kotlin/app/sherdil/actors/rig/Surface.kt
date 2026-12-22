package app.sherdil.actors.rig

import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/** What a thing is made of. [height] is its fine relief, shared by the pictures and by the small tiling textures of the phone. */
enum class Surface(val roughness: Double, val metal: Double = 0.0) {
    CANVAS(0.92), WEBBING(0.82), RUBBER(0.55), METAL(0.38, 0.85), SKIN(0.52), GLOVE(0.62), GLASS(0.06), WOOD(0.58);

    /**
     * Height in metres at a place given in metres along the material. It repeats every [TILE].
     * Relief finer than about two [pixel]s fades out, so nothing sparkles from afar.
     */
    fun height(u: Double, v: Double, pixel: Double = 0.0): Double {
        fun wave(at: Double, length: Double) = if (length < 2 * pixel) 0.0 else sin(2 * PI * at / length) * shown(length, pixel)
        fun rough(length: Double, seed: Int = 0) = if (length < 2 * pixel) 0.0 else noise(u, v, length, seed) * shown(length, pixel)
        return when (this) {
            CANVAS -> 0.00006 * wave(u, 0.002) * wave(v, 0.002) + 0.0007 * rough(0.032) + 0.00025 * rough(0.008, 1)
            WEBBING -> 0.00028 * wave(v, 0.004) + 0.00006 * wave(u, 0.002)
            RUBBER -> 0.00012 * rough(0.004)
            METAL -> 0.00001 * rough(0.002)
            SKIN -> 0.00009 * rough(0.002) + 0.00015 * rough(0.008, 1)
            GLOVE -> 0.0002 * rough(0.004) + 0.0004 * rough(0.016, 1)
            GLASS -> 0.0
            WOOD -> 0.00012 * wave(u + 0.004 * noise(u, v, 0.064, 2), 0.004)
        }
    }

    companion object {
        /** Every wavelength above divides this evenly. */
        const val TILE = 0.128
    }
}

private fun shown(length: Double, pixel: Double) = if (pixel == 0.0) 1.0 else smooth(2 * pixel, 5 * pixel, length)

/** Goes gently from 0 at [from] to 1 at [to], which may be the smaller of the two. */
fun smooth(from: Double, to: Double, x: Double): Double {
    val t = ((x - from) / (to - from)).coerceIn(0.0, 1.0)
    return t * t * (3 - 2 * t)
}

/** Smooth bumps of about one [length] between -1 and 1, repeating every [Surface.TILE]. */
private fun noise(u: Double, v: Double, length: Double, seed: Int): Double {
    val cells = Math.round(Surface.TILE / length).toInt()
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

package app.sherdil.game.terrain

import kotlin.math.abs

internal data class GroundAnchor(val east: Double, val south: Double)

/** Pehli Raat, docs/v2/mission-01.md. The signal post is our elevation datum. */
internal object Chowki7 {
    val post = GroundAnchor(80.0, 110.0)
    val hut = GroundAnchor(post.east - 30.0, post.south)
    val tank = GroundAnchor(102.0, 108.0)
    val trench = GroundAnchor(80.0, 132.0)

    fun create() = HeightField(
        columns = 81, rows = 111, spacing = 2.0,
        footingAt = ::footing,
        heightAt = ::elevation,
    )

    // Taper a landform to zero with a horizontal tangent at both ends.
    private fun lobe(distance: Double, radius: Double): Double {
        val t = distance / radius
        val a = (1.0 - t * t).coerceAtLeast(0.0)
        return a * a * a
    }

    private fun elevation(east: Double, south: Double): Double {
        val x = east - post.east
        val z = south - post.south
        val west = lobe(x + 48.0, 55.0)
        val eastSpur = lobe(x - 42.0, 40.0)
        val ridgeline = -62.0 + 16.0 * west - 10.0 * eastSpur

        // Two shoulders flank a high saddle. Fall away again toward the far north edge.
        val ridge = (10.0 + 13.0 * west + 10.0 * eastSpur) * lobe(z - ridgeline, 48.0)
        val slope = -0.14 * z - 0.07 * z.coerceAtLeast(0.0) + 0.23 * (z + 65.0).coerceAtMost(0.0)
        val spur = 6.0 * lobe(x - 53.0 + 0.16 * z, 30.0) * lobe(z - 29.0, 85.0)
        val gully = -4.0 * lobe(x + 48.0 - 0.25 * z, 20.0) * lobe(z - 59.0, 72.0)
        val bank = 1.8 * lobe(x + 17.0, 20.0) * lobe(z + 10.0, 8.0)
        val hill = slope + ridge + spur + gully + bank

        // Keep foundations level and feather the cut back into the surrounding slope.
        fun pad(at: GroundAnchor, radius: Double, level: Double): Double? {
            val edge = maxOf(abs(east - at.east), abs(south - at.south)) - radius
            if (edge >= 8.0) return null
            if (edge <= 0.0) return level
            return hill + (level - hill) * lobe(edge, 8.0)
        }
        return pad(post, 6.0, 0.0) ?: pad(hut, 5.0, -0.4) ?: pad(tank, 4.0, 0.45) ?: hill
    }

    private fun footing(east: Double, south: Double) = when {
        south < 62.0 && abs(east - post.east) > 24.0 -> Footing.ROCK
        south < 72.0 -> Footing.PACKED_SNOW
        east in 40.0..112.0 && south in 100.0..138.0 -> Footing.SOIL
        else -> Footing.GRASS
    }
}

package app.sherdil.game.bake

import app.sherdil.game.terrain.HeightField
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** One fixed, double-sided batch. Left atlas half is grass, right is alpine flowers, V grows down. */
internal fun meadow(ground: HeightField): Geometry = Geometry(176).apply {
    for (group in 0 until 96) {
        // Vary the clump sizes independently of the fixed total geometry budget.
        val leftCount = 17 + (group * 11 % 15)
        patch(ground, group, -1, leftCount)
        patch(ground, group, 1, 48 - leftCount)
    }
}

private fun Geometry.patch(ground: HeightField, group: Int, side: Int, count: Int) {
    val random = Random(1601307L + group * 15731L + side * 739L)
    val station = when {
        group < 30 -> 41.0 + 16.0 * random.nextDouble()
        group < 76 -> 36.0 + 33.0 * random.nextDouble()
        group < 81 -> 17.0 + 16.0 * random.nextDouble()
        group < 93 -> 72.0 + 24.0 * random.nextDouble()
        else -> 101.0 + 19.0 * random.nextDouble()
    }
    val margin = when (group % 5) {
        0, 1 -> 1.52 + .84 * random.nextDouble()
        2, 3 -> 2.28 + 2.58 * random.nextDouble()
        else -> 4.84 + 6.25 * random.nextDouble()
    }
    val spread = .38 + .79 * random.nextDouble()
    val length = .70 + 1.25 * random.nextDouble()
    val phase = 2 * PI * random.nextDouble()
    val dry = random.nextDouble()
    val bloom = group % 7 == if (side < 0) 2 else 5
    val growth = .12 + .17 * random.nextDouble()
    for (i in 0 until count) {
        val flower = bloom && i < 4
        val angle = phase + 2.4 * i + .60 * random.nextDouble()
        val radial = sqrt(random.nextDouble()) * if (flower) .47 else 1.0
        val z = station + length * radial * sin(angle)
        val gap = margin + spread * radial * cos(angle)
        val moisture = (1.0 - .35 * radial) * (.54 + .46 * random.nextDouble())
        val height = if (flower) .24 + .16 * random.nextDouble() else .102 + growth * moisture
        val radius = height * (.76 + .22 * random.nextDouble())
        val bearing = phase + i * 1.91 + random.nextDouble()
        val dx = radius * cos(bearing)
        val dz = radius * sin(bearing)
        // The trail moves laterally by at most .877 m per metre south. Reflect
        // dense clumps back from its edge instead of trimming them in a straight row.
        val clear = 1.18 + abs(dx) + .88 * abs(dz)
        val x = if (group >= 93) {
            // Keep the last patches on the outer banks, clear of the yard and post.
            if (side < 0) 38.0 - gap else 114.0 + gap
        } else {
            trailCenter(z) + side * (clear + abs(gap - clear))
        }
        val left = requireNotNull(ground.floor(x - dx, z - dz))
        val right = requireNotNull(ground.floor(x + dx, z + dz))
        val normal = left.normal
        val sun = (-.88 * normal.east + .43 * normal.up - .20 * normal.south).coerceIn(0.0, 1.0)
        val light = (.78 + .36 * sun) * (.83 + .28 * random.nextDouble())
        val tips = if (flower) {
            tone(167.0 + 28.0 * dry, 103.0 + 16.0 * dry, 211.0 + 28.0 * dry, light)
        } else {
            tone(78.0 + 92.0 * dry, 126.0 + 49.0 * dry, 49.0 + 26.0 * dry, light)
        }
        val roots = tone(23.0 + 17.0 * dry, 39.0 + 10.0 * dry, 20.0, light)
        val u = if (flower) .5f else 0f
        val x0 = (x - dx).toFloat()
        val x1 = (x + dx).toFloat()
        val z0 = (z - dz).toFloat()
        val z1 = (z + dz).toFloat()
        val y0 = left.up - .012
        val y1 = right.up - .012
        val a = vertex(x0, (y0 + height).toFloat(), z0, tips, u, 0f)
        val b = vertex(x1, (y1 + height).toFloat(), z1, tips, u + .5f, 0f)
        val c = vertex(x0, y0.toFloat(), z0, roots, u, 1f)
        val d = vertex(x1, y1.toFloat(), z1, roots, u + .5f, 1f)
        face(a, c, b)
        face(b, c, d)
    }
}

private fun tone(red: Double, green: Double, blue: Double, light: Double): Int {
    fun channel(value: Double) = (value * light).toInt().coerceIn(0, 255)
    return (channel(red) shl 16) or (channel(green) shl 8) or channel(blue)
}

package app.sherdil.game.bake

import app.sherdil.rules.Shape
import app.sherdil.rules.World
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Shallow shale chips, baked together with no collision bodies or runtime updates. */
internal fun trailFragments(world: World): Geometry {
    val mesh = Geometry(216)
    val access = world.lamps + world.items.map { it.pos }
    fun clear(x: Double, z: Double, radius: Double): Boolean {
        // Allow for the bend across the footprint. Avoid spanning a change of gradient.
        if (abs(x - nightRoute(z)) < 1.31 + 1.3 * radius ||
            abs(z - 118.5) < radius || abs(z - 142.5) < radius) return false
        if (!clearOfStair(x - radius, z - radius, x + radius, z + radius) ||
            access.any { hypot(it.x - x, it.y - z) < .56 + radius }) return false
        return world.cover.none { piece ->
            when (val s = piece.shape) {
                is Shape.Circle -> hypot(x - s.x, z - s.y) <= s.r + radius
                is Shape.Box -> hypot(x - x.coerceIn(s.x, s.x + s.w), z - z.coerceIn(s.y, s.y + s.h)) <= radius
            }
        }
    }

    fun fan(east: Double, south: Double, drift: Double) {
        val rng = Random((east * 100).toLong() * 34123L + (south * 100).toLong())
        val strike = PI * rng.nextDouble()
        repeat(12) { i ->
            // A split slab at the head, progressively smaller debris in a widening tongue.
            val t = (i + rng.nextDouble()) / 12
            val x = east + drift * t + (.12 + .63 * t) * (rng.nextDouble() - .5)
            val z = south + t * 1.28 + .17 * (rng.nextDouble() - .5)
            val length = if (i == 0) .18 + .09 * rng.nextDouble()
                else .034 + (.113 - .084 * t) * rng.nextDouble()
            val width = length * (.39 + .48 * rng.nextDouble())
            val height = minOf(.106, length * (.34 + .19 * rng.nextDouble()))
            if (!clear(x, z, length)) return@repeat
            val angle = strike + (rng.nextDouble() - .5) * (1.2 + t * 2)
            val c = cos(angle)
            val s = sin(angle)
            val count = 4 + rng.nextInt(3)
            val tint = when (rng.nextInt(5)) {
                0 -> 0xA47750
                1 -> 0x645F5A
                2 -> 0xB7ADA0
                else -> 0x88888A
            }
            fun shade(f: Double): Int {
                fun channel(shift: Int) = (((tint shr shift) and 255) * f).toInt().coerceIn(0, 255)
                return (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
            }

            // A tilted fracture plane above a wider, deeply embedded rim.
            val base = mesh.size
            val phase = rng.nextDouble() * PI
            val scale = .56 + rng.nextDouble() * .26
            for (j in 0 until count) {
                val a = phase + (j + rng.nextDouble() * .29) * 2 * PI / count
                val u = length * cos(a)
                val v = width * sin(a)
                val dx = u * c - v * s
                val dz = u * s + v * c
                val light = (.92 - .32 * dx / length - .09 * dz / width) * (.88 + .18 * rng.nextDouble())
                val top = nightLevel(z + dz * scale) + height * (.73 + .25 * cos(a))
                mesh.vertex((x + dx).toFloat(), (nightLevel(z + dz) - .025 - height * .6).toFloat(),
                    (z + dz).toFloat(), shade(.38))
                mesh.vertex((x + dx * scale).toFloat(), top.toFloat(), (z + dz * scale).toFloat(), shade(light))
            }
            for (j in 0 until count) {
                val a = base + 2 * j
                val b = base + 2 * ((j + 1) % count)
                mesh.face(a, a + 1, b)
                mesh.face(b, a + 1, b + 1)
                if (j in 1 until count - 1) mesh.face(base + 1, b + 1, a + 1)
            }
        }
    }

    // Split slabs sit upslope of the sedge. The last trail breaks off the east rock.
    fan(89.25, 94.79, .58)
    fan(88.67, 100.11, .83)
    fan(102.36, 106.79, -.96)
    fan(72.42, 116.16, .58)
    fan(76.88, 116.18, -.28)
    fan(81.12, 116.13, .79)
    fan(91.48, 116.15, -.48)
    fan(80.71, 119.51, .7)
    fan(77.13, 120.17, -.23)
    fan(77.89, 122.27, -.31)
    fan(82.45, 125.18, .68)
    fan(78.28, 127.84, -.36)
    fan(82.39, 129.71, .33)
    fan(76.52, 130.59, -.15)
    fan(78.12, 132.43, .31)
    fan(78.85, 134.62, -.56)
    fan(82.16, 135.79, .38)
    fan(83.22, 139.58, .74)
    fan(79.14, 143.73, -.82)
    fan(83.81, 145.38, .36)
    fan(79.92, 149.44, -.41)
    return mesh
}

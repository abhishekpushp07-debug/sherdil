package app.sherdil.game.night

import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.CoverMaterial
import java.nio.ByteBuffer
import kotlin.math.sqrt

/** Metres, packed tint and UV. All endpoints enter the same depth test as the terrain and patrol. */
internal class ShotMesh {
    companion object {
        const val STRIDE = 20
        const val LIMIT = 64
        const val QUADS = LIMIT * 4
    }

    private lateinit var out: ByteBuffer
    private lateinit var lens: ChaseCamera
    private var rightX = 0.0
    private var rightZ = 0.0
    private var upX = 0.0
    private var upY = 0.0
    private var upZ = 0.0

    fun write(effects: List<NightBurst>, camera: ChaseCamera, buffer: ByteBuffer): Int {
        out = buffer
        out.clear()
        lens = camera
        val x = lens.forwardX
        val z = lens.forwardZ
        upY = sqrt(x * x + z * z).coerceAtLeast(.00001)
        rightX = -z / upY
        rightZ = x / upY
        upX = -rightZ * lens.forwardY
        upZ = rightX * lens.forwardY
        // Prefer the most recent events in a crowd. Retain their original order for blending.
        for (i in maxOf(0, effects.size - LIMIT) until effects.size) {
            val e = effects[i]
            val p = e.displayOrigin ?: continue
            if (e.age !in 0..5) continue
            // Stable for repeat draws, independent of the simulation RNG and frame rate.
            val seed = ((e.tick.toInt() * 137 + e.ordinal * 83) and 255) / 255.0
            when (e.kind) {
                BurstKind.FLASH -> if (e.age < 2) flash(e, p, seed)
                BurstKind.TRACER -> if (e.age < 3) tracer(e, p)
                BurstKind.HIT, BurstKind.MISS -> impact(e, p, seed)
            }
        }
        out.flip()
        return out.remaining() / (4 * STRIDE)
    }

    private fun flash(e: NightBurst, p: Vec3, seed: Double) {
        val fade = if (e.age == 0) 1.0 else .49
        val size = (.83 + .34 * seed) * fade
        disc(p.x, p.y, p.z, .235 * size, .19 * size, 0xff842e, (114 * fade).toInt())
        val dx = e.to.x - e.from.x
        val dy = e.to.y - e.from.y
        val dz = e.to.z - e.from.z
        val length = sqrt(dx * dx + dy * dy + dz * dz)
        if (length > .001) {
            val t = minOf(.20, .37 * size / length)
            val spread = (seed - .5) * .21 * size
            ribbon(p.x, p.y, p.z, p.x + dx * t, p.y + dy * t, p.z + dz * t,
                .089 * size, .018 * size, 0xffb23f, 248, 122)
            ribbon(p.x, p.y, p.z, p.x + dx * t * .55 - dz / length * spread,
                p.y + dy * t * .55 + .07 * size, p.z + dz * t * .55 + dx / length * spread,
                .046 * size, .009 * size, 0xffdc81, 225, 85)
        }
        disc(p.x, p.y, p.z, .089 * size, .074 * size, 0xfff6bc, 249)
    }

    private fun tracer(e: NightBurst, p: Vec3) {
        val dx = e.to.x - p.x
        val dy = e.to.y - p.y
        val dz = e.to.z - p.z
        val distance = sqrt(dx * dx + dy * dy + dz * dz)
        if (distance < .001) return
        val steps = when { distance < 21 -> 1; distance < 42 -> 2; else -> 3 }
        if (e.age >= steps) return
        // Advance along the actual ray before projection. Adjacent ticks overlap slightly.
        val tail = maxOf(0.0, e.age - .08) / steps
        val tip = (e.age + 1.0) / steps
        val x = p.x + dx * tail
        val y = p.y + dy * tail
        val z = p.z + dz * tail
        val a = p.x + dx * tip
        val b = p.y + dy * tip
        val c = p.z + dz * tip
        val near = radius(x, y, z)
        val far = radius(a, b, c)
        ribbon(x, y, z, a, b, c, near * 1.45, far * 2.0, 0xff9f33, 14, 110)
        ribbon(x, y, z, a, b, c, near * .6, far, 0xffe7a2, 48, 245)
    }

    // Keep a slender, legible core at distance without turning a near miss into a streak across the lens.
    private fun radius(x: Double, y: Double, z: Double): Double {
        val depth = (x - lens.eyeX) * lens.forwardX + (y - lens.eyeY) * lens.forwardY + (z - lens.eyeZ) * lens.forwardZ
        return (.004 + depth * .00114).coerceIn(.004, .065)
    }

    private fun impact(e: NightBurst, p: Vec3, seed: Double) {
        val body = e.kind == BurstKind.HIT
        val metal = e.material == CoverMaterial.STEEL || e.material == CoverMaterial.TIN
        val tint = when {
            body -> 0x332c29
            metal -> 0xa7a39b
            e.material == CoverMaterial.WOOD -> 0xc09368
            e.material == CoverMaterial.STONE -> 0xb5b1a9
            e.material == CoverMaterial.ICE || (e.material == null && p.z > 118.5) -> 0xe9f3ff
            else -> 0xc4ae89
        }
        val age = e.age
        val side = seed * 2 - 1
        val w = (.091 + .036 * age) * (.88 + .23 * seed)
        val alpha = (if (body) 188 else 212) * (6 - age) / 6
        // Move dust out from the facing surface, never toward the current camera.
        val source = e.incoming ?: p
        val dx = source.x - p.x
        val dz = source.z - p.z
        val lift = (.042 + .024 * seed) * age
        val recoil = (if (body) .207 else .025) + age * .024
        val t = minOf(1.0, recoil / sqrt(dx * dx + dz * dz).coerceAtLeast(.001))
        val x = p.x + dx * t
        val z = p.z + dz * t
        disc(x + lift * side * .6, p.y + lift, z + lift * .16, w, w * .87, tint, alpha)
        disc(x - lift * .42, p.y + lift * .43, z - lift * side, w * .78, w * .55, tint, alpha * 3 / 4)
        if (metal && age < 3) {
            val d = (age + 1) * .074
            val high = p.y + d * (1.0 + seed) - .013 * age * age
            ribbon(x, p.y, z, x + d * side, high, z + d * .55, .014, .006, 0xffd285, 101, 238)
            ribbon(x, p.y, z, x - d, high - d * .72, z - d * side, .012, .005, 0xffaa54, 86, 209)
        }
    }

    private fun disc(x: Double, y: Double, z: Double, w: Double, h: Double, tint: Int, alpha: Int) {
        edge(x - h * upX, y - h * upY, z - h * upZ, w * rightX, .0, w * rightZ, tint, alpha, 0)
        edge(x + h * upX, y + h * upY, z + h * upZ, w * rightX, .0, w * rightZ, tint, alpha, -1)
    }

    /** A strip held perpendicular to both the line of flight and the eye ray. */
    private fun ribbon(x: Double, y: Double, z: Double, a: Double, b: Double, c: Double,
                       w0: Double, w1: Double, tint: Int, alpha0: Int, alpha1: Int) {
        val ex = lens.eyeX - x
        val ey = lens.eyeY - y
        val ez = lens.eyeZ - z
        val nx = (b - y) * ez - (c - z) * ey
        val ny = (c - z) * ex - (a - x) * ez
        val nz = (a - x) * ey - (b - y) * ex
        val length = sqrt(nx * nx + ny * ny + nz * nz)
        if (length < .00001) {
            disc(a, b, c, w1, w1, tint, alpha1)
            return
        }
        val u = w0 / length
        val v = w1 / length
        edge(x, y, z, nx * u, ny * u, nz * u, tint, alpha0, 0)
        edge(a, b, c, nx * v, ny * v, nz * v, tint, alpha1, -1)
    }

    private fun edge(x: Double, y: Double, z: Double, dx: Double, dy: Double, dz: Double,
                     tint: Int, alpha: Int, v: Short) {
        vertex(x - dx, y - dy, z - dz, tint, alpha, 0, v)
        vertex(x + dx, y + dy, z + dz, tint, alpha, -1, v)
    }

    private fun vertex(x: Double, y: Double, z: Double, tint: Int, alpha: Int, u: Short, v: Short) {
        out.putFloat(x.toFloat()).putFloat(y.toFloat()).putFloat(z.toFloat())
        out.put((tint shr 16).toByte()).put((tint shr 8).toByte()).put(tint.toByte()).put(alpha.toByte())
        out.putShort(u).putShort(v)
    }
}

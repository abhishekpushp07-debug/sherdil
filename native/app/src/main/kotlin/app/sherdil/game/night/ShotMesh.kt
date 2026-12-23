package app.sherdil.game.night

import app.sherdil.actors.rig.Vec3
import app.sherdil.firstnight.NightView
import app.sherdil.firstnight.Step
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Surface
import java.nio.ByteBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** The same eye and forward vector used to render the terrain behind each flash. */
internal interface ShotLens {
    val eyeX: Double
    val eyeY: Double
    val eyeZ: Double
    val forwardX: Double
    val forwardY: Double
    val forwardZ: Double
}

/** Metres, packed tint and UV. All endpoints enter the same depth test as the terrain and patrol. */
internal class ShotMesh {
    companion object {
        const val STRIDE = 20
        const val LIMIT = 64
        const val QUADS = LIMIT * 4
    }

    private lateinit var out: ByteBuffer
    private lateinit var lens: ShotLens
    private var rightX = 0.0
    private var rightZ = 0.0
    private var upX = 0.0
    private var upY = 0.0
    private var upZ = 0.0

    fun write(effects: List<NightBurst>, camera: ShotLens, buffer: ByteBuffer, view: NightView? = null,
              cases: SpentCases? = null): Int {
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
        if (view != null && view.flareTicks > 0) {
            val pool = (view.step as? Step.Defend)?.flare
            if (pool != null) flare(pool.x, pool.y, view.flareTicks)
        }
        val limit = (QUADS - out.position() / (4 * STRIDE)) / 4
        // Prefer the most recent events in a crowd. Retain their original order for blending.
        for (i in maxOf(0, effects.size - limit) until effects.size) {
            val e = effects[i]
            val p = e.displayOrigin ?: continue
            if (e.age !in 0..5) continue
            // Stable for repeat draws, independent of the simulation RNG and frame rate.
            val seed = ((e.tick.toInt() * 137 + e.ordinal * 83) and 255) / 255.0
            when (e.kind) {
                BurstKind.FLASH -> if (e.age < 2) flash(e, p, seed)
                BurstKind.TRACER -> if (e.age < 3) tracer(e, p)
                BurstKind.HIT, BurstKind.MISS -> impact(e, p, seed)
                BurstKind.STEP -> step(e, p, seed)
                BurstKind.BLAST -> blast(e.age, p)
                BurstKind.DUST -> dust(e.ordinal / 2 + e.age, e.ordinal and 1, p)
            }
        }
        // Brass spends only spare room after the signal and combat effects.
        if (cases != null) for (i in cases.size - 1 downTo 0) {
            if (out.position() + 8 * STRIDE > QUADS * 4 * STRIDE) break
            brass(cases[i])
        }
        out.flip()
        return out.remaining() / (4 * STRIDE)
    }

    // The flight is clocked by the mission. A checkpoint, paused redraw or skipped
    // frame needs no particle history and never advances the gameplay random stream.
    private fun flare(east: Double, south: Double, ticks: Int) {
        val time = 20.0 - ticks.toDouble() / TICKS_PER_SECOND
        val life = minOf(1.0, 2.0 * ticks / TICKS_PER_SECOND)
        val climb = (1.0 - time / 1.2).coerceIn(.0, 1.0)
        val fall = maxOf(.0, time - 1.2)
        val sway = .19 * sin(2.2 * fall)
        val x = east + .23 * sin(fall * .82)
        val y = 15.4 - 10.05 * climb * climb - .24 * fall
        val z = south + .077 * fall + sway
        val open = ((time - 1.03) * 3.6).coerceIn(.0, 1.0)
        val pulse = 1.0 + .057 * sin(26.0 * time) + .025 * sin(44.0 * time)
        if (open > .0) canopy(x, y, z, open, sway, life)

        // Rising exhaust becomes a windblown plume when the silk carries the load.
        for (i in 0 until 8) {
            val age = (time * .77 + i * .125) % 1.0
            if (time < age * 1.3) continue
            val reach = age * (2.7 - 8.6 * climb - 3.6 * (1.0 - open))
            val width = .29 + .68 * age
            val drift = age * (1.2 + .19 * sin(6.0 * (time - age * 1.3)))
            disc(x - .21 * age, y + reach, z + drift, width, width * .87,
                if (age < .35) 0xffca90 else 0xb8ac9a, (52 * (1.0 - age) * life).toInt())
        }
        for (i in 0 until 5) {
            val t = (time * 1.72 + i * .20) % 1.0
            val side = .47 * sin(i * 8.71 + time * .45)
            val drop = .14 + t * (.48 + 1.12 * t + climb * 2.6)
            ribbon(x, y - drop, z + side * t, x, y - drop * .68, z + side * t * .68,
                .016, .042, 0xffba56, 0, (230 * (1.0 - t) * life).toInt())
        }
        val heat = (.73 + .27 * open) * pulse
        disc(x, y, z, 2.68 * heat, 2.68 * heat, 0xff9037, (53 * life).toInt())
        disc(x, y, z, 1.24 * heat, 1.24 * heat, 0xffad48, (139 * life).toInt())
        disc(x, y, z, .54 * heat, .62 * heat, 0xffdf83, (228 * life).toInt())
        disc(x, y, z, .29 * heat, .33 * heat, 0xffffec, (255 * life).toInt())
    }

    // Two rings of ten curved silk panels. The centre UV keeps the cloth solid
    // while the suspension lines use the same soft edges as the sparks.
    private fun canopy(x: Double, y: Double, z: Double, open: Double, sway: Double, life: Double) {
        val rim = y + 2.10 * open
        val width = .83 * open
        val hub = z - sway * open
        val alpha = (243 * open * life).toInt()
        var a = width
        var b = .0
        for (i in 1..10) {
            val angle = i * (Math.PI / 5)
            val c = width * cos(angle)
            val d = width * sin(angle)
            val tint = if (i % 2 == 0) 0xd79761 else 0xb4774b
            val from = rim + b * sway
            val to = rim + d * sway
            vertex(x + a, from, hub + b, tint, alpha, 32767, 32767)
            vertex(x + c, to, hub + d, tint, alpha, 32767, 32767)
            repeat(2) {
                vertex(x + a * .64, from + .55 * width, hub + b * .64, 0xffcf85, alpha, 32767, 32767)
                vertex(x + c * .64, to + .55 * width, hub + d * .64, 0xffcf85, alpha, 32767, 32767)
            }
            vertex(x + a * .09, rim + .72 * width, hub + b * .09, tint, alpha, 32767, 32767)
            vertex(x + c * .09, rim + .72 * width, hub + d * .09, tint, alpha, 32767, 32767)
            if (i % 2 == 0) ribbon(x, y, z, x + c, to, hub + d, .032, .026, 0xf4c487, alpha, alpha)
            a = c
            b = d
        }
    }

    private fun blast(age: Int, p: Vec3) {
        val heat = (1 - age / 5.0).coerceAtLeast(.0)
        val width = .84 + .22 * age
        val height = p.y + .25 + .115 * age
        disc(p.x, height, p.z, 1.8 * width, 1.24 * width, 0xf87529, (161 * heat).toInt())
        disc(p.x, height, p.z, 1.06 * width, .83 * width, 0xffa144, (242 * heat).toInt())
        if (age <= 2) {
            disc(p.x, height, p.z, .55 * width, .64 * width, 0xffefb2, (255 * heat).toInt())
            disc(p.x - .18, height + .09, p.z, .31 * heat, .32 * heat, 0xffffec, 245)
        }
    }

    /** Eight independently moving lobes, each anchored to the world-space
     * detonation. Four quads per pool slot, even at peak density. */
    private fun dust(age: Int, layer: Int, p: Vec3) {
        val t = age / TICKS_PER_SECOND.toDouble()
        val spread = 1.0 - 1.0 / (1.0 + 6.0 * t)
        val fade = (1.0 - age / 24.0)
        for (i in 0..3) {
            val angle = i * 1.571 + layer * .77
            val outer = layer == 0
            val travel = spread * (if (outer) 1.85 else .82) * (1.0 + .16 * sin(i * 4.8))
            val rise = if (outer) .34 + .47 * spread else .21 + (3.1 + .51 * cos(i * 2.0)) * t - 1.23 * t * t
            val r = .30 + (if (outer) .89 else 1.08) * spread
            val shade = if (outer) 0xc59766 else if (i % 2 == 0) 0x4e4339 else 0x766451
            disc(p.x + cos(angle) * travel - t * .52, p.y + rise, p.z + sin(angle) * travel,
                r, r * (if (outer) .63 else 1.12), shade, ((if (outer) 163 else 219) * fade).toInt())
        }
    }

    private fun flash(e: NightBurst, p: Vec3, seed: Double) {
        val fade = if (e.age == 0) 1.0 else .49
        val profile = GunLight.of(e.source?.weapon)
        val muzzle = if (e.source?.flash == false) .2 else 1.0
        val size = (.83 + .34 * seed) * fade * (profile?.scale ?: 1.0) * muzzle
        disc(p.x, p.y, p.z, .184 * size, .156 * size, 0xff842e, (81 * fade).toInt())
        val dx = e.to.x - e.from.x
        val dy = e.to.y - e.from.y
        val dz = e.to.z - e.from.z
        val length = sqrt(dx * dx + dy * dy + dz * dz)
        if (length > .001) {
            val t = minOf(.45, .255 * size / length)
            val spread = (seed - .5) * .15 * size
            ribbon(p.x, p.y, p.z, p.x + dx * t, p.y + dy * t, p.z + dz * t,
                .054 * size, .013 * size, 0xffb23f, 248, 122)
            ribbon(p.x, p.y, p.z, p.x + dx * t * .55 - dz / length * spread,
                p.y + dy * t * .55 + .052 * size, p.z + dz * t * .55 + dx / length * spread,
                .032 * size, .006 * size, 0xffdc81, 225, 85)
        }
        // Keep the hot part just outside the steel. The softer halo stays
        // centred at the socket and follows the gun through the next tick.
        val front = if (length > .001) minOf(.30, .049 * size / length) else .0
        disc(p.x + dx * front, p.y + dy * front, p.z + dz * front,
            .052 * size, .043 * size, 0xfff6bc, 249)
    }

    private fun tracer(e: NightBurst, p: Vec3) {
        val dx = e.to.x - p.x
        val dy = e.to.y - p.y
        val dz = e.to.z - p.z
        val distance = sqrt(dx * dx + dy * dy + dz * dz)
        if (distance < .001) return
        val steps = when { distance < 21 -> 1; distance < 42 -> 2; else -> 3 }
        if (e.age >= steps) return
        // A short luminous segment follows the moving tip. Do not draw a
        // continuous beam from barrel to target or extend past an intercept.
        val tip = (e.age + 1.0) / steps
        val trail = GunLight.of(e.source?.weapon)?.trail ?: distance
        val tail = maxOf(.0, (e.age - .08) / steps, tip - trail / distance)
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

    // A small heel puff, one low fleck on grass and dirt, two on soft
    // snow. The origin already includes the authored roof or stair rise.
    private fun step(e: NightBurst, p: Vec3, seed: Double) {
        val surface = e.surface ?: return
        val debris = ImpactDebris.floor(surface)
        val age = e.age
        val time = (age + .6) / TICKS_PER_SECOND
        val snow = surface == Surface.SNOW
        val scale = when (surface) {
            Surface.SNOW -> 1.0
            Surface.GROUND -> .76
            Surface.GRASS -> .52
            Surface.WOOD -> .31
        }
        val dx = (e.incoming?.x ?: p.x) - p.x
        val dz = (e.incoming?.z ?: p.z) - p.z
        val length = sqrt(dx * dx + dz * dz)
        val x = if (length < .001) cos(6.28 * seed) else dx / length
        val z = if (length < .001) sin(6.28 * seed) else dz / length
        val drift = (.024 + time * (.65 + seed * .36)) * scale
        val rise = .012 + time * (.43 + seed * .18) * scale
        val width = (.047 + .022 * age) * (.55 + .45 * scale)
        val alpha = (122 * scale * (6 - age) / 6).toInt()
        disc(p.x + x * drift, p.y + rise, p.z + z * drift, width, width * .60, debris.dust, alpha)
        if (surface == Surface.WOOD) return

        val spread = (.37 + seed * .56) * scale
        val up = if (snow) 1.33 + .28 * seed else 1.06
        chip(p, x * .65 - z * spread, z * .65 + x * spread, up, age, .013, debris.tint)
        if (snow) chip(p, x * .87 + z * spread, z * .87 - x * spread, 1.11, age, .011, debris.shade)
    }

    private fun impact(e: NightBurst, p: Vec3, seed: Double) {
        val body = e.kind == BurstKind.HIT
        if (body && e.blood) {
            val dx = (e.incoming?.x ?: p.x) - p.x
            val dz = (e.incoming?.z ?: p.z) - p.z
            val length = sqrt(dx*dx + dz*dz)
            val x = if (length < .001) cos(6.28*seed) else dx / length
            val z = if (length < .001) sin(6.28*seed) else dz / length
            val age = e.age
            val drift = .071 + .023 * age
            val r = .098 + .019 * age
            val h = .025 * age - .00545 * age * age
            val alpha = 232 * (6 - age) / 6
            disc(p.x + drift*x, p.y + h, p.z + drift*z, r, .74*r, 0x85221f, alpha)
            disc(p.x + drift*x - .05*z, p.y + h*.52, p.z + drift*z + .05*x,
                .67*r, .57*r, 0x5e100f, alpha)
            chip(p, x*.83 + z*1.52, z*.83 - x*1.52, 1.32 + seed, age, .018, 0x8c231b)
            chip(p, x*1.10 - z*1.82, z*1.10 + x*1.82, .83 - seed, age, .014, 0x631310)
            return
        }
        if (!body) e.surface?.let { return groundImpact(e, p, it, seed) }
        val debris = if (body) null else e.material?.let { ImpactDebris.wall(it) }
        val tint = if (body) 0x332c29 else debris?.dust ?: 0xc4ae89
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
        val length = sqrt(dx * dx + dz * dz)
        val t = minOf(1.0, recoil / length.coerceAtLeast(.001))
        val x = p.x + dx * t
        val z = p.z + dz * t
        disc(x + lift * side * .6, p.y + lift, z + lift * .16, w, w * .87, tint, alpha)
        if (debris == null || debris.sparks)
            disc(x - lift * .42, p.y + lift * .43, z - lift * side, w * .78, w * .55, tint, alpha * 3 / 4)
        if (debris == null || (debris.sparks && age >= 3)) return

        // Rebound from the near face. For blind fire the fallback azimuth uses
        // only public event data, never a hidden shooter's position.
        val backX = if (length < .001) cos(6.28 * seed) else dx / length
        val backZ = if (length < .001) sin(6.28 * seed) else dz / length
        fragments(p, backX, backZ, debris, age, seed, false)
    }

    private fun groundImpact(e: NightBurst, p: Vec3, surface: Surface, seed: Double) {
        val age = e.age
        val snow = surface == Surface.SNOW
        val debris = ImpactDebris.floor(surface)
        val fade = 6 - age
        // A low patch follows the rendered shelf, even on a slope. Its centre
        // remains the exact miss while the powder and fragments drift away.
        val size = (.115 + .022 * age) * (.88 + .24 * seed)
        val shade = if (snow) 0x506985 else 0x2c211b
        for (row in 0..1) {
            val z = p.z + if (row == 0) -size else size
            val base = snowHeight(z) + .009
            edge(p.x, base, z, size * .85, .0, .0, shade, 182 * fade / 6, if (row == 0) 0 else -1)
        }
        // A blind local miss must not expose its owner's bearing.
        val dx = p.x - (e.incoming?.x ?: p.x)
        val dz = p.z - (e.incoming?.z ?: p.z)
        val length = sqrt(dx * dx + dz * dz)
        val x = if (length < .001) cos(6.28 * seed) else dx / length
        val z = if (length < .001) sin(6.28 * seed) else dz / length
        val spread = (.105 + .043 * age) * (.90 + .21 * seed)
        val rise = (.092 + .069 * age - .0038 * age * age) * (if (snow) 1.56 else 1.0)
        val drift = .064 + (.053 + .037 * seed) * age
        // Narrow at the hole, diffuse at the crest. Keep the spray on the
        // incoming line whichever way the player turns during the burst.
        ribbon(p.x, p.y, p.z, p.x + x * drift, p.y + 2.35 * rise, p.z + z * drift,
            spread * .38, spread * 1.72, debris.dust, 236 * fade / 6, 125 * fade / 6)
        fragments(p, x, z, debris, age, seed, true)
    }

    private fun fragments(p: Vec3, x: Double, z: Double, debris: ImpactDebris, age: Int, seed: Double, floor: Boolean) {
        val across = debris.spread * (if (seed < .5) -1.0 else 1.0)
        val along = debris.travel * (.93 + .14 * seed)
        val up = debris.lift * (.98 + .25 * seed)
        // A board or rock face sheds one splinter. Soft ground, broken ice
        // and sheet metal fan out. The lower grain of sand spills down the bag.
        if (floor || (debris != ImpactDebris.WOOD && debris != ImpactDebris.STONE)) {
            chip(p, x * along * .56 + z * across, z * along * .56 - x * across,
                if (debris == ImpactDebris.SAND) -.46 else up * .69,
                age, debris.width * .88, debris.shade)
        }
        chip(p, x * along - z * across * .78, z * along + x * across * .78,
            up, age, debris.width, debris.tint)
    }

    // Draw only the distance travelled during this frame. Recover both ends
    // from the same launch velocity, so dropped frames don't stretch the chip.
    private fun chip(p: Vec3, vx: Double, vz: Double, vy: Double, age: Int, width: Double, tint: Int) {
        val a = (age + .18) / TICKS_PER_SECOND
        val b = (age + 1.14) / TICKS_PER_SECOND
        val alpha = 242 * (6 - age) / 6
        ribbon(p.x + vx * a, p.y + vy * a - 4.905 * a * a, p.z + vz * a,
            p.x + vx * b, p.y + vy * b - 4.905 * b * b, p.z + vz * b,
            width, width * .52, tint, alpha * 2 / 3, alpha)
    }

    // A case uses two opaque-centred strips: tapered body and a brighter rim.
    // Both share the same depth test as the patrol, so cover hides the metal.
    private fun brass(p: Brass) {
        val ex = lens.eyeX - p.x
        val ey = lens.eyeY - p.y
        val ez = lens.eyeZ - p.z
        if (ex*ex + ey*ey + ez*ez > 24.0 * 24.0) return
        val nx = p.dy * ez - p.dz * ey
        val ny = p.dz * ex - p.dx * ez
        val nz = p.dx * ey - p.dy * ex
        val span = sqrt(nx*nx + ny*ny + nz*nz)
        val w = if (span > .00001) .0053 / span else .0
        val sx = if (w == .0) rightX * .0053 else nx * w
        val sy = ny * w
        val sz = if (w == .0) rightZ * .0053 else nz * w
        fun ring(t: Double, radius: Double, color: Int) {
            val x = p.x + t * p.dx
            val y = p.y + t * p.dy
            val z = p.z + t * p.dz
            vertex(x - radius*sx, y - radius*sy, z - radius*sz, color, 245, 32767, 32767)
            vertex(x + radius*sx, y + radius*sy, z + radius*sz, color, 245, 32767, 32767)
        }
        ring(-1.0, .78, 0x8d501c)
        ring(1.0, 1.0, p.shine)
        ring(.73, 1.13, 0xa25d1e)
        ring(1.0, 1.13, 0xffedac)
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

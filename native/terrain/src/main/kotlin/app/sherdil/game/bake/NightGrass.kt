package app.sherdil.game.bake

import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.Shape
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/** Winter sedge in the lee of the rocks. One static, double-sided batch using the existing atlas. */
internal fun nightGrass(): List<Geometry> {
    val cover = WinterBank()
    // Wind-scoured approach. Leave the snow between the little islands visible.
    cover.patch(76.82, 131.24, .48, 20)
    cover.patch(77.48, 132.21, .51, 18)
    cover.patch(78.23, 129.70, .58, 18)
    cover.patch(78.81, 130.20, .43, 15)
    cover.patch(74.52, 128.23, 1.05, 23)
    cover.patch(71.28, 132.94, 1.30, 27)
    cover.patch(75.82, 134.70, .78, 17)
    cover.patch(77.95, 136.45, .54, 16)
    cover.patch(78.29, 139.15, .68, 17)
    cover.patch(82.76, 138.70, .59, 16)
    cover.patch(83.94, 137.89, .98, 22)
    cover.patch(82.13, 135.22, .49, 13)
    cover.patch(82.65, 130.78, .81, 20)
    cover.patch(84.88, 126.75, 1.55, 23)
    // Other boulders and fallen timber on the three approaches.
    cover.patch(120.72, 132.19, .92, 22)
    cover.patch(118.62, 131.01, .78, 18)
    cover.patch(141.10, 157.79, .68, 18)
    cover.patch(76.74, 153.69, .66, 15)
    cover.patch(79.12, 175.03, .85, 21)
    cover.patch(74.70, 196.57, .95, 17)
    cover.patch(18.34, 111.28, .80, 18)
    cover.patch(34.20, 103.64, .94, 20)
    cover.drift(44, 118.0, 151.0, 6.6)
    // Keep the far patch locations and thin each one to pay for detail in the yard.
    cover.drift(26, 151.0, 211.0, 9.3, limit = 5)
    cover.drift(18, 92.0, 114.0, 4.2)
    cover.drift(32, 117.0, 163.0, 35.0, limit = 8)
    // Broken pockets of wind-bent straw catch against the south face of each trench.
    // The two approaches and the lip of the shelf remain visible through the gaps.
    cover.patch(70.53, 116.06, .34, 15, bent = true)
    cover.patch(74.32, 116.23, .63, 23, bent = true)
    cover.patch(76.28, 116.13, .32, 12, bent = true)
    cover.patch(80.96, 116.12, .38, 18, bent = true)
    cover.patch(83.91, 116.42, .96, 23, bent = true)
    cover.patch(84.57, 116.11, .27, 11, bent = true)
    cover.patch(92.27, 116.32, .51, 20, bent = true)
    cover.patch(97.59, 116.16, .36, 17, bent = true)
    cover.patch(76.10, 119.23, .65, 23, bent = true)
    cover.patch(76.85, 119.60, .21, 12, bent = true)
    cover.patch(75.37, 122.50, .82, 13, bent = true)
    cover.patch(82.48, 118.98, .48, 17, bent = true)
    cover.patch(81.86, 120.08, .43, 17, bent = true)
    cover.patch(82.21, 120.59, .23, 12, bent = true)
    // Thin islands at the damp feet of the masonry. The wind strips the stretches
    // between them bare, especially beside the lamps and the approach to each door.
    cover.tuft(49.69, 91.68, .53, 13)
    cover.tuft(50.39, 91.79, .23, 7)
    cover.tuft(52.13, 91.71, .38, 9)
    cover.tuft(49.18, 93.05, .66, 12, alongZ = true)
    cover.tuft(49.23, 97.71, .84, 11, alongZ = true)
    cover.tuft(49.38, 100.37, .58, 13)
    cover.tuft(51.14, 100.23, .35, 9)
    cover.tuft(55.89, 100.35, .69, 13)
    cover.tuft(58.14, 100.28, .47, 12)
    // Where the worn track touches the east corner, growth resumes on the opposite bank.
    cover.tuft(56.87, 88.54, .54, 11)
    cover.tuft(57.46, 88.90, .22, 6)
    cover.tuft(84.77, 92.69, .45, 11)
    cover.tuft(86.74, 92.62, .57, 14)
    cover.tuft(87.29, 93.45, .62, 11, alongZ = true)
    cover.tuft(87.37, 95.51, .54, 9, alongZ = true)
    cover.tuft(86.00, 99.31, .28, 10)
    cover.tuft(83.63, 99.39, .66, 12)
    cover.tuft(81.24, 99.35, .48, 13)
    cover.tuft(80.65, 98.84, .52, 9, alongZ = true)
    cover.tuft(80.73, 96.42, .36, 9, alongZ = true)
    cover.tuft(80.62, 94.14, .53, 11, alongZ = true)
    cover.tuft(86.02, 90.02, .57, 13)
    // Dry hollows in the shale on either side of the well-trodden stair approach.
    cover.tuft(92.11, 90.61, .69, 9)
    cover.tuft(88.84, 95.03, .28, 6)
    cover.tuft(89.46, 95.42, .54, 12, alongZ = true)
    cover.tuft(89.12, 100.68, .71, 15)
    cover.tuft(90.54, 101.84, .38, 8)
    cover.tuft(101.81, 106.91, .75, 12)
    // Wind-scoured gaps cross the open yard behind the buildings.
    cover.tuft(38.76, 81.32, 1.82, 14)
    cover.tuft(40.21, 82.01, .73, 9)
    cover.tuft(62.57, 84.51, 1.28, 15)
    cover.tuft(71.39, 70.27, 1.96, 13)
    cover.tuft(89.15, 85.27, 1.32, 14)
    cover.tuft(91.03, 85.79, .77, 10)
    cover.tuft(97.66, 72.55, 1.87, 15)
    cover.tuft(104.24, 81.80, 1.03, 12)
    return listOf(cover.mesh)
}

/** Matches the snowy footpath in valley.mat before its fork. */
internal fun nightRoute(z: Double): Double {
    fun blend(a: Double, b: Double): Double {
        val t = ((z - a) / (b - a)).coerceIn(0.0, 1.0)
        return t * t * (3.0 - 2.0 * t)
    }
    return 78.65 + 1.86 * blend(116.0, 130.0) +
        1.43 * sin((z - 136.0) * .132) * blend(136.0, 146.0) - .95 * (1.0 - blend(102.0, 115.0))
}

internal fun clearOfStair(west: Double, north: Double, east: Double, south: Double) =
    east < 86.5 || west > 89.2 || south < 96.6 || north > 99.6

private class WinterBank {
    val mesh = Geometry(176)
    private val scene = chowki7().withArmouryDoor().scenario
    private val obstacles = scene.cover.map { it.shape }
    private val access = scene.lamps + scene.items.map { it.pos }

    fun drift(count: Int, low: Double, high: Double, width: Double, limit: Int = 19) {
        val random = Random(41617L * low.toLong() + count)
        repeat(count) { i ->
            val z = low + (high - low) * random.nextDouble()
            val side = if (i % 2 == 0) -1.0 else 1.0
            val offset = 1.73 + width * random.nextDouble() * random.nextDouble()
            patch(nightRoute(z) + side * offset, z, .47 + random.nextDouble() * .87, minOf(limit, 7 + random.nextInt(13)))
        }
    }

    private fun open(x: Double, z: Double, yard: Boolean = false): Boolean {
        if (abs(x - nightRoute(z)) < 1.31 || hypot(x - x.coerceIn(54.0, 84.0), z - 90.55) < 1.34) return false
        if (hypot(x - x.coerceIn(59.9, 77.7), z - 101.45) < 1.34 ||
            hypot(x - 59.9, z - z.coerceIn(90.55, 101.45)) < 1.34) return false
        if (hypot(x - 80, z - 138) < 1.28 || hypot(x - 83.35, z - 143.4) < 1.16) return false
        if (z in 123.4..125.6 && abs(x - nightRoute(z)) < 3.6) return false
        if (!yard && (x in 48.5..59.5 && z in 91.0..101.0 || x in 80.0..88.5 && z in 92.0..100.0)) return false
        return true
    }

    // Check the swept rectangle from roots to tips. A diagonal card can cross a corner
    // even when all four of its vertices are clear of the wall.
    private fun clear(west: Double, north: Double, east: Double, south: Double) = obstacles.none {
        when (it) {
            is Shape.Box -> east >= it.x && west <= it.x + it.w && south >= it.y && north <= it.y + it.h
            is Shape.Circle -> hypot(it.x - it.x.coerceIn(west, east), it.y - it.y.coerceIn(north, south)) <= it.r
        }
    }

    // Only the short planted tufts enter the old one-metre setback. Keep the full
    // swept rectangle off the projecting plinth, entries, stairs, pickups and lamps.
    private fun yardClear(west: Double, north: Double, east: Double, south: Double): Boolean {
        fun intersects(x0: Double, z0: Double, x1: Double, z1: Double) =
            east >= x0 && west <= x1 && south >= z0 && north <= z1
        if (intersects(49.41, 91.91, 58.59, 100.09) || intersects(80.91, 92.91, 87.09, 99.09) ||
            intersects(52.7, 90.0, 55.9, 92.0) || intersects(80.6, 91.0, 83.3, 93.0) ||
            !clearOfStair(west, north, east, south)) return false
        if (access.any { hypot(it.x - it.x.coerceIn(west, east), it.y - it.y.coerceIn(north, south)) < .56 })
            return false
        return clear(west, north, east, south) &&
            open(west, north, true) && open(east, north, true) && open(west, south, true) && open(east, south, true)
    }

    fun tuft(east: Double, south: Double, spread: Double, count: Int, alongZ: Boolean = false) {
        val random = Random((east * 100).toLong() * 73217L + (south * 100).toLong())
        val heading = (if (alongZ) PI / 2 else 0.0) + .35 * (random.nextDouble() - .5)
        val dry = random.nextDouble()
        repeat(count) { i ->
            val angle = i * 2.4 + random.nextDouble()
            val radius = sqrt(random.nextDouble())
            val along = spread * radius * cos(angle)
            val across = spread * radius * sin(angle) * .32
            val x = east + cos(heading) * along - sin(heading) * across
            val z = south + sin(heading) * along + cos(heading) * across
            val stalk = i % 7 == 1 || i % 7 == 2
            val height = if (stalk) .216 + .078 * random.nextDouble()
                else .124 + .113 * (1 - .76 * radius) * random.nextDouble()
            val width = height * (if (stalk) .29 else .48 + .20 * random.nextDouble())
            val turn = heading + i * 1.91 + random.nextDouble()
            val dx = width * cos(turn)
            val dz = width * sin(turn)
            val sway = height * (.18 + .24 * dry)
            if (!yardClear(x - abs(dx), z - abs(dz), x + abs(dx) + sway, z + abs(dz) + .27 * sway))
                return@repeat
            val light = .82 + .24 * random.nextDouble()
            val tip = if (stalk) straw(158.0 + 20 * dry, 107.0, 57.0 + 13 * dry, light)
                else straw(152.0 + 34 * dry, 150.0 + 20 * dry, 132.0 + 9 * dry, light)
            val root = straw(49.0, 46.0, 36.0, light)
            blade(x - dx, z - dz, x + dx, z + dz, height, .017 + .018 * random.nextDouble(),
                sway, tip, root, if (stalk) .5f else 0f)
        }
    }

    fun patch(east: Double, south: Double, spread: Double, count: Int, bent: Boolean = false) {
        // A site seeds only its own growth, so moving a clump leaves the others unchanged.
        val random = Random((east * 100).toLong() * 73217L + (south * 100).toLong())
        val heading = PI * random.nextDouble()
        val ux = cos(heading)
        val uz = sin(heading)
        val dry = random.nextDouble()
        val growth = .13 + .19 * random.nextDouble()
        for (i in 0 until count) {
            val angle = i * 2.4 + random.nextDouble()
            val radius = sqrt(random.nextDouble())
            val along = spread * radius * cos(angle)
            val across = spread * radius * sin(angle) * .48
            val x = east + ux * along - uz * across
            val z = south + uz * along + ux * across
            val reeds = !bent && random.nextDouble() < .087
            val high = if (bent) .13 + .15 * (1 - .55 * radius) * random.nextDouble()
                else if (reeds) .32 + .22 * random.nextDouble()
                else .072 + growth * (1.0 - .67 * radius) * (.54 + .46 * random.nextDouble())
            val buried = .023 + .057 * random.nextDouble()
            val half = (high + buried) * (if (reeds) .35 else .73 + .29 * random.nextDouble())
            val turn = heading + i * 1.90 + random.nextDouble()
            val x0 = x - cos(turn) * half
            val x1 = x + cos(turn) * half
            val z0 = z - sin(turn) * half
            val z1 = z + sin(turn) * half
            val dx = if (bent) high * (.25 + dry * .25) else 0.0
            val dz = .27 * dx
            if (!open(x0, z0) || !open(x1, z1) ||
                bent && (!open(x0 + dx, z0 + dz) || !open(x1 + dx, z1 + dz))) continue
            if (!clear(minOf(x0, x1), minOf(z0, z1), maxOf(x0, x1) + dx, maxOf(z0, z1) + dz)) continue
            val light = .74 + .38 * random.nextDouble()
            // Keep the patch's original footprint and random sequence. Only the narrow
            // centre of a wind-scoured tuft stands proud of the first snowbanks.
            val frost = !bent && z in 125.6..146.0 && abs(x - nightRoute(z)) < 13
            val height = if (frost) (.04 + .70 * high).coerceIn(.124, .274) else high
            val depth = if (frost) .016 + .16 * buried else buried
            val ax = if (frost) x + (x0 - x) * .52 else x0
            val az = if (frost) z + (z0 - z) * .52 else z0
            val bx = if (frost) x + (x1 - x) * .52 else x1
            val bz = if (frost) z + (z1 - z) * .52 else z1
            val sway = if (frost) height * (.24 + 2.75 * buried) else dx
            val drift = .27 * sway
            if (frost && (!open(ax, az) || !open(bx, bz) || !open(ax + sway, az + drift) || !open(bx + sway, bz + drift) ||
                !clear(minOf(ax, bx), minOf(az, bz), maxOf(ax, bx) + sway, maxOf(az, bz) + drift))) continue
            // Russet tips turn the isolated stems into last year's dry seed heads.
            val tip = if (frost) straw(180.0 + 39 * dry, 176.0 + 24 * dry, 155.0 + 14 * dry, light)
                else if (bent) straw(164.0 + 42 * dry, 117.0 + 26 * dry, 61.0 + 16 * dry, light)
                else if (reeds) straw(181.0, 129.0, 69.0, light)
                else straw(84.0 + 71 * dry, 86.0 + 32 * dry, 48.0 + 19 * dry, light)
            val base = if (frost) straw(72.0 + 8 * dry, 76.0, 70.0, light)
                else straw(36.0 + 17 * dry, 38.0 + 5 * dry, 28.0, light)
            val u = if (reeds && !frost) .5f else 0f
            blade(ax, az, bx, bz, height, depth, sway, tip, base, u)
        }
    }

    private fun blade(ax: Double, az: Double, bx: Double, bz: Double, height: Double, depth: Double,
                      sway: Double, tip: Int, base: Int, u: Float) {
        val drift = .27 * sway
        val y0 = nightLevel(az)
        val y1 = nightLevel(bz)
        val a = mesh.vertex((ax + sway).toFloat(), (y0 + height).toFloat(), (az + drift).toFloat(), tip, u, 0f)
        val b = mesh.vertex((bx + sway).toFloat(), (y1 + height).toFloat(), (bz + drift).toFloat(), tip, u + .5f, 0f)
        val c = mesh.vertex(ax.toFloat(), (y0 - depth).toFloat(), az.toFloat(), base, u, 1f)
        val d = mesh.vertex(bx.toFloat(), (y1 - depth).toFloat(), bz.toFloat(), base, u + .5f, 1f)
        mesh.face(a, c, b)
        mesh.face(b, c, d)
    }

    private fun straw(r: Double, g: Double, b: Double, light: Double) =
        ((r * light).toInt() shl 16) or ((g * light).toInt() shl 8) or (b * light).toInt()
}

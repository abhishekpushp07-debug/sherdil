package app.sherdil.game.bake

import app.sherdil.game.terrain.HeightField
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal fun trailCenter(south: Double): Double =
    80.0 + 6.4 * sin((south - 54.0) * .091) + 1.7 * sin((south - 54.0) * .173)

/** Cosmetic ground cover on the upper approach. Never changes the underlying footing. */
internal fun scree(ground: HeightField): Geometry = Geometry(205).also { mesh ->
    val bank = TrailBank(ground, mesh)
    bank.outcrops()
    bank.fragmentFans()
    bank.tussocks()
}

private enum class Stone(val sides: Int, val rings: Int) {
    OUTCROP(7, 4), SLAB(6, 3), SHARD(5, 3), CHIP(4, 2),
}

private class TrailBank(val ground: HeightField, val mesh: Geometry) {
    // Separate streams keep the bedding and fragmentation stable as the vegetation changes.
    private val rocks = Random(160201L)
    private val chips = Random(160202L)
    private val grass = Random(160203L)

    private fun vertex(x: Double, z: Double, lift: Double, rgb: Int): Int {
        val floor = requireNotNull(ground.floor(x, z))
        return mesh.vertex(x.toFloat(), (floor.up + lift).toFloat(), z.toFloat(), rgb)
    }

    // |dx/dz| of the trail is at most .877. A 1.4-radius allowance keeps
    // even the farthest point of a rotated footprint outside the 1.2 m tread.
    private fun site(z: Double, offset: Double, radius: Double): Double {
        val distance = maxOf(abs(offset), 1.22 + 1.4 * radius)
        return trailCenter(z) + if (offset < 0.0) -distance else distance
    }

    fun outcrops() {
        // Signed offsets, in metres from the spine. Break the exposed banks into
        // short runs of related stone with smaller fragments along the same strike.
        fun shelf(z: Double, offset: Double, radius: Double) {
            val strike = -.52 + .43 * rocks.nextDouble()
            val iron = rocks.nextDouble()
            stone(rocks, z, offset, radius, strike, iron, Stone.OUTCROP)
            repeat(3) {
                val step = radius * (.65 + .42 * it) * if (it == 1) -1.0 else 1.0
                stone(
                    rocks, z + step * sin(strike), offset + step * cos(strike),
                    radius * (.23 + .36 * rocks.nextDouble()), strike + .23 * rocks.nextDouble(),
                    iron, Stone.SLAB,
                )
            }
        }
        shelf(10.0, -14.0, 1.8)
        shelf(12.5, 9.0, 1.4)
        shelf(17.0, 12.5, 1.9)
        shelf(21.0, -5.2, .86)
        shelf(23.5, -9.8, 1.7)
        shelf(28.0, 5.5, 1.13)
        shelf(31.5, 16.0, 1.86)
        shelf(34.0, -8.2, 1.23)
        shelf(36.0, -12.0, 1.4)
        shelf(38.5, 12.0, 1.61)
        shelf(40.0, 9.0, .96)
        shelf(43.0, -5.2, .69)
        shelf(45.0, 4.4, .48)
        shelf(47.0, 13.5, 1.24)
        shelf(49.3, -3.8, .72)
        shelf(53.5, 7.5, .89)
        shelf(59.0, -8.3, 1.6)
        shelf(65.0, 5.4, .97)
    }

    private fun Random.station(index: Int) =
        if (index % 3 == 0) 42.0 + nextDouble() * 13.0 else 6.0 + nextDouble() * 62.0

    fun fragmentFans() {
        repeat(40) { i ->
            val z = chips.station(i)
            val offset = (1.75 + 8.0 * chips.nextDouble()) * if (i % 2 == 0) -1.0 else 1.0
            val iron = chips.nextDouble()
            repeat(2) {
                stone(
                    chips, z + chips.nextDouble(), offset + chips.nextDouble() - .5,
                    .14 + .31 * chips.nextDouble(), -.62 + .83 * chips.nextDouble(), iron, Stone.SHARD,
                )
            }
        }
        repeat(70) { i ->
            val z = chips.station(i)
            val side = if (i % 2 == 0) -1.0 else 1.0
            val margin = 1.27 + 1.7 * chips.nextDouble() * chips.nextDouble()
            repeat(4) {
                stone(
                    chips, z + 1.6 * chips.nextDouble() - .8, side * (margin + .49 * chips.nextDouble()),
                    .025 + .105 * chips.nextDouble(), PI * chips.nextDouble(), chips.nextDouble(), Stone.CHIP,
                )
            }
        }
    }

    private fun stone(
        random: Random, z: Double, offset: Double, radius: Double, strike: Double, iron: Double, type: Stone,
    ) {
        val x = site(z, offset, radius)
        val start = mesh.size
        val n = type.sides
        val width = .51 + .36 * random.nextDouble()
        val height = radius * (.48 + .45 * random.nextDouble())
        val dip = random.nextDouble() * .30 - .15
        val gray = tint(0x42494E, 0xC6BDA9, .49 + .36 * random.nextDouble())
        val oxide = tint(0x515256, 0xB36D3C, iron)
        val base = 0x1C2122
        val along = cos(strike)
        val across = sin(strike)
        for (i in 0 until n) {
            val angle = (2.0 * PI / n) * (i + .32 * random.nextDouble())
            val ray = .75 + .25 * random.nextDouble()
            val a = cos(angle) * ray
            val b = sin(angle) * width * ray
            val u = along * a - across * b
            val v = across * a + along * b
            val sun = (.41 - .48 * u - .19 * v).coerceIn(.02, .95)
            val cap = .77 + .13 * random.nextDouble() + dip * a
            for (row in 0 until type.rings) {
                val top = row == type.rings - 1
                val shrink = if (top) .52 + .31 * random.nextDouble() else 1.0 - row * .06
                val level = when {
                    row == 0 -> -.23
                    top -> cap
                    row == 1 -> .28 + .06 * a
                    else -> .43 + .10 * a
                }
                val color = when {
                    row == 0 -> base
                    top -> tint(0x404950, gray, .30 + .62 * sun)
                    row == 1 -> tint(base, gray, .11 + .43 * sun)
                    else -> tint(base, oxide, .37 + .61 * sun)
                }
                vertex(x + u * radius * shrink, z + v * radius * shrink, height * level, color)
            }
        }
        val root = vertex(x, z, -.25 * height, base)
        val cap = vertex(x + .10 * radius, z, height, tint(gray, 0xDBC8A2, .19 * iron))
        for (i in 0 until n) {
            val a = start + i * type.rings
            val b = start + (i + 1) % n * type.rings
            mesh.face(root, a, b)
            for (j in 0 until type.rings - 1) {
                mesh.face(a + j, a + j + 1, b + j)
                mesh.face(b + j, a + j + 1, b + j + 1)
            }
            mesh.face(cap, b + type.rings - 1, a + type.rings - 1)
        }
    }

    fun tussocks() {
        repeat(116) { i ->
            val z = grass.station(i)
            val side = if (i % 2 == 0) -1.0 else 1.0
            val spread = if (i % 4 < 2) 1.5 else 6.4
            val patch = 1.32 + spread * grass.nextDouble() * grass.nextDouble()
            val straw = grass.nextDouble()
            repeat(4) {
                val offset = patch + .84 * grass.nextDouble()
                val height = (.13 + .27 * grass.nextDouble()) * minOf(1.0, offset - .73)
                tuft(z + 1.9 * grass.nextDouble() - .95, offset * side, height, straw)
            }
        }
    }

    private fun tuft(z: Double, offset: Double, height: Double, straw: Double) {
        val x = site(z, offset, .07 + .65 * height)
        val tip = tint(0x8C9C50, 0xD6B678, straw)
        val stalk = tint(0x395139, 0x937039, straw)
        repeat(7) {
            val angle = 2.4 * it + grass.nextDouble()
            val u = cos(angle)
            val v = sin(angle)
            val ox = x + u * .047 * grass.nextDouble()
            val oz = z + v * .047 * grass.nextDouble()
            val h = height * (.56 + .44 * grass.nextDouble())
            val lean = h * (.15 + .37 * grass.nextDouble())
            val width = .006 + h * .036
            val mid = tint(stalk, tip, .44 * grass.nextDouble())
            val a = vertex(ox - v * width, oz + u * width, -.025, 0x252A1D)
            val b = vertex(ox + v * width, oz - u * width, -.025, 0x252A1D)
            val mx = ox + u * lean * .28
            val mz = oz + v * lean * .28
            val c = vertex(mx - v * width * .65, mz + u * width * .65, h * .62, mid)
            val d = vertex(mx + v * width * .65, mz - u * width * .65, h * .62, mid)
            val e = vertex(ox + u * lean + .11 * h, oz + v * lean, h, tip)
            mesh.face(a, b, c)
            mesh.face(c, b, d)
            mesh.face(c, d, e)
        }
    }

    private fun tint(a: Int, b: Int, amount: Double): Int {
        fun channel(shift: Int): Int {
            val low = (a shr shift) and 255
            val high = (b shr shift) and 255
            return (low + amount * (high - low)).toInt() shl shift
        }
        return channel(16) or channel(8) or channel(0)
    }
}

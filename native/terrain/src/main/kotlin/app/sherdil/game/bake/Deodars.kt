package app.sherdil.game.bake

import app.sherdil.game.terrain.HeightField
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Authored east/south pairs leave a clear centre, west sightline, and open post yard. */
internal fun deodars(ground: HeightField): List<Geometry> {
    val batch = Geometry(layer = 255)
    fun floor(x: Float, z: Float) = ground.floor(x.toDouble(), z.toDouble())!!.up.toFloat()
    fun grove(detail: Detail, vararg sites: Int) {
        for (i in sites.indices step 2) {
            Cedar(sites[i], sites[i + 1], detail, batch, ::floor).grow()
        }
    }
    grove(
        Detail.NEAR,
        62, 32, 90, 29, 55, 22, 95, 24,
        66, 94, 94, 91, 60, 86, 101, 83,
    )
    grove(
        Detail.MIDDLE,
        47, 29, 52, 50, 57, 58, 90, 65, 106, 46,
        40, 80, 112, 92, 122, 118, 62, 152, 93, 155, 45, 164, 111, 163,
    )
    grove(
        Detail.OUTER,
        17, 16, 25, 21, 32, 14, 48, 11, 101, 14, 119, 23, 132, 12, 147, 19,
        11, 48, 32, 55, 39, 64, 15, 72, 23, 84, 11, 88, 33, 91,
        121, 55, 128, 49, 138, 62, 149, 44, 144, 81, 137, 93, 142, 112,
        22, 142, 18, 155, 37, 171, 27, 187, 48, 201, 56, 193,
        99, 184, 110, 196, 118, 183, 135, 177, 146, 158, 139, 153,
    )
    return listOf(batch)
}

/** Place a single tree on a mission floor or the outer slopes beyond its playable limits. */
internal fun deodar(
    east: Int, south: Int, near: Boolean, batch: Geometry, floor: (Float, Float) -> Float,
) = Cedar(east, south, if (near) Detail.NEAR else Detail.OUTER, batch, floor).grow()

// Two sprays cross each bough at different angles. Close trees get an
// extra bend and denser whorls, with the same texture at every distance.
private enum class Detail(val sides: Int, val tiers: Int, val arms: Int, val sections: Int) {
    NEAR(8, 16, 6, 3),
    MIDDLE(6, 13, 5, 2),
    OUTER(5, 11, 4, 2),
}

private enum class Age(val height: Float, val spread: Float, val bare: Float, val bend: Float) {
    OLD(14.8f, 4.2f, .36f, .75f),
    MATURE(11.8f, 3.28f, .28f, .43f),
    YOUNG(7.6f, 1.82f, .19f, .18f),
}

private class Cedar(
    east: Int, south: Int, val detail: Detail,
    val mesh: Geometry, val floor: (Float, Float) -> Float,
) {
    // Independent streams keep every other tree intact when a site is moved.
    private val random = Random(36941L * east + 73477L * south)
    private val age = Age.entries[Math.floorMod(east + 2 * south, Age.entries.size)]
    private val x = east.toFloat()
    private val z = south.toFloat()
    private val y = floor(x, z)
    private val height = age.height * vary(.1f)
    private val drift = (2.0 * PI * random.nextFloat()).toFloat()
    private val span = age.spread * vary(.09f)

    private fun vary(amount: Float) = 1f + amount * (random.nextFloat() * 2f - 1f)
    private fun axisX(t: Float) = x + age.bend * cos(drift) * t * t
    private fun axisZ(t: Float) = z + age.bend * sin(drift) * t * t

    fun grow() {
        trunk()
        for (tier in 0 until detail.tiers) {
            val count = detail.arms + (tier % 3) - 1
            val phase = drift + 2.4f * tier + random.nextFloat()
            for (arm in 0 until count) {
                // Break up the whorls and keep an open pocket in the oldest crowns.
                if (age == Age.OLD && tier == 2 && arm < 2) continue
                val angle = phase + (2f * PI.toFloat() / count) * arm + .8f * (random.nextFloat() - .5f)
                // Tighter spacing at the leader, room for pendulous lower limbs.
                val h = (tier + random.nextFloat()) / detail.tiers
                val t = age.bare + (.995f - age.bare) * (h + .28f * h * (1f - h))
                val fullness = (1f - t) / (1f - age.bare)
                val reach = span * sqrt(fullness) * (.74f + .26f * fullness) * vary(.29f)
                spray(t, angle, reach)
            }
        }
    }

    private fun trunk() {
        val n = detail.sides
        val start = mesh.size
        val thickness = height * .018f
        // Both flare rings follow the actual floor under each rim point, even on cross-slopes.
        for (row in 0..3) {
            val t = when (row) {
                2 -> .20f
                3 -> .68f
                else -> 0f
            }
            val radius = thickness * when (row) {
                0 -> 1.48f
                1 -> 1.20f
                2 -> .87f
                else -> .43f
            }
            for (i in 0 until n) {
                val a = drift + (2.0 * PI * i / n).toFloat()
                val px = axisX(t) + radius * cos(a)
                val pz = axisZ(t) + radius * sin(a)
                val py = when (row) {
                    0 -> floor(px, pz) - .17f
                    1 -> floor(px, pz) + .15f
                    else -> y + height * t
                }
                val sun = (.34f - .53f * cos(a) + .21f * sin(a)) * vary(.2f)
                mesh.vertex(px, py, pz, shade(0x211F1E, 0x80654F, if (row == 0) .05f else sun))
            }
        }
        val root = mesh.vertex(x, y - .17f, z, 0x211E18)
        val leader = mesh.vertex(axisX(1f), y + height, axisZ(1f), 0x57493A)
        for (i in 0 until n) {
            val a = start + i
            val b = start + (i + 1) % n
            for (row in 0..2) {
                val left = a + row * n
                val right = b + row * n
                mesh.face(left, left + n, right)
                mesh.face(right, left + n, right + n)
            }
            mesh.face(root, a, b)
            mesh.face(leader, b + 3 * n, a + 3 * n)
        }
    }

    private fun spray(t: Float, angle: Float, length: Float) {
        val dx = cos(angle)
        val dz = sin(angle)
        val sun = (.45f - .36f * dx + .12f * dz) * vary(.19f)
        val light = sun * (.43f + .57f * t)
        val roll = (random.nextFloat() - .5f) * 1.1f
        val bend = .39f * (random.nextFloat() - .5f)
        val lift = (.10f + .58f * t * t) * vary(.58f)
        val droop = (.47f - .20f * t) * vary(.35f)
        for (plane in 0..1) {
            // A broad lateral spray and a shorter, hanging one share the
            // stem. Vary their cant, length and handedness independently.
            val reach = length * if (plane == 0) 1f else .83f * vary(.19f)
            val spread = length * (if (plane == 0) .57f else .38f) * vary(.23f)
            val cant = roll + plane * 1.57f * vary(.18f)
            val twist = (random.nextFloat() - .5f) * .7f
            val mirror = if (random.nextBoolean()) 1f else -1f
            val start = mesh.size
            for (row in 0..detail.sections) {
                val u = row.toFloat() / detail.sections
                val along = reach * u
                val spine = y + t * height + along * (lift - droop * along / length)
                val width = spread * (.72f + 1.16f * u * (1f - u))
                val sideways = width * cos(cant + twist * u)
                val rise = width * sin(cant + twist * u)
                for (side in -1..1 step 2) {
                    val offset = side * sideways + bend * along * along / length
                    val px = axisX(t) + dx * along - dz * offset
                    val pz = axisZ(t) + dz * along + dx * offset
                    val tip = spine + side * rise
                    val py = if (t < .42f) maxOf(tip, floor(px, pz) + .15f) else tip
                    val glow = light * (.29f + .74f * u) + .13f * u + .16f * side * rise / width
                    val tint = shade(0x132524, 0x818456, glow * vary(.32f))
                    // Half-texel inset keeps (0,0) reserved for solid bark.
                    val v = .5f + side * mirror * (127.5f / 256f)
                    mesh.vertex(px, py, pz, tint, u, v)
                }
                if (row == 0) continue
                val a = start + (row - 1) * 2
                mesh.face(a, a + 1, a + 2)
                mesh.face(a + 1, a + 3, a + 2)
            }
        }
    }

    private fun shade(a: Int, b: Int, weight: Float): Int {
        val t = weight.coerceIn(0f, 1f)
        fun channel(shift: Int): Int {
            val low = (a shr shift) and 255
            val high = (b shr shift) and 255
            return (low + t * (high - low)).toInt() shl shift
        }
        return channel(16) or channel(8) or channel(0)
    }
}

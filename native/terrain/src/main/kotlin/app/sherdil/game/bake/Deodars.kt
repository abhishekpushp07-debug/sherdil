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
    fun grove(detail: Detail, vararg sites: Int) {
        for (i in sites.indices step 2) {
            Cedar(sites[i], sites[i + 1], detail, ground, batch).grow()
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

// Half-outline of a branch in local coordinates, from the bole to the hanging tip.
// More sampling at the two viewpoints gives split sprays without transparent cards.
private enum class Detail(val sides: Int, val tiers: Int, val outline: FloatArray) {
    NEAR(8, 11, floatArrayOf(0f, 0f, .26f, .19f, .43f, .36f, .56f, .18f, .81f, .25f, .74f, .08f, 1f, 0f)),
    MIDDLE(6, 8, floatArrayOf(0f, 0f, .42f, .34f, .56f, .16f, .81f, .22f, 1f, 0f)),
    OUTER(5, 6, floatArrayOf(0f, 0f, .41f, .34f, .74f, .15f, 1f, 0f)),
}

private enum class Age(val height: Float, val spread: Float, val bare: Float, val bend: Float) {
    OLD(14.8f, 4.2f, .36f, .75f),
    MATURE(11.8f, 3.28f, .28f, .43f),
    YOUNG(7.6f, 1.82f, .19f, .18f),
}

private class Cedar(
    east: Int, south: Int, val detail: Detail,
    val ground: HeightField, val mesh: Geometry,
) {
    // Independent streams keep every other tree intact when a site is moved.
    private val random = Random(36941L * east + 73477L * south)
    private val age = Age.entries[(east + 2 * south) % Age.entries.size]
    private val x = east.toFloat()
    private val z = south.toFloat()
    private val y = floor(x, z)
    private val height = age.height * vary(.1f)
    private val drift = (2.0 * PI * random.nextFloat()).toFloat()
    private val span = age.spread * vary(.09f)

    private fun floor(x: Float, z: Float) = ground.floor(x.toDouble(), z.toDouble())!!.up.toFloat()
    private fun vary(amount: Float) = 1f + amount * (random.nextFloat() * 2f - 1f)
    private fun axisX(t: Float) = x + age.bend * cos(drift) * t * t
    private fun axisZ(t: Float) = z + age.bend * sin(drift) * t * t

    fun grow() {
        trunk()
        val step = (.98f - age.bare) / detail.tiers
        for (tier in 0 until detail.tiers) {
            val count = 3 + (tier % 3)
            val level = age.bare + step * tier
            val phase = drift + 2.4f * tier
            for (arm in 0 until count) {
                // Break up the whorls and keep an open pocket in the oldest crowns.
                if (age == Age.OLD && tier == 2 && arm < 2) continue
                val angle = phase + (2f * PI.toFloat() / count) * arm + .8f * (random.nextFloat() - .5f)
                val t = level + step * (.55f * random.nextFloat())
                val fullness = (1f - t) / (1f - age.bare)
                val reach = span * sqrt(fullness) * (.55f + .45f * fullness) * vary(.20f)
                spray(t, angle, reach, step * height)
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
                mesh.vertex(px, py, pz, shade(0x201D1B, 0x91704A, if (row == 0) .05f else sun))
            }
        }
        val root = mesh.vertex(x, y - .17f, z, 0x211E18)
        val leader = mesh.vertex(axisX(1f), y + height, axisZ(1f), 0x747448)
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

    private fun spray(t: Float, angle: Float, length: Float, spacing: Float) {
        val dx = cos(angle)
        val dz = sin(angle)
        val sx = axisX(t)
        val sz = axisZ(t)
        val sy = y + t * height
        val sun = (.45f - .35f * dx + .17f * dz) * vary(.17f)
        val light = sun * (.40f + .60f * t)
        val rise = spacing * (.50f + .45f * t)
        val width = vary(.22f)
        val upper = mesh.vertex(
            sx + .43f * length * dx, sy + rise, sz + .43f * length * dz,
            shade(0x233D34, 0xA39B55, light),
        )
        val lower = mesh.vertex(
            sx + .43f * length * dx, sy - .36f * spacing, sz + .43f * length * dz,
            shade(0x0D1F22, 0x33402A, .65f * light),
        )
        val rim = mesh.size
        val outline = detail.outline
        val count = outline.size - 2
        for (i in 0 until count) {
            val j = 2 * minOf(i, count - i)
            val along = outline[j]
            val side = outline[j + 1] * width * if (i < count / 2) -1f else 1f
            val drop = length * along * along * (.30f - .21f * t) * vary(.34f)
            val tip = sy + rise * along * (.38f + .48f * t) - drop - spacing * .16f * random.nextFloat()
            val px = sx + length * (dx * along - dz * side)
            val pz = sz + length * (dz * along + dx * side)
            // On the uphill side of a young tree, let the lowest sprays skim the slope.
            val py = if (t < .42f) maxOf(tip, floor(px, pz) + .15f) else tip
            val tint = (light * .85f + .13f * along) * vary(.31f)
            mesh.vertex(px, py, pz, shade(0x102826, 0x748643, tint))
        }
        for (i in 0 until count) {
            val a = rim + i
            val b = rim + (i + 1) % count
            mesh.face(upper, b, a)
            mesh.face(lower, a, b)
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

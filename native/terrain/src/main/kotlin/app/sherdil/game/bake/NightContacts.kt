package app.sherdil.game.bake

import app.sherdil.firstnight.ARMOURY_DOOR
import app.sherdil.rules.Shape
import app.sherdil.rules.World
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot

private const val WIDTH = 768
private const val HEIGHT = 1152
private const val SX = WIDTH / 160.0
private const val SZ = HEIGHT / 220.0
private const val CAST_X = .88 / .43
private const val CAST_Z = .20 / .43

/** Ground visibility for the entire first-night map. R8, white in the open, row zero at north. */
internal fun nightContacts(
    world: World, posts: Map<Long, Geometry>, grass: List<Geometry> = emptyList(), chips: Geometry? = null,
): ByteArray {
    val map = ContactMap(listOf(
        Receiver(0.0, 118.5), Receiver(118.5, 142.5), Receiver(142.5, world.size.h),
    ))
    // Roofs and floor/stair assemblies persist. Positive ids can disappear when damaged.
    for ((id, mesh) in posts) {
        if (id == ARMOURY_DOOR) continue
        if (id > 0) {
            val cover = world.cover.find { it.id == id } ?: continue
            if (cover.kind.hp > 0.0) continue
            map.footprint(cover.shape)
        } else if (id !in -3L..-1L) continue
        map.cast(mesh)
    }
    for (mesh in grass) if (mesh.size > 0) map.sedge(mesh)
    if (chips != null && chips.size > 0) map.cast(chips)
    return map.visibility()
}

private class Receiver(val north: Double, val south: Double) {
    val low = nightLevel(south)
    val grade = (low - nightLevel(north)) / (south - north)
    val first = ceil(north * SZ - .5).toInt()
    val last = ceil(south * SZ - .5).toInt() - 1
}

private class ContactMap(private val planes: List<Receiver>) {
    private val hits = IntArray(WIDTH * HEIGHT)
    private val contact = FloatArray(hits.size)

    // NightGrass writes two tips then two roots per card. Shade the root, never the
    // opaque rectangle of the atlas. A short tail follows the same sun as the stone.
    fun sedge(mesh: Geometry) {
        val data = ByteBuffer.wrap(mesh.encode()).order(ByteOrder.LITTLE_ENDIAN)
        require(mesh.size % 4 == 0)
        val cast = hypot(CAST_X, CAST_Z)
        repeat(mesh.size / 4) { card ->
            val start = 8 + card * 80
            fun at(offset: Int) = data.getFloat(start + offset).toDouble()
            val x = (at(40) + at(60)) * .5
            val z = (at(48) + at(68)) * .5
            val height = ((at(4) + at(24)) * .5 - nightLevel(z)).coerceIn(0.0, .3)
            val halfWidth = hypot(at(40) - x, at(48) - z)
            // One texel is about 20 cm. Filter over at least this width, including
            // for narrow seed heads, and keep overlapping stamps from adding up.
            val radius = .224 + .38 * minOf(.25, halfWidth)
            val reach = radius + minOf(.29, height * cast * .60)
            val west = maxOf(0, ((x - radius) * SX).toInt())
            val east = minOf(WIDTH - 1, ((x + reach) * SX).toInt())
            val north = maxOf(0, ((z - reach) * SZ).toInt())
            val south = minOf(HEIGHT - 1, ((z + reach) * SZ).toInt())
            for (row in north..south) for (col in west..east) {
                val dx = (col + .5) / SX - x
                val dz = (row + .5) / SZ - z
                val along = (dx * CAST_X + dz * CAST_Z) / cast
                val u = along / if (along > 0) reach else radius
                val v = (dz * CAST_X - dx * CAST_Z) / (cast * radius)
                val weight = 1 - u * u - v * v
                if (weight <= 0) continue
                val i = row * WIDTH + col
                contact[i] = maxOf(contact[i], ((.15 + .27 * height) * weight * weight).toFloat())
            }
        }
    }

    fun footprint(shape: Shape) {
        val bounds = when (shape) {
            is Shape.Box -> shape
            is Shape.Circle -> Shape.Box(shape.x - shape.r, shape.y - shape.r, 2 * shape.r, 2 * shape.r)
        }
        val radius = .85
        val x0 = maxOf(0, ((bounds.x - radius) * SX).toInt())
        val x1 = minOf(WIDTH - 1, ((bounds.x + bounds.w + radius) * SX).toInt())
        val z0 = maxOf(0, ((bounds.y - radius) * SZ).toInt())
        val z1 = minOf(HEIGHT - 1, ((bounds.y + bounds.h + radius) * SZ).toInt())
        for (row in z0..z1) for (col in x0..x1) {
            val x = (col + .5) / SX
            val z = (row + .5) / SZ
            val distance = when (shape) {
                is Shape.Circle -> hypot(x - shape.x, z - shape.y) - shape.r
                is Shape.Box -> hypot(x - x.coerceIn(shape.x, shape.x + shape.w), z - z.coerceIn(shape.y, shape.y + shape.h))
            }
            val falloff = (1 - distance / radius).coerceIn(0.0, 1.0)
            val i = row * WIDTH + col
            contact[i] = maxOf(contact[i], (falloff * falloff).toFloat())
        }
    }

    fun cast(mesh: Geometry) {
        val bytes = ByteBuffer.wrap(mesh.encode()).order(ByteOrder.LITTLE_ENDIAN)
        val count = bytes.int
        val length = bytes.int
        val p = FloatArray(count * 3)
        var north = Float.POSITIVE_INFINITY
        var south = Float.NEGATIVE_INFINITY
        var top = Float.NEGATIVE_INFINITY
        for (i in p.indices step 3) {
            p[i] = bytes.float
            p[i + 1] = bytes.float
            p[i + 2] = bytes.float
            bytes.position(bytes.position() + 8)
            north = minOf(north, p[i + 2])
            south = maxOf(south, p[i + 2])
            top = maxOf(top, p[i + 1])
        }
        val indices = IntArray(length) { (bytes.short.toInt() and 65535) * 3 }
        val projected = FloatArray(p.size)
        for (plane in planes) {
            if (top <= plane.low || north > plane.south || south + (top - plane.low) * .51 < plane.north) continue
            // Project onto each receiver plane separately. Four subpixel directions give higher
            // casters a wider penumbra. A hit bit is shared by every face on the same sample.
            for (sample in 0..3) {
                val a = if (sample and 1 == 0) -1 else 1
                val b = if (sample and 2 == 0) -1 else 1
                val dx = CAST_X + .06 * a
                val dz = CAST_Z + .035 * b
                for (i in p.indices step 3) {
                    // Intersect the light ray with the inclined receiver, also for vertices
                    // crossing into this plane from a different part of the hillside.
                    val base = plane.low + (p[i + 2] - plane.south) * plane.grade
                    val lift = (p[i + 1] - base) / (1.0 + plane.grade * dz)
                    projected[i] = ((p[i] + lift * dx) * SX - .5 + .25 * b).toFloat()
                    projected[i + 1] = lift.toFloat()
                    projected[i + 2] = ((p[i + 2] + lift * dz) * SZ - .5 - .25 * a).toFloat()
                }
                for (i in indices.indices step 3) {
                    triangle(projected, indices[i], indices[i + 1], indices[i + 2], plane, 1 shl sample)
                }
            }
        }
    }

    private fun triangle(p: FloatArray, a: Int, b: Int, c: Int, plane: Receiver, bit: Int) {
        val ax = p[a]
        val az = p[a + 2]
        val bx = p[b] - ax
        val bz = p[b + 2] - az
        val cx = p[c] - ax
        val cz = p[c + 2] - az
        val area = bx * cz - bz * cx
        if (abs(area) < 1e-6f) return
        val left = maxOf(0, minOf(ax, p[b], p[c]).toInt())
        val right = minOf(WIDTH - 1, maxOf(ax, p[b], p[c]).toInt())
        val first = maxOf(plane.first, minOf(az, p[b + 2], p[c + 2]).toInt())
        val last = minOf(plane.last, maxOf(az, p[b + 2], p[c + 2]).toInt())
        for (z in first..last) for (x in left..right) {
            val u = ((x - ax) * cz - (z - az) * cx) / area
            val v = ((z - az) * bx - (x - ax) * bz) / area
            if (u < 0 || v < 0 || u + v > 1f) continue
            val lift = p[a + 1] + u * (p[b + 1] - p[a + 1]) + v * (p[c + 1] - p[a + 1])
            if (lift <= .02f) continue
            val i = z * WIDTH + x
            hits[i] = hits[i] or bit
        }
    }

    fun visibility(): ByteArray {
        for (i in hits.indices) hits[i] = hits[i].countOneBits()
        return ByteArray(hits.size) { i ->
            val x = i % WIDTH
            val z = i / WIDTH
            val sides = hits[if (x > 0) i - 1 else i] + hits[if (x + 1 < WIDTH) i + 1 else i] +
                hits[if (z > 0) i - WIDTH else i] + hits[if (z + 1 < HEIGHT) i + WIDTH else i]
            val direct = 255f - 116f * (4 * hits[i] + sides) / 32f
            ((direct + (66f - direct) * contact[i]) + .5f).toInt().toByte()
        }
    }
}

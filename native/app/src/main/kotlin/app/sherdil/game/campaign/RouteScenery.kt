package app.sherdil.game.campaign

import app.sherdil.game.expedition.Batch
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/** Static detail below the actor silhouette, packed together for one terrain-side upload. */
internal fun routeScenery(operation: Int, terrain: Batch = routeTerrain(operation)): Batch {
    require(operation in 2..4)
    val field = SceneryMesh(terrain)
    val random = Random(18_937L + operation * 413L)
    val end = when (operation) { 2 -> 73; 3 -> 129; else -> 188 }
    val ridge = operation == 4
    for (line in -8..end step 4) for (column in -32..32 step 4) {
        val east = column + random.between(-1.9, 1.9)
        val north = line + random.between(-1.9, 1.9)
        val skirt = abs(east) > 18.0
        val streak = sin(east * .31 - north * if (ridge) .47 else .18)
        val density = .51 + streak * .23 + if (skirt) .12 else .0
        if (random.nextDouble() >= density) continue
        val direction = if (ridge) -.33 else random.between(.0, 2 * PI)
        repeat(5 + random.nextInt(8)) {
            val angle = random.between(.0, 2 * PI)
            val spread = sqrt(random.nextDouble())
            val along = cos(angle) * spread * if (ridge) 3.25 else 2.5
            val across = sin(angle) * spread * if (ridge) .88 else 1.7
            val x = east + along * cos(direction) - across * sin(direction)
            val n = north + along * sin(direction) + across * cos(direction)
            if (!sceneryShoulder(operation, x, n)) return@repeat
            val dry = ridge || random.nextDouble() < .18
            val flowering = !dry && operation == 2 && random.nextDouble() < .23
            val base = when {
                dry -> 0x685942
                skirt -> 0x364a32
                else -> 0x546042
            }
            val tip = when {
                flowering -> 0xbbae7c
                dry -> 0xa39a7c
                skirt -> 0x64714b
                else -> 0x81915d
            }
            val height = if (ridge) random.between(.12, .41) else random.between(.17, .71)
            field.tuft(random, x, n, height, base, tip, flowering, if (ridge) .39 else .09)
            if (random.nextDouble() < if (ridge) .31 else .085) {
                val radius = random.between(.08, if (ridge) .52 else .39)
                field.stone(random, x + .29, n - .2, radius, ridge)
            }
        }
        if (skirt && random.nextDouble() < .23) {
            field.stone(random, east, north, random.between(.22, .62), ridge)
            val base = field.floorAt(east - .44, north + .3)
            val tip = field.floorAt(east + .63, north - .3)
            field.beam(Place(east - .44, base + .03, north + .3), Place(east + .63, tip + .03, north - .3),
                .046, 0x594b37)
        }
    }
    if (operation == 2) field.fair(random)
    if (operation == 3) field.bank(random)
    return field.batch()
}

private fun sceneryShoulder(operation: Int, east: Double, north: Double): Boolean {
    val trail = when (operation) {
        2 -> 1.6 * sin(north * .21)
        3 -> 2.8 * sin(north / 15.0)
        else -> {
            val t = ((abs(north - ROPE_NORTH) - 2.8) / 11.2).coerceIn(.0, 1.0)
            4.2 * sin(north * .14) * t * t * (3 - 2 * t)
        }
    }
    if (abs(east - trail) < if (operation == 4) 2.85 else 4.15) return false
    if (operation == 3 && abs(north - streamAt(east)) < 3.35) return false
    if (operation == 4 && abs(east) < 5.65 && north in 57.9..63.1) return false
    if (operation != 2) return true
    // Keep ground detail outside the occupied footprints and short exits from the houses.
    val house = (north in 16.0..25.0 && abs(east + 9.0) < 4.4) ||
        (north in 24.0..34.0 && abs(east - 8.0) < 4.4) ||
        (north in 32.0..42.0 && abs(east + 7.0) < 4.4)
    val school = north in 50.0..60.0 && abs(east) < 7.4
    return !house && !school
}

private fun streamAt(east: Double) = 65.0 + 1.7 * sin(east * .17)
private fun Random.between(from: Double, to: Double) = from + nextDouble() * (to - from)

private data class Place(val east: Double, val up: Double, val north: Double) {
    operator fun plus(delta: Place) = Place(east + delta.east, up + delta.up, north + delta.north)
    operator fun minus(delta: Place) = Place(east - delta.east, up - delta.up, north - delta.north)
    operator fun times(scale: Double) = Place(east * scale, up * scale, north * scale)
}

private class SceneryMesh(terrain: Batch) {
    private val ground = terrain.vertices.duplicate().order(ByteOrder.nativeOrder())
    private val row = (1 until terrain.count).first { ground.getFloat(it * STRIDE + 8) != ground.getFloat(8) }
    private val middle = row / 2
    private val spacing = (ground.getFloat((middle + 1) * STRIDE) - ground.getFloat(middle * STRIDE)).toDouble()
    private val firstNorth = 430.0 - ground.getFloat(8)
    private val points = ByteBuffer.allocate(LIMIT * STRIDE).order(ByteOrder.nativeOrder())
    private val faces = ByteBuffer.allocate(LIMIT * 4 * 2).order(ByteOrder.nativeOrder())
    private val low = doubleArrayOf(Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY)
    private val high = doubleArrayOf(Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY)
    private val count get() = points.position() / STRIDE

    /** The dressing stays in the uniform two-metre section, on the same triangles as the floor. */
    fun floorAt(east: Double, north: Double): Double {
        val cx = middle + east / spacing
        val cy = (north - firstNorth) / spacing
        val left = floor(cx).toInt()
        val bottom = floor(cy).toInt()
        val x = cx - left
        val y = cy - bottom
        val first = bottom * row + left
        fun height(index: Int) = ground.getFloat(index * STRIDE + 4).toDouble()
        val across = height(first + 1)
        val up = height(first + row)
        if (x + y <= 1.0) {
            val low = height(first)
            return low + (across - low) * x + (up - low) * y
        }
        val high = height(first + row + 1)
        return high + (up - high) * (1 - x) + (across - high) * (1 - y)
    }

    private fun vertex(at: Place, color: Int, tag: Int, u: Int = 0, v: Int = 0): Int {
        val index = count
        require(index < LIMIT)
        coordinate(0, 80.0 + at.east)
        coordinate(1, at.up)
        coordinate(2, 430.0 - at.north)
        points.put((color shr 16).toByte()).put((color shr 8).toByte()).put(color.toByte())
        points.put(tag.toByte()).putShort(u.toShort()).putShort(v.toShort())
        return index
    }

    private fun coordinate(axis: Int, value: Double) {
        low[axis] = minOf(low[axis], value)
        high[axis] = maxOf(high[axis], value)
        points.putFloat(value.toFloat())
    }

    private fun triangle(a: Int, b: Int, c: Int) {
        faces.putShort(a.toShort()).putShort(b.toShort()).putShort(c.toShort())
    }

    private fun quad(a: Int, b: Int, c: Int, d: Int) {
        triangle(a, b, c)
        triangle(a, c, d)
    }

    fun tuft(random: Random, x: Double, north: Double, height: Double, root: Int, tip: Int,
             flowers: Boolean, lean: Double) {
        val heading = random.between(0.0, PI)
        val origin = floorAt(x, north) - .045
        val stride = if (random.nextDouble() < .22) 3 else 2
        repeat(stride) { card ->
            val angle = heading + card * PI / stride + random.between(-.14, .14)
            val width = height * random.between(.44, .75)
            val dx = width * cos(angle)
            val dz = width * sin(angle)
            val top = origin + height * random.between(.74, 1.16)
            val leanX = height * (lean + random.between(-.12, .12))
            val leanZ = height * random.between(-.19, .08)
            val left = if (flowers && card == 0) 32896 else 128
            val right = if (left == 128) 32639 else 65407
            val near = shade(root, random.between(.82, 1.12))
            val far = shade(tip, random.between(.85, 1.19))
            val leftBase = floorAt(x - dx, north - dz) - .045
            val rightBase = floorAt(x + dx, north + dz) - .045
            val a = vertex(Place(x - dx, leftBase, north - dz), near, 120, left, 65407)
            val b = vertex(Place(x + dx, rightBase, north + dz), near, 120, right, 65407)
            val c = vertex(Place(x + dx + leanX, top + rightBase - origin, north + dz + leanZ), far, 120, right, 128)
            val d = vertex(Place(x - dx + leanX, top + leftBase - origin, north - dz + leanZ), far, 120, left, 128)
            quad(a, b, c, d)
        }
    }

    fun stone(random: Random, x: Double, north: Double, size: Double, ridge: Boolean) {
        val origin = floorAt(x, north) - .04
        val yaw = random.between(.0, 2 * PI)
        val sides = 5 + random.nextInt(2)
        val length = size * if (ridge) random.between(1.13, 1.7) else random.between(.86, 1.28)
        val height = size * random.between(.33, .78)
        val coat = if (ridge) 0x8c7d69 else 0x77796f
        val start = count
        repeat(sides) { i ->
            val angle = yaw + 2 * PI * i / sides + random.between(-.18, .18)
            val px = cos(angle) * length * random.between(.74, 1.18)
            val pn = sin(angle) * size * random.between(.79, 1.18)
            vertex(Place(x + px, floorAt(x + px, north + pn) - .06, north + pn),
                shade(coat, random.between(.54, .81)), 80)
            vertex(Place(x + px * .68, origin + height * random.between(.58, .96), north + pn * .68),
                shade(coat, random.between(.77, 1.24)), 80)
        }
        val summit = vertex(Place(x + length * .19, origin + height, north - size * .13), shade(coat, 1.21), 80)
        repeat(sides) { i ->
            val a = start + 2 * i
            val b = start + 2 * ((i + 1) % sides)
            quad(a, b, b + 1, a + 1)
            triangle(a + 1, b + 1, summit)
        }
    }

    fun beam(from: Place, to: Place, width: Double, color: Int) {
        val delta = to - from
        val groundLength = hypot(delta.east, delta.north)
        val side = if (groundLength < .003) Place(width, .0, .0) else
            Place(-delta.north, .0, delta.east) * (width / groundLength)
        val up = if (groundLength < .003) Place(.0, .0, width) else Place(.0, width, .0)
        val offsets = arrayOf(side + up, side - up, up * -1.0 - side, up - side)
        val start = count
        for (offset in offsets) {
            vertex(from + offset, shade(color, .79), 40)
            vertex(to + offset, color, 40)
        }
        for (face in 0..3) {
            val a = start + 2 * face
            val b = start + 2 * ((face + 1) % 4)
            quad(a, b, b + 1, a + 1)
        }
        quad(start, start + 2, start + 4, start + 6)
        quad(start + 1, start + 7, start + 5, start + 3)
    }

    fun fair(random: Random) {
        val wood = 0x79634b
        for (side in listOf(-1, 1)) {
            val posts = (0..6).map { index ->
                val x = side * (7.4 + .11 * index + random.between(-.24, .24))
                val n = -1.0 + 2.65 * index + random.between(-.23, .23)
                Place(x, .0, n)
            }
            for ((i, post) in posts.withIndex()) {
                beam(post, post + Place(.0, random.between(.68, .96), .0), .071, wood)
                if (i == 0 || i == 3) continue
                val previous = posts[i - 1]
                for (height in listOf(.33, .59)) {
                    beam(previous + Place(.0, height, .0), post + Place(.0, height + .07, .0),
                        .047, shade(wood, random.between(.74, 1.13)))
                }
            }
        }
        val pennants = intArrayOf(0xa77b46, 0x93584b, 0x5d7375, 0xbeb397)
        for ((east, north, length) in listOf(Triple(-7.0, 7.6, 13.5), Triple(8.2, 12.6, 6.0))) {
            fun cord(t: Double) = Place(east + length * t, 3.1 - 1.42 * t * (1 - t), north + t * 2.1)
            beam(cord(.0).copy(up = .0), cord(.0), .084, wood)
            beam(cord(1.0).copy(up = .0), cord(1.0), .084, wood)
            val segments = (length / .73).toInt()
            repeat(segments) { i ->
                val start = i.toDouble() / segments
                val end = (i + 1.0) / segments
                beam(cord(start), cord(end), .011, 0x544738)
                val left = cord(start + (end - start) * .18)
                val right = cord(start + (end - start) * .82)
                val bottom = (left + right) * .5 + Place(random.between(-.14, .14), -.35, .14)
                val ink = pennants[random.nextInt(pennants.size)]
                triangle(vertex(left, ink, 10), vertex(right, ink, 10), vertex(bottom, shade(ink, .82), 10))
            }
        }
    }

    fun bank(random: Random) {
        for (side in listOf(-1, 1)) for (anchor in -31..31 step 3) {
            if (abs(anchor) < 5 || random.nextDouble() < .17) continue
            repeat(11) {
                val x = anchor + random.between(-1.55, 1.55)
                val north = streamAt(x) + side * random.between(3.08, 5.7)
                if (abs(x) < 5.0) return@repeat
                tuft(random, x, north, random.between(.37, .84), 0x3f4e38, 0x8c9367, false, .15)
                if (random.nextDouble() < .27) stone(random, x, north, random.between(.14, .29), false)
            }
        }
    }

    fun batch(): Batch {
        val bounds = FloatArray(6) { i ->
            val axis = i % 3
            (if (i < 3) (low[axis] + high[axis]) * .5 else (high[axis] - low[axis]) * .5).toFloat()
        }
        return Batch(bounds, count, faces.position() / 2, direct(points), direct(faces))
    }

    private fun direct(source: ByteBuffer): ByteBuffer {
        source.flip()
        return ByteBuffer.allocateDirect(source.remaining()).order(ByteOrder.nativeOrder()).apply {
            put(source)
            flip()
        }
    }

    private fun shade(color: Int, light: Double): Int {
        fun component(shift: Int) = (((color shr shift and 255) * light).toInt().coerceIn(0, 255)) shl shift
        return component(16) or component(8) or component(0)
    }

    private companion object {
        const val LIMIT = 57_999
        const val STRIDE = 20
    }
}

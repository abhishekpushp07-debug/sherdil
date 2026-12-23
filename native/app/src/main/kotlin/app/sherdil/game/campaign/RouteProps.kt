package app.sherdil.game.campaign

import app.sherdil.game.expedition.Batch
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private val props by lazy {
    Array<Batch?>(Feature.entries.size) { index ->
        when (Feature.entries[index]) {
            Feature.HOUSE -> PropMesh().apply { building(false) }.batch()
            Feature.SCHOOL -> PropMesh().apply { building(true) }.batch()
            Feature.TRUCK -> PropMesh().apply { truck() }.batch()
            Feature.TREE -> PropMesh().apply { tree() }.batch()
            Feature.ROCK -> PropMesh().apply { rock() }.batch()
            Feature.WALL -> PropMesh().apply {
                shadow(2.25, .58)
                stoneWall(0.0, 0.0, 4.2, 1.15, .70)
            }.batch()
            Feature.BRIDGE -> PropMesh().apply { bridge() }.batch()
            Feature.CACHE -> PropMesh().apply { cache() }.batch()
            Feature.LOOT -> PropMesh().apply { loot() }.batch()
            Feature.NEST -> PropMesh().apply { nest() }.batch()
            Feature.FAMILY, Feature.FAMILY_B, Feature.FAMILY_C, Feature.FAMILY_D,
            Feature.FAMILY_E, Feature.FAMILY_F -> {
                val wear = villagers[index - Feature.FAMILY.ordinal]
                PropMesh(yaw = wear.turn).apply { family(wear) }.batch()
            }
            Feature.MULE -> PropMesh().apply { mule() }.batch()
            Feature.GUN, Feature.FIRING_GUN -> PropMesh(yaw = FORD_BEARING).apply {
                shadow(.82, .93)
                mount(0.0, 0.0, 0.0)
                if (Feature.entries[index] == Feature.FIRING_GUN) muzzle()
            }.batch()
            else -> null
        }
    }
}

internal fun routeProp(kind: Feature): Batch? = props[kind.ordinal]

private data class Point(val x: Double, val y: Double, val z: Double) {
    operator fun plus(other: Point) = Point(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Point) = Point(x - other.x, y - other.y, z - other.z)
    operator fun times(factor: Double) = Point(x * factor, y * factor, z * factor)
    fun cross(other: Point) = Point(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x)
    fun unit() = this * (1 / sqrt(x * x + y * y + z * z))
}

private data class Ink(val rgb: Int, val tag: Int = 10) {
    fun shade(factor: Double): Ink {
        fun channel(shift: Int) = (((rgb shr shift and 255) * factor).toInt().coerceIn(0, 255)) shl shift
        return Ink(channel(16) or channel(8) or channel(0), tag)
    }
}

private val cedar = Ink(0x654836, 40)
private val bark = Ink(0x56473d, 40)
private val masonry = Ink(0x847c70, 60)
private val roof = Ink(0x556269)
private val iron = Ink(0x3b4141)
private val rubber = Ink(0x282a29)
private val shadowInk = Ink(0x3d443d)
private val cliff = Ink(0x807c73, 80)
private val pine = Ink(0x486049, 100)

private class PropMesh(yaw: Double = .0) {
    private val c = cos(yaw)
    private val s = sin(yaw)
    private val points = ByteBuffer.allocate(15_000 * 20).order(ByteOrder.nativeOrder())
    private val faces = ByteBuffer.allocate(15_000 * 2).order(ByteOrder.nativeOrder())
    private val low = doubleArrayOf(Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE)
    private val high = doubleArrayOf(-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE)
    private var count = 0

    fun batch(): Batch {
        val indexCount = faces.position() / 2
        val bounds = FloatArray(6) { i ->
            val axis = i % 3
            (if (i < 3) (low[axis] + high[axis]) * .5 else max(.004, (high[axis] - low[axis]) * .5)).toFloat()
        }
        fun direct(source: ByteBuffer): ByteBuffer {
            source.flip()
            val target = ByteBuffer.allocateDirect(source.remaining()).order(ByteOrder.nativeOrder())
            target.put(source).flip()
            return target
        }
        return Batch(bounds, count, indexCount, direct(points), direct(faces))
    }

    private fun point(at: Point, color: Ink, u: Int = 0, v: Int = 0) {
        coordinate(0, at.x * c - at.z * s)
        coordinate(1, at.y)
        coordinate(2, at.x * s + at.z * c)
        points.put((color.rgb shr 16).toByte()).put((color.rgb shr 8).toByte()).put(color.rgb.toByte())
        points.put(color.tag.toByte()).putShort(u.toShort()).putShort(v.toShort())
        count++
    }

    private fun coordinate(axis: Int, value: Double) {
        low[axis] = min(low[axis], value)
        high[axis] = max(high[axis], value)
        points.putFloat(value.toFloat())
    }

    fun triangle(a: Point, b: Point, c: Point, color: Ink) {
        val first = count
        point(a, color)
        point(b, color)
        point(c, color)
        faces.putShort(first.toShort()).putShort((first + 1).toShort()).putShort((first + 2).toShort())
    }

    fun quad(a: Point, b: Point, c: Point, d: Point, color: Ink, fromU: Int = 0, toU: Int = 0) {
        val first = count
        val v0 = if (color.tag == 100) 128 else 0
        val v1 = if (color.tag == 100) 65407 else 0
        point(a, color, fromU, v0)
        point(b, color, fromU, v1)
        point(c, color, toU, v1)
        point(d, color, toU, v0)
        faces.putShort(first.toShort()).putShort((first + 1).toShort()).putShort((first + 2).toShort())
        faces.putShort(first.toShort()).putShort((first + 2).toShort()).putShort((first + 3).toShort())
    }

    fun box(x: Double, y: Double, z: Double, w: Double, h: Double, d: Double, coat: Ink) {
        val l = x - w / 2
        val r = x + w / 2
        val n = z - d / 2
        val s = z + d / 2
        val t = y + h
        val a = Point(l, y, n)
        val b = Point(r, y, n)
        val c = Point(r, y, s)
        val e = Point(l, y, s)
        val at = Point(l, t, n)
        val bt = Point(r, t, n)
        val ct = Point(r, t, s)
        val et = Point(l, t, s)
        quad(a, at, bt, b, coat.shade(.88))
        quad(b, bt, ct, c, coat.shade(.86))
        quad(c, ct, et, e, coat)
        quad(e, et, at, a, coat.shade(.94))
        quad(at, et, ct, bt, coat.shade(1.11))
        quad(a, b, c, e, coat.shade(.71))
    }

    fun shadow(rx: Double, rz: Double, x: Double = 0.0, z: Double = 0.0) {
        val center = Point(x, .018, z)
        fun rim(i: Int): Point {
            val angle = 2 * PI * i / 16
            return center + Point(rx * cos(angle), 0.0, rz * sin(angle))
        }
        repeat(16) { i -> triangle(center, rim(i + 1), rim(i), shadowInk) }
    }

    fun shaft(start: Point, end: Point, base: Double, tip: Double, coat: Ink, sides: Int = 7) {
        val axis = (end - start).unit()
        val across = axis.cross(if (abs(axis.y) > .9) Point(1.0, 0.0, 0.0) else Point(0.0, 1.0, 0.0)).unit()
        val side = axis.cross(across)
        fun ring(i: Int): Point {
            val angle = 2 * PI * i / sides
            return across * cos(angle) + side * sin(angle)
        }
        repeat(sides) { i ->
            val a = ring(i)
            val b = ring(i + 1)
            val p = start + a * base
            val q = start + b * base
            val u = end + a * tip
            val v = end + b * tip
            quad(p, q, v, u, coat.shade(.86 + .17 * (1 + a.x) * .5))
            triangle(p, start, q, coat.shade(.78))
            triangle(u, v, end, coat.shade(1.07))
        }
    }

    fun oval(center: Point, radii: Point, coat: Ink, sides: Int = 9, stacks: Int = 5) {
        fun rim(row: Int, col: Int): Point {
            val latitude = PI * row / stacks
            val angle = 2 * PI * col / sides
            return center + Point(radii.x * sin(latitude) * cos(angle), radii.y * cos(latitude),
                radii.z * sin(latitude) * sin(angle))
        }
        repeat(sides) { col ->
            val tint = coat.shade(.88 + .17 * (1 + cos(2 * PI * col / sides)) * .5)
            triangle(rim(0, 0), rim(1, col + 1), rim(1, col), tint.shade(1.08))
            for (row in 1 until stacks - 1) {
                quad(rim(row, col), rim(row, col + 1), rim(row + 1, col + 1), rim(row + 1, col), tint)
            }
            triangle(rim(stacks, 0), rim(stacks - 1, col), rim(stacks - 1, col + 1), tint.shade(.88))
        }
    }
}

private fun PropMesh.building(school: Boolean) {
    val w = if (school) 8.4 else 5.3
    val d = if (school) 5.7 else 4.8
    val eave = if (school) 3.27 else 2.94
    val ridge = eave + if (school) 1.34 else 1.48
    val x = w / 2
    val z = d / 2
    shadow(x + .37, z + .44)
    box(0.0, 0.0, 0.0, w + .23, .31, d + .22, masonry.shade(.78))
    box(0.0, .31, 0.0, w, eave - .31, d, masonry)
    box(0.0, eave - .26, 0.0, w + .09, .22, d + .09, cedar.shade(.82))
    for (end in listOf(-z, z)) {
        triangle(Point(-x, eave, end), Point(x, eave, end), Point(0.0, ridge, end), cedar.shade(.79))
        val outward = if (end > 0) .025 else -.025
        for (row in 1..6) {
            val height = row * (ridge - eave) / 7
            val width = (1 - height / (ridge - eave)) * w
            box(0.0, eave + height - .03, end + outward, width * .98, .045, .043, cedar.shade(1.12))
        }
        shaft(Point(-x, eave, end + outward), Point(0.0, ridge, end + outward), .077, .07, cedar)
        shaft(Point(x, eave, end + outward), Point(0.0, ridge, end + outward), .077, .07, cedar)
        box(0.0, eave, end + outward, .14, ridge - eave, .1, cedar.shade(.85))
    }
    for (side in listOf(-1, 1)) {
        val overhang = (x + .34) * side
        val far = z + .36
        quad(Point(0.0, ridge + .09, -far), Point(0.0, ridge + .09, far),
            Point(overhang, eave - .055, far), Point(overhang, eave - .055, -far), roof)
        for (row in 1..9) {
            val t = row / 10.0
            val east = t * overhang
            val height = ridge + .092 + t * (eave - .055 - ridge - .09)
            box(east, height, 0.0, .031, .018, 2 * far, roof.shade(if (row % 2 == 0) .81 else 1.07))
        }
        box(overhang, eave - .17, 0.0, .108, .142, 2 * far, cedar.shade(.78))
        for (edge in listOf(-z, 0.0, z)) box(side * x, .31, edge, .17, eave - .31, .14, cedar.shade(.82))
    }
    box(0.0, ridge + .081, 0.0, .14, .084, d + .74, roof.shade(1.13))
    val front = z + .065
    val door = if (school) 1.48 else .97
    box(0.0, .27, front, door, 2.08, .17, cedar.shade(.58))
    for (i in 1..5) box((i / 6.0 - .5) * door, .31, front + .10, .018, 1.97, .021, cedar.shade(.83))
    for (side in listOf(-1, 1)) box(side * (door / 2 + .04), .28, front + .06, .12, 2.15, .16, cedar)
    box(0.0, 2.34, front + .06, door + .24, .14, .16, cedar)
    box(0.0, .03, z + .42, door + .66, .19, .81, masonry.shade(.92))
    val bays = if (school) listOf(-3.0, -1.55, 1.55, 3.0) else listOf(-1.52, 1.52)
    for (bay in bays) {
        window(bay, front, 1.19, if (school) 1.0 else .86)
        window(bay, -front, 1.24, .81, north = true)
    }
    if (school) {
        for (post in listOf(-1.14, 1.14)) box(post, .08, z + .97, .17, 2.45, .17, cedar)
        quad(Point(-1.44, 2.81, z), Point(-1.44, 2.48, z + 1.18),
            Point(1.44, 2.48, z + 1.18), Point(1.44, 2.81, z), roof.shade(.93))
        box(0.0, 2.38, z + 1.18, 2.88, .12, .13, cedar)
        shaft(Point(0.0, 2.32, z + .95), Point(0.0, 2.53, z + .95), .13, .045, Ink(0x85734d))
    } else {
        box(-1.18, eave + .4, -1.03, .49, 1.17, .48, masonry.shade(.73))
        box(-1.18, eave + 1.52, -1.03, .63, .13, .59, roof.shade(.72))
    }
}

private fun PropMesh.window(x: Double, z: Double, y: Double, width: Double, north: Boolean = false) {
    val offset = if (north) -.048 else .048
    box(x, y, z, width + .19, .85, .13, cedar.shade(.77))
    box(x, y + .085, z + offset, width - .069, .67, .12, Ink(0x354045))
    box(x, y + .36, z + offset * 2, width, .058, .121, cedar)
    box(x, y + .065, z + offset * 2, .062, .73, .12, cedar)
    box(x, y - .048, z + offset * 2, width + .27, .087, .18, masonry.shade(.81))
}

private fun PropMesh.tree() {
    shadow(1.83, 1.34, .48, .12)
    val height = 9.7
    val foot = Point(0.0, 0.0, 0.0)
    val mid = Point(.15, height * .47, -.09)
    val top = Point(.49, height, -.19)
    shaft(foot, mid, .23, .12, bark, 9)
    shaft(mid, top, .12, .025, bark, 8)
    repeat(5) { i ->
        val a = i * 2 * PI / 5
        shaft(Point(.58 * cos(a), .023, .58 * sin(a)), Point(.01, .32, .0), .034, .12, bark)
    }
    repeat(14) { tier ->
        val t = tier / 14.0
        val level = 1.74 + 7.25 * t
        val center = Point(.46 * t * t, level, -.18 * t)
        val arms = if (tier < 9) 6 else 4
        repeat(arms) { arm ->
            val angle = 2.37 * tier + arm * 2 * PI / arms + .16 * sin(arm + 2.0 * tier)
            val forward = Point(cos(angle), 0.0, sin(angle))
            val side = Point(-sin(angle), 0.0, cos(angle))
            val length = (2.83 * (1 - t) + .28) * (.86 + .2 * sin(arm * 1.59 + tier))
            val tip = center + forward * length + Point(0.0, -.20 + .51 * t, 0.0)
            if (tier < 9) shaft(center, tip, .055 * (1 - t), .009, bark.shade(.97), 5)
            repeat(2) { plane ->
                val incline = .12 + 1.16 * plane + .32 * sin(tier + arm * 1.3)
                val spread = side * cos(incline) + Point(0.0, sin(incline), 0.0)
                val half = length * (if (plane == 0) .30 else .23)
                val start = center + forward * (.12 * length)
                val bend = center + forward * (.59 * length) + Point(0.0, .18 + .29 * t, 0.0)
                val finish = if (plane == 0) tip else center + (tip - center) * .87
                val shade = pine.shade(.68 + .24 * t + .18 * cos(angle + .8) + .08 * plane)
                quad(start - spread * half * .62, start + spread * half * .62,
                    bend + spread * half, bend - spread * half, shade, 128, 36000)
                quad(bend - spread * half, bend + spread * half,
                    finish + spread * half * .39, finish - spread * half * .39, shade.shade(1.13), 36000, 65407)
            }
        }
    }
}

private val looseStone by lazy { PropMesh().apply { rock(false) }.batch() }

internal fun airborneRock(): Batch = looseStone

/** Roll about the centre of the rock. Its contact disc is reserved for the settled mesh. */
internal fun rockTransform(matrix: FloatArray, x: Double, y: Double, scale: Double, lift: Double, roll: Double) {
    val c = cos(roll)
    val s = sin(roll)
    val pivot = .58 * scale
    matrix.fill(0f)
    matrix[0] = (scale * c).toFloat()
    matrix[1] = (scale * s).toFloat()
    matrix[4] = -matrix[1]
    matrix[5] = matrix[0]
    matrix[10] = scale.toFloat()
    matrix[12] = (80.0 + x + pivot * s).toFloat()
    matrix[13] = (lift + pivot * (1 - c)).toFloat()
    matrix[14] = (430.0 - y).toFloat()
    matrix[15] = 1f
}

private fun PropMesh.rock(landed: Boolean = true) {
    if (landed) shadow(.99, .77)
    val offsets = doubleArrayOf(1.02, .86, 1.0, .88, 1.04, .93, .82, .95, .88)
    fun rim(row: Int, column: Int): Point {
        val i = column % offsets.size
        val angle = i * 2 * PI / offsets.size + row * .13
        val span = when (row) { 0 -> .79; 1 -> 1.0; else -> .56 }
        val y = when (row) { 0 -> 0.0; 1 -> .37 + .15 * sin(i * 2.16); else -> .98 + .21 * sin(i * 1.15) }
        return Point(cos(angle) * offsets[i] * span - row * .043, y,
            sin(angle) * offsets[i] * span * .84 + row * .033)
    }
    repeat(offsets.size) { i ->
        for (row in 0..1) {
            val tint = cliff.shade(.74 + .18 * row + .13 * sin(i * 1.62 + row))
            triangle(rim(row, i), rim(row + 1, i), rim(row + 1, i + 1), tint)
            triangle(rim(row, i), rim(row + 1, i + 1), rim(row, i + 1), tint.shade(.94))
        }
        triangle(rim(2, i), Point(-.18, 1.24, .12), rim(2, i + 1),
            cliff.shade(1.04 + .13 * sin(i * 1.92)))
    }
}

private fun PropMesh.stoneWall(x: Double, z: Double, w: Double, h: Double, d: Double) {
    box(x, .02, z, w, h * .88, d * .87, masonry.shade(.66))
    val courses = 4
    for (course in 0 until courses) {
        val bottom = h * course / courses
        val count = max(4, (w / .48).toInt() + course % 2)
        val width = w / count
        for (i in 0 until count) {
            val east = x - w / 2 + (i + .5) * width
            val face = .91 + .14 * sin(i * 1.6 + course * 2.1)
            val stone = masonry.shade(.8 + .29 * (.5 + .5 * sin(i * 1.92 + course)))
            box(east, bottom + .025, z, width - .029, h / courses - .04, d * face, stone)
        }
    }
}

private fun PropMesh.truck() {
    shadow(1.59, 3.21)
    val canvas = Ink(0x666d53)
    val steel = Ink(0x414a3d)
    val window = Ink(0x516165)
    box(0.0, .55, .02, 1.95, .2, 5.35, iron)
    box(0.0, .69, .83, 2.28, .27, 3.54, steel)
    box(0.0, .87, -1.42, 2.15, 1.23, 1.71, canvas)
    box(0.0, .77, -2.49, 1.83, .55, 1.06, canvas.shade(.93))
    box(0.0, 1.93, -1.46, 2.23, .19, 1.77, canvas.shade(1.13))
    box(0.0, 1.38, -2.29, 1.82, .44, .065, window)
    box(0.0, 1.38, -2.33, .075, .44, .07, steel)
    box(0.0, 1.42, -.55, 1.36, .38, .08, window.shade(.78))
    for (side in listOf(-1, 1)) {
        box(side * 1.08, 1.41, -1.56, .063, .43, .84, window)
        box(side * 1.13, 1.19, -1.43, .073, .051, .13, iron)
        box(side * 1.09, .96, .83, .13, .56, 3.54, steel)
        box(side * 1.15, .53, -1.49, .31, .12, .88, iron)
        for (i in 0..7) box(side * 1.16, .99, -.64 + i * .43, .056, .52, .071, iron.shade(1.1))
        for (z in listOf(-2.02, 1.44, 2.18)) {
            val axle = Point(side * 1.03, .53, z)
            val face = Point(side * 1.31, .53, z)
            shaft(axle, face, .51, .51, rubber, 14)
            shaft(face, Point(side * 1.33, .53, z), .282, .282, iron.shade(1.42), 12)
            shaft(Point(side * 1.33, .53, z), Point(side * 1.39, .53, z), .108, .088, iron.shade(.76), 8)
        }
        box(side * .82, .54, 2.66, .21, .15, .099, Ink(0xa04637))
        box(side * .65, .93, -3.025, .26, .18, .077, Ink(0xd0c69d))
    }
    box(0.0, .54, 2.72, 2.21, .137, .17, iron)
    box(0.0, .54, -3.01, 2.21, .15, .17, iron)
    box(0.0, .91, 2.58, 2.22, .52, .13, steel)
    box(0.0, .91, -3.03, .97, .26, .061, iron)
    for (i in 0..5) box(-.38 + i * .153, .92, -3.07, .042, .24, .043, steel.shade(1.2))
    val tilt = Ink(0x888068)
    for (i in 0..5) {
        val z = -.63 + i * .645
        box(0.0, 1.76, z, 2.24, .073, .63, tilt.shade(1.0 + .08 * sin(i * 1.76)))
        for (side in listOf(-1, 1)) {
            quad(Point(side * 1.10, 1.78, z - .31), Point(side * 1.10, 1.78, z + .31),
                Point(side * 1.08, 1.43, z + .31), Point(side * 1.08, 1.43, z - .31), tilt.shade(.85))
        }
    }
    box(0.0, 1.46, 2.54, 2.16, .32, .063, tilt.shade(.83))
}

private fun PropMesh.bridge() {
    shadow(1.71, 3.42)
    for (side in listOf(-1, 1)) {
        box(side * 1.20, .04, 0.0, .27, .23, 6.7, cedar.shade(.68))
        for (north in listOf(-2.58, -.87, .87, 2.58)) {
            box(side * 1.36, .02, north, .155, if (abs(north) > 2) .86 else 1.04, .15, cedar)
        }
        shaft(Point(side * 1.36, .82, -2.74), Point(side * 1.36, .82, 2.74), .062, .062, cedar, 5)
        shaft(Point(side * 1.36, .55, -2.73), Point(side * 1.36, .55, 2.73), .031, .031, cedar.shade(.7), 5)
    }
    for (i in 0..22) {
        val north = -3.19 + .29 * i
        box(.016 * sin(i.toDouble()), .24, north, 2.89 + .06 * sin(i * 1.3), .115, .275,
            cedar.shade(.86 + .21 * (.5 + .5 * sin(i * 1.91))))
    }
    for (end in listOf(-3.29, 3.29)) box(0.0, .035, end, 2.92, .17, .36, masonry.shade(.77))
}

private fun PropMesh.crate(x: Double, y: Double, z: Double, size: Double) {
    val body = cedar.shade(1.08)
    box(x, y, z, size, .76 * size, size, body)
    for (side in listOf(-1, 1)) {
        box(x + side * size * .34, y + .76 * size, z, .076 * size, .061 * size, size + .045, iron)
        box(x + side * size * .34, y + .035, z + size * .51, .075 * size, .77 * size, .055, cedar.shade(.76))
        box(x, y + .13 * size, z + side * size * .51, size + .046, .075 * size, .046, cedar.shade(.77))
    }
}

private fun PropMesh.cache() {
    shadow(1.12, .87)
    crate(-.58, .01, .26, .71)
    crate(-.58, .56, .25, .52)
    crate(.59, .01, .41, .67)
    val enamel = Ink(0x7d4536)
    for (x in listOf(.26, .79)) {
        val z = -.35 + x * .11
        shaft(Point(x, .022, z), Point(x, .85, z), .242, .24, enamel, 11)
        for (height in listOf(.13, .40, .72)) {
            shaft(Point(x, height, z), Point(x, height + .045, z), .253, .253, enamel.shade(.77), 11)
        }
        shaft(Point(x + .09, .852, z), Point(x + .09, .89, z), .062, .062, iron, 7)
    }
}

private fun PropMesh.loot() {
    shadow(.39, .34)
    val tin = Ink(0x777c62)
    box(0.0, .033, 0.0, .64, .26, .44, tin.shade(.9))
    box(0.0, .292, 0.0, .67, .065, .47, tin)
    box(0.0, .20, .236, .117, .125, .028, iron)
    box(0.0, .423, 0.0, .18, .034, .045, iron)
    for (side in listOf(-1, 1)) box(side * .084, .356, 0.0, .03, .08, .04, iron)
    box(0.0, .092, .226, .24, .085, .009, Ink(0xb6a66e))
}

private fun PropMesh.nest() {
    shadow(2.27, 1.54)
    val cloth = Ink(0x88795d)
    for (row in 0..2) {
        for (i in -3..3) {
            val x = i * .54 + (row % 2) * .19
            val z = -.58 + .10 * abs(i)
            oval(Point(x, .12 + row * .168, z), Point(.318, .109, .215), cloth.shade(.83 + .17 * sin(i + row.toDouble())), 7, 4)
        }
        for (side in listOf(-1, 1)) for (i in 0..2) {
            oval(Point(side * (1.77 + .08 * i), .12 + row * .168, -.19 + .43 * i + row % 2 * .127),
                Point(.22, .107, .265), cloth.shade(.84 + .07 * sin(i + row.toDouble())), 7, 4)
        }
    }
    crate(1.31, .025, .87, .67)
    mount(-.27, .02, .14)
}

private fun PropMesh.mount(x: Double, y: Double, z: Double) {
    val pivot = Point(x, y + .88, z)
    for (foot in listOf(Point(x - .68, y + .04, z + .44), Point(x + .68, y + .04, z + .44),
        Point(x, y + .04, z - .74))) {
        shaft(foot, pivot, .036, .046, iron, 6)
    }
    shaft(Point(x, y + .32, z), pivot, .09, .087, iron)
    box(x, y + .88, z - .015, .193, .167, .73, iron)
    shaft(Point(x, y + 1.015, z - .27), Point(x, y + 1.055, z - 1.01), .061, .026, iron, 8)
    shaft(Point(x, y + 1.054, z - .985), Point(x, y + 1.057, z - 1.09), .042, .036, iron, 8)
    box(x - .207, y + .72, z + .03, .256, .283, .32, Ink(0x636650))
    box(x, y + .88, z + .46, .137, .108, .29, cedar.shade(.84))
    for (side in listOf(-1, 1)) box(x + side * .119, y + .78, z + .438, .05, .18, .071, iron)
}

private fun PropMesh.muzzle() {
    val tip = Point(.0, 1.057, -1.09)
    val light = Ink(0xffedab)
    shaft(tip, Point(.0, 1.07, -1.53), .115, .006, light, 6)
    for (i in 0..4) {
        val a = i * 2.0 * PI / 5
        shaft(tip, Point(.19 * cos(a), 1.06 + .19 * sin(a), -1.31), .054, .0, Ink(0xffac43), 4)
    }
    shaft(Point(.0, 1.09, -2.3), Point(.0, 1.13, -4.9), .021, .008, light, 4)
}

private enum class Headwear { CAP, WRAP, HAIR }

private data class Wear(
    val height: Double, val width: Double, val stride: Double, val turn: Double, val hem: Double,
    val wool: Int, val trousers: Int, val scarf: Int, val skin: Int, val head: Int, val headwear: Headwear,
)

private val villagers = listOf(
    Wear(1.00, 1.00, .067, .08, .01, 0x736154, 0x474848, 0x865b42, 0xac876e, 0x444547, Headwear.CAP),
    Wear(.91, .92, -.045, -.12, -.06, 0x8c7b61, 0x544b44, 0x66594d, 0x99775d, 0xb9a28a, Headwear.WRAP),
    Wear(.96, .91, .103, -.15, .06, 0x596468, 0x524e4a, 0xa37b52, 0xaa856c, 0x534942, Headwear.HAIR),
    Wear(1.04, 1.05, -.083, .16, -.045, 0x6b7055, 0x454947, 0x575644, 0x93715a, 0x817263, Headwear.CAP),
    Wear(.94, 1.07, .034, .04, -.06, 0x785a58, 0x5b544c, 0x91705c, 0xa47e63, 0x726057, Headwear.WRAP),
    Wear(1.02, .88, -.115, -.06, .12, 0x807561, 0x4c5555, 0x626a63, 0xb38a6b, 0x625e57, Headwear.HAIR),
)

private fun PropMesh.family(wear: Wear) {
    val wool = Ink(wear.wool)
    val trousers = Ink(wear.trousers)
    val scarf = Ink(wear.scarf)
    val skin = Ink(wear.skin)
    val headcloth = Ink(wear.head)
    fun at(x: Double, y: Double, z: Double) = Point(x * wear.width, y * wear.height, z)
    fun pad(x: Double, z: Double) {
        val center = Point(x, .018, z)
        fun edge(index: Int, radius: Double): Point {
            val angle = 2 * PI * index / 10
            return center + Point(.105 * radius * cos(angle), 0.0, .152 * radius * sin(angle))
        }
        repeat(10) { i ->
            triangle(center, edge(i + 1, .67), edge(i, .67), Ink(0x565548))
            quad(edge(i, .67), edge(i + 1, .67), edge(i + 1, 1.0), edge(i, 1.0), Ink(0x817762))
        }
    }
    for (side in listOf(-1, 1)) {
        val x = side * .113
        val stride = side * wear.stride
        val ankle = at(x * 1.1, .137, stride)
        val knee = at(x, .414, stride - .028)
        val thigh = at(x * .84, .762, .012)
        pad(ankle.x, stride - .052)
        shaft(ankle, knee, .066, .089, trousers, 9)
        shaft(knee, thigh, .088, .108, trousers.shade(1.07), 9)
        oval(Point(ankle.x, .082, stride - .057), Point(.089, .069, .155), Ink(0x483d34), 10, 5)
        oval(Point(ankle.x, .035, stride - .058), Point(.090, .024, .157), rubber, 10, 4)

        val shoulder = at(side * .202, 1.353, .019)
        val elbow = at(side * .290, 1.116, -stride * .39)
        val cuff = at(side * .278, .877 + side * .027, -stride * 1.05 - .066)
        shaft(shoulder, elbow, .105, .086, wool, 10)
        shaft(elbow, cuff, .090, .065, wool.shade(.94), 10)
        shaft(cuff + (elbow - cuff) * .13, cuff, .067, .066, wool.shade(.78), 10)
        oval(Point(cuff.x, cuff.y - .048, cuff.z - .006), Point(.048, .083, .043), skin, 8, 5)
        oval(Point(cuff.x - side * .032, cuff.y - .036, cuff.z - .025),
            Point(.024, .045, .028), skin.shade(.92), 7, 4)
    }

    // The wool coat hangs from the shoulder, with alternating folds around the open hem.
    val rings = listOf(
        Point(.289, .558 + wear.hem, .181), Point(.276, .667 + .8 * wear.hem, .166), Point(.219, .99, .154),
        Point(.236, 1.235, .162), Point(.233, 1.367, .133), Point(.101, 1.453, .098),
    )
    fun fold(row: Int, column: Int): Point {
        val ring = rings[row]
        val angle = 2 * PI * column / 16
        val pleat = if (column % 2 == 0) 1.06 else .94
        val gather = if (row < 3) pleat else 1.0
        val hem = if (row == 0) .031 * sin(5 * angle + wear.turn * 8) else 0.0
        val swing = if (row < 3) wear.stride * (.81 - .24 * row) * cos(angle) else 0.0
        return at(ring.x * cos(angle) * gather, ring.y + hem, ring.z * sin(angle) * gather + .019 + swing)
    }
    repeat(16) { index ->
        val variation = .92 + .11 * sin(index * .97) + if (index % 2 == 0) .04 else -.04
        for (row in 0 until rings.lastIndex) {
            val tone = wool.shade(variation * if (row == 0) .91 else 1.0)
            quad(fold(row, index), fold(row + 1, index), fold(row + 1, index + 1),
                fold(row, index + 1), tone)
        }
        triangle(at(0.0, .569 + wear.hem, .019), fold(0, index + 1), fold(0, index), wool.shade(.6))
    }
    shaft(at(.007, 1.018, -.139), at(.007, 1.408, -.098), .012, .011, wool.shade(.64), 5)
    shaft(at(-.167, 1.021, .113), at(-.185, 1.357, .107), .011, .009, wool.shade(1.13), 5)

    val side = if (wear.stride < 0) -1 else 1
    val drape = if (wear.headwear == Headwear.WRAP) .88 else 1.08 + wear.hem
    val loose = if (wear.headwear == Headwear.WRAP) .18 else .117
    oval(at(.0, 1.431, -.006), Point(.132, .094, .120), scarf, 12, 6)
    quad(at(side * .024, 1.463, .111), at(side * (.024 + loose), 1.411, .121),
        at(side * (.064 + loose), drape, .177), at(side * .073, drape + .034, .205), scarf)
    quad(at(side * (.004 + loose), 1.42, .124), at(side * (.024 + loose), 1.411, .125),
        at(side * (.064 + loose), drape, .181), at(side * (.044 + loose), drape + .004, .184), scarf.shade(1.22))
    quad(at(-.081, 1.485, -.075), at(.069, 1.442, -.122), at(.033, 1.204, -.159),
        at(-.081, 1.235, -.166), scarf.shade(1.06))

    oval(at(.0, 1.576, -.013), Point(.111, .147 * wear.height, .116), skin, 13, 8)
    oval(at(.0, 1.564, -.125), Point(.025, .041, .028), skin.shade(1.08), 8, 5)
    for (side in listOf(-1, 1)) {
        if (wear.headwear != Headwear.WRAP) {
            oval(at(side * .112, 1.569, -.014), Point(.021, .039, .034), skin.shade(.9), 8, 5)
        }
        oval(at(side * .051, 1.606, -.114), Point(.021, .007, .011), headcloth.shade(.72), 7, 4)
    }
    when (wear.headwear) {
        Headwear.CAP -> {
            val tall = .069 + wear.width * .006
            oval(at(.0, 1.683, -.002), Point(.123, tall, .122), headcloth, 13, 6)
            oval(at(.0, 1.654, -.003), Point(.127, .025, .124), headcloth.shade(1.17), 13, 5)
        }
        Headwear.WRAP -> {
            oval(at(.0, 1.586, .065), Point(.133, .166, .082), headcloth, 13, 7)
            oval(at(.0, 1.686, .008), Point(.131, .078, .125), headcloth.shade(1.07), 13, 6)
            quad(at(-.111, 1.647, .040), at(-.085, 1.672, -.013),
                at(-.063, 1.412, -.106), at(-.113, 1.42, .047), headcloth.shade(.89))
        }
        Headwear.HAIR -> {
            oval(at(.0, 1.611, .029), Point(.116, .121, .093), headcloth, 13, 7)
            oval(at(-.018, 1.683, -.018), Point(.102, .055, .108), headcloth.shade(1.10), 13, 5)
        }
    }
}

private fun PropMesh.mule() {
    shadow(.64, 1.13, 0.0, -.04)
    val hide = Ink(0x756658)
    val dark = Ink(0x4d433b)
    val muzzle = Ink(0x978e7e)
    oval(Point(0.0, .99, .10), Point(.321, .344, .67), hide, 13, 7)
    oval(Point(0.0, 1.025, .49), Point(.32, .33, .32), hide.shade(.89))
    oval(Point(0.0, 1.01, -.373), Point(.262, .32, .34), hide.shade(1.02))
    shaft(Point(0.0, 1.05, -.36), Point(0.0, 1.46, -.66), .22, .128, hide, 10)
    oval(Point(0.0, 1.47, -.795), Point(.14, .196, .238), hide, 10, 6)
    oval(Point(0.0, 1.337, -.986), Point(.126, .116, .149), muzzle)
    shaft(Point(0.0, 1.29, -.383), Point(0.0, 1.624, -.73), .082, .039, dark)
    for (side in listOf(-1, 1)) {
        shaft(Point(side * .083, 1.573, -.74), Point(side * .139, 1.876, -.739), .052, .014, dark, 6)
        shaft(Point(side * .092, 1.618, -.773), Point(side * .137, 1.849, -.757), .025, .009, muzzle, 5)
        oval(Point(side * .124, 1.504, -.852), Point(.025, .027, .030), rubber, 6, 4)
        for (end in listOf(-1, 1)) {
            val dz = end * .42
            val dx = side * .181
            val knee = Point(dx * .98, .48, dz + (if (end > 0) -.14 else .044))
            val ankle = Point(dx, .101, dz + side * .028)
            shaft(Point(dx, .92, dz), knee, .105, .057, hide.shade(.90))
            shaft(knee, ankle, .059, .043, dark)
            oval(ankle, Point(.073, .079, .091), rubber, 8, 4)
        }
        oval(Point(side * .343, 1.014, .16), Point(.174, .256, .33), Ink(0x9b886c), 9, 6)
        shaft(Point(side * .368, .827, .16), Point(side * .356, 1.278, .16), .032, .032, cedar.shade(.71), 6)
    }
    shaft(Point(0.0, 1.12, .648), Point(.11, .77, .86), .043, .023, dark)
    shaft(Point(.11, .77, .86), Point(.155, .49, .80), .026, .049, dark)
    box(0.0, 1.25, .156, .62, .07, .67, Ink(0x766457))
    shaft(Point(-.32, 1.355, .242), Point(.32, 1.355, .242), .106, .106, Ink(0x86836c), 10)
    shaft(Point(-.135, 1.362, -.886), Point(.135, 1.362, -.886), .027, .027, cedar.shade(.67))
}

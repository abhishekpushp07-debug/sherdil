package app.sherdil.game.bake

import app.sherdil.actors.rig.Vec3
import app.sherdil.firstnight.ARMOURY_DOOR
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Destruction removes a whole numbered piece, including its trim. Roofs hide independently. */
internal fun nightPosts(world: World): Map<Long, Geometry> = buildMap {
    fun add(id: Long, kind: CoverKind? = null, draw: PostBuilder.() -> Unit) {
        val piece = PostBuilder(id, kind)
        piece.draw()
        put(id, piece.mesh)
    }
    for (piece in world.cover) add(piece.id, piece.kind) { cover(piece) }
    add(-1L) { floorsAndStair(world.lamps) }
    add(-2L) { signalRoof() }
    add(-3L) { armouryRoof() }
}

private const val CEDAR = 0x74482D
private const val HEARTWOOD = 0x513529
private const val IRON = 0x464947
private const val SLATE = 0x70695E
private val south = -Vec3.FORWARD

private fun tone(rgb: Int, light: Double): Int {
    fun channel(shift: Int) = (((rgb shr shift and 255) * light).toInt().coerceIn(0, 255)) shl shift
    return channel(16) or channel(8) or channel(0)
}

private class PostBuilder(id: Long, kind: CoverKind?) {
    // The mask is constant within one draw. A stone needs the cliff texture even beside
    // a building, and packed snow on the bank should not inherit the timber grain.
    val mesh = Geometry(when (kind) {
        CoverKind.ROCK, CoverKind.BOULDER -> 216
        CoverKind.BERM -> 219
        else -> 205
    })
    private val random = Random(8021L + id * 907L)
    private fun noise() = random.nextDouble() * 2 - 1
    // Model heights are relative to the visible grade. Use every corner's own Z,
    // including the downhill side of a wall. The rules retain their original terraces.
    private fun vertex(p: Vec3, c: Int) =
        mesh.vertex(p.x.toFloat(), (p.y + nightLevel(p.z)).toFloat(), p.z.toFloat(), c)

    private fun quad(a: Vec3, b: Vec3, c: Vec3, d: Vec3, colour: Int) {
        val n = ((b - a) cross (d - a)).unit()
        val light = .74 + n.y * .14 + .44 * maxOf(0.0, -.81 * n.x + .51 * n.y - .27 * n.z)
        val tint = tone(colour, light)
        val i = vertex(a, tint)
        vertex(b, tint)
        vertex(c, tint)
        vertex(d, tint)
        mesh.face(i, i + 1, i + 2)
        mesh.face(i, i + 2, i + 3)
    }

    private fun prism(o: Vec3, a: Vec3, b: Vec3, c: Vec3, tint: Int) {
        fun pair(u: Vec3, v: Vec3, w: Vec3) {
            quad(o, o + v, o + v + u, o + u, tint)
            quad(o + w, o + w + u, o + w + u + v, o + w + v, tint)
        }
        pair(a, b, c)
        pair(b, c, a)
        pair(c, a, b)
    }

    // X and Z centre, Y at the underside.
    private fun box(x: Double, y: Double, z: Double, w: Double, h: Double, d: Double, c: Int) {
        prism(Vec3(x - w / 2, y, z - d / 2), Vec3.RIGHT * w, Vec3.UP * h, south * d, c)
    }

    private fun beam(a: Vec3, b: Vec3, size: Double, tint: Int) {
        val axis = (b - a).unit()
        val side = (axis cross if (abs(axis.y) > .98) south else Vec3.UP).unit() * size
        val up = axis cross side
        prism(a - (side + up) * .5, side, up, b - a, tint)
    }

    /** A shared ring profile for barrels and posts. */
    private fun rounded(
        centre: Vec3, w: Double, d: Double, h: Double, tint: Int,
        sides: Int = 10, trunk: Boolean = false,
    ) {
        val start = mesh.size
        for (row in 0..2) {
            val radius = when {
                trunk -> when (row) { 0 -> 1.0; 1 -> .61; else -> .21 }
                row == 0 -> .87
                row == 1 -> 1.0
                else -> .88
            }
            val level = when (row) { 0 -> 0.0; 1 -> if (trunk) .21 else .52; else -> 1.0 }
            for (i in 0 until sides) {
                val angle = 2 * PI * i / sides
                val scale = .5 * radius
                val x = cos(angle)
                val z = sin(angle)
                val light = .59 + .42 * level - x * .19 - z * .08 + .08 * noise()
                vertex(centre + Vec3(x * w * scale, h * level, z * d * scale), tone(tint, light))
            }
        }
        val cap = vertex(centre + Vec3.UP * h, tone(tint, 1.12))
        for (i in 0 until sides) {
            val a = start + i
            val b = start + (i + 1) % sides
            for (row in 0..1) {
                val l = a + row * sides
                val r = b + row * sides
                mesh.face(l, l + sides, r)
                mesh.face(r, l + sides, r + sides)
            }
            mesh.face(cap, b + 2 * sides, a + 2 * sides)
        }
    }

    fun cover(piece: Cover) {
        val s = when (val shape = piece.shape) {
            is Shape.Box -> shape
            is Shape.Circle -> Shape.Box(shape.x - shape.r, shape.y - shape.r, shape.r * 2, shape.r * 2)
        }
        val x = s.x + s.w / 2
        val z = s.y + s.h / 2
        val y = 0.0
        val h = piece.kind.height.metres
        when (piece.kind) {
            CoverKind.HUT_WALL -> if (piece.id == ARMOURY_DOOR) door(s, y, h) else wall(s, h, true)
            CoverKind.STONE_WALL_HIGH -> wall(s, h, false)
            CoverKind.SANDBAG_WALL -> sandbags(s, h)
            CoverKind.WRECK -> tank(x, y, z, s.w, h)
            CoverKind.ROCK, CoverKind.BOULDER -> rock(s, h)
            CoverKind.BERM -> snowbank(s, y, h)
            CoverKind.LOG_PILE -> logs(s, y, h)
            CoverKind.TREE -> {
                // The living cedar continues above this wide, tapered root flare.
                rounded(Vec3(x, y - .12, z), s.w, s.h, h + .12, 0x624638, 12, trunk = true)
                for (i in 0..9) {
                    val a = i * PI / 5
                    val radial = Vec3(cos(a), 0.0, sin(a))
                    beam(Vec3(x, y + .45, z) + radial * .31, Vec3(x, y, z) + radial * .57, .14, HEARTWOOD)
                }
            }
            CoverKind.FENCE -> {
                for (i in 0..7) box(x, y - .1, s.y + .14 + i * (s.h - .28) / 7, .12, h + .1, .21, CEDAR)
                for (dy in listOf(.22, .73)) box(x + .11, y + dy, z, .10, .13, s.h, HEARTWOOD)
            }
            CoverKind.CRATE -> {
                box(x, y - .05, z, .94, h + .04, .94, 0x91724D)
                for (side in listOf(-.45, .45)) {
                    for (end in listOf(-.45, .45)) box(x + side, y, z + end, .1, h, .1, CEDAR)
                    for (dy in listOf(.0, .87)) box(x, y + dy, z + side, 1.0, .13, .1, HEARTWOOD)
                    beam(Vec3(x - .4, y + .13, z + side), Vec3(x + .4, y + .87, z + side), .09, CEDAR)
                }
            }
            else -> error("Unhandled Pehli Raat cover " + piece.kind)
        }
    }

    /** A fractured central slab and two smaller outcrops sharing its direction of bedding. */
    private fun rock(s: Shape.Box, h: Double) {
        val x = s.x + s.w / 2
        val z = s.y + s.h / 2
        val strike = .40 + .36 * noise()
        val snowy = z > 120.0
        val granite = if (noise() < 0.0) 0x8B8582 else 0x898989
        fun slab(cx: Double, cz: Double, scale: Double, height: Double, sides: Int) {
            val phase = PI * noise()
            val lean = .23 * noise()
            val rise = .12 * noise()
            val ring = doubleArrayOf(.94, 1.0, .94, .87, .93, .80, .60, .33)
            val levels = doubleArrayOf(-.22, .07, .33, .38, .42, .70, .86, .95)
            val cap = ring.size * sides
            val points = Array(cap + 1) { Vec3.ZERO }
            for (i in 0 until sides) {
                val a = i * 2 * PI / sides
                // Break one side along an oblique plane and chip its edge. Neighbouring
                // strata share the same fracture rather than forming independent rings.
                val fold = .058 * sin(3 * a + phase) + .038 * sin(5 * a - phase)
                val cut = minOf(.96 + fold, .67 / maxOf(.1, cos(a - strike - phase)))
                val tilt = rise * cos(a - strike) + .08 * sin(2 * a - phase)
                for (row in ring.indices) {
                    val t = levels[row]
                    val r = ring[row] * (cut + .039 * noise())
                    val u = r * cos(a) + lean * t
                    val v = r * sin(a) + .12 * t * sin(phase)
                    val shelf = when (row) {
                        0 -> -.18
                        7 -> height * (.95 + .035 * noise())
                        else -> height * (t + tilt * (1 - t * t) + .018 * noise())
                    }
                    points[row * sides + i] = Vec3(
                        x + s.w * .5 * (cx + scale * u), shelf,
                        z + s.h * .5 * (cz + scale * v),
                    )
                }
            }
            points[cap] = Vec3(x + s.w * .5 * (cx + scale * lean), height, z + s.h * .5 * cz)
            val start = mesh.size
            for (row in ring.indices) for (i in 0 until sides) {
                val at = row * sides + i
                val next = row * sides + (i + 1) % sides
                val prev = row * sides + (i + sides - 1) % sides
                val spine = points[minOf(cap, at + sides)] - points[maxOf(at - sides, i)]
                val normal = (spine cross (points[next] - points[prev])).unit()
                val light = maxOf(0.0, -.82 * normal.x + .55 * normal.y - .18 * normal.z)
                val shade = .76 + .32 * light + .31 * normal.y + .075 * noise()
                val frost = snowy && row >= 5 && (row == 7 ||
                    points[at].y / height + .16 * normal.y + .11 * noise() > .90)
                val colour = when {
                    frost -> tone(0xE1E8E9, .89 + .13 * light + .045 * noise())
                    row == 3 -> tone(granite, shade * .66)
                    row < 2 -> tone(granite, shade * .69)
                    else -> tone(granite, shade)
                }
                vertex(points[at], colour)
            }
            vertex(points[cap], if (snowy) 0xF1F1E7 else tone(granite, 1.28))
            for (i in 0 until sides) {
                val a = start + i
                val b = start + (i + 1) % sides
                for (row in 0 until ring.lastIndex) {
                    val l = a + row * sides
                    val r = b + row * sides
                    mesh.face(l, l + sides, r)
                    mesh.face(r, l + sides, r + sides)
                }
                mesh.face(start + cap, b + cap - sides, a + cap - sides)
            }
        }
        slab(.0, .0, .88, h, 24)
        for (side in listOf(-1, 1)) {
            val a = strike + .29 * noise()
            slab(side * .63 * cos(a), side * .63 * sin(a), .36, h * (.44 + .21 * noise()), 12)
        }
    }

    /** Interpolate baked light from the four corners without adding a material or a lamp draw. */
    private fun wash(a: Vec3, b: Vec3, c: Vec3, d: Vec3, ca: Int, cb: Int, cc: Int, cd: Int) {
        val i = vertex(a, ca)
        vertex(b, cb)
        vertex(c, cc)
        vertex(d, cd)
        mesh.face(i, i + 1, i + 2)
        mesh.face(i, i + 2, i + 3)
    }

    private fun window(armoury: Boolean, at: (Double, Double, Double) -> Vec3) {
        // The boarding stays solid behind the glass. Three rings of faces make a projecting
        // casing and a 5 cm reveal. Light dies on the jamb behind the partly closed shutter.
        fun ring(r: Double, bottom: Double, top: Double, depth: Double) = arrayOf(
            at(-r, bottom, depth), at(r, bottom, depth), at(r, top, depth), at(-r, top, depth),
        )
        val root = ring(.58, 1.11, 2.32, .006)
        val lip = ring(.56, 1.12, 2.30, .116)
        val rim = ring(.46, 1.22, 2.19, .108)
        val back = ring(.46, 1.22, 2.19, .054)
        val spill = if (armoury) 0xBE8046 else 0xDA8B42
        val inner = intArrayOf(0x563226, spill, 0x91532C, 0x40291F)
        for (i in 0..3) {
            val j = (i + 1) % 4
            val edge = if (i == 2) 0x836348 else 0x402A22
            wash(root[i], root[j], lip[j], lip[i], 0x231D1D, 0x231D1D, edge, edge)
            wash(lip[i], lip[j], rim[j], rim[i], edge, edge, inner[j], inner[i])
            wash(rim[i], rim[j], back[j], back[i], inner[i], inner[j], 0x312321, 0x1E1B1B)
        }
        val shade = 0x15171B
        wash(back[0], back[1], back[2], back[3], shade, shade, shade, shade)
        fun pane(left: Double, low: Double, right: Double, top: Double, depth: Double,
                 a: Int, b: Int, c: Int, d: Int) {
            wash(at(left, low, depth), at(right, low, depth), at(right, top, depth), at(left, top, depth),
                a, b, c, d)
        }
        val glow = if (armoury) 0xF79A47 else 0xFFBA62
        // Leave the dark wood visible between the panes and in the gap behind the shutter.
        pane(-.28, 1.23, -.036, 1.67, .058, 0x382A27, 0x99502B, 0xEC9043, 0x60402F)
        pane(.036, 1.23, .45, 1.67, .058, 0xCC7539, 0x784328, glow, 0xFFD282)
        pane(-.28, 1.73, -.036, 2.18, .058, 0x66452F, 0xF09646, 0x814925, 0x352B27)
        pane(.036, 1.73, .45, 2.18, .058, 0xFFCE77, glow, 0x81492A, 0xAB5E2C)
        pane(-.026, 1.22, .026, 2.19, .079, 0x40271E, 0x754124, 0x422A1D, 0x251B19)
        pane(-.46, 1.22, -.339, 2.19, .087, 0x3F291E, 0x784125, 0x562F1D, 0x292022)
    }

    private fun wall(s: Shape.Box, h: Double, hut: Boolean) {
        val east = s.w > s.h
        val length = maxOf(s.w, s.h)
        val thickness = minOf(s.w, s.h)
        val delta = if (east) Vec3.RIGHT else south
        val across = if (east) south else Vec3.RIGHT
        val origin = Vec3(s.x + (s.w - length * delta.x) / 2, 0.0, s.y + (s.h - length * delta.z) / 2)
        val armoury = hut && s.x < 60.0
        // Keep masonry courses short on long stretches of the sloping revetment.
        var start = 0.0
        while (start < length) {
            val end = if (hut || east) length else minOf(length, 3 * (kotlin.math.floor((s.y + start) / 3) + 1) - s.y)
            val lengthHere = end - start
            fun block(u: Double, v: Double, w: Double, height: Double, depth: Double, tint: Int) {
                val p = origin + delta * (start + u)
                box(p.x, v, p.z, if (east) w else depth, height, if (east) depth else w, tint)
            }
            block(lengthHere / 2, -.15, lengthHere, h + .15, thickness, if (hut) HEARTWOOD else 0x47403B)
            val stone = if (!hut) h - .14 else if (armoury) .94 else .58
            for (side in listOf(-1.0, 1.0)) {
                fun at(u: Double, height: Double, out: Double) = origin + delta * (start + u) +
                    Vec3.UP * height + across * ((thickness / 2 + out) * side)
                fun panel(u: Double, v: Double, w: Double, height: Double, depth: Double, tint: Int) {
                    val a = at(u, v, depth)
                    val b = at(u + w, v, depth)
                    val rise = Vec3.UP * height
                    if (east == (side > 0)) quad(a, b, b + rise, a + rise, tint)
                    else quad(b, a, a + rise, b + rise, tint)
                }
                val rows = ceil(stone / .29).toInt()
                val rise = stone / rows
                for (row in 0 until rows) {
                    var u = .006
                    while (u < lengthHere - .025) {
                        val w = minOf(lengthHere - u - .006, .62 + .24 * noise())
                        panel(u, row * rise + .008, w, rise - .016, .012, tone(SLATE, 1.18 + .24 * noise()))
                        u += w + .012
                    }
                }
                if (!hut) continue
                if (armoury) {
                    panel(.01, stone, lengthHere - .02, h - stone - .03, .01, 0xBDA888)
                    val bays = ceil(lengthHere / 1.65).toInt()
                    val step = lengthHere / bays
                    for (i in 0 until bays) {
                        val u = i * step
                        // Bed the brace halfway into the plaster, clear of the window backing.
                        val low = at(u + .09, 1.06, .004)
                        val high = at(u + step - .09, 2.78, .004)
                        if (i % 2 == 0) beam(low, high, .094, CEDAR)
                        else beam(at(u + .09, 2.78, .004), at(u + step - .09, 1.06, .004), .094, CEDAR)
                    }
                } else {
                    for (i in 0..11) panel(.006, stone + i * .2, lengthHere - .012, .189, .012, tone(0x936641, 1 + .16 * noise()))
                }
                val count = if (lengthHere < 5.0) 1 else 2
                for (k in 0 until count) {
                    val u = (k + .5) * lengthHere / count
                    val direction = if (k == 0) 1.0 else -1.0
                    window(armoury) { offset, v, depth -> at(u + direction * offset, v, depth) }
                }
            }
            if (hut) {
                val posts = ceil(lengthHere / 1.65).toInt()
                for (i in 0..posts) {
                    val u = .073 + (lengthHere - .146) * i / posts
                    block(u, stone - .04, .14, h - stone + .04, thickness + .09, HEARTWOOD)
                }
                for (v in listOf(stone - .07, h - .17)) block(lengthHere / 2, v, lengthHere, .14, thickness + .12, CEDAR)
            } else block(lengthHere / 2, stone, lengthHere, h - stone, thickness + .05, 0x958776)
            start = end
        }
    }

    private fun door(s: Shape.Box, y: Double, h: Double) {
        val x = s.x + s.w / 2
        val z = s.y + s.h / 2
        box(x, y - .03, z, s.w, h + .03, s.h, 0x35261D)
        for (i in 0..9) box(s.x + s.w * (i + .5) / 10, y, z, s.w / 10 - .009, 2.48, s.h + .025, tone(CEDAR, 1 + .13 * noise()))
        for (v in listOf(.25, 2.05)) box(x, y + v, z, s.w, .115, s.h + .05, IRON)
        box(x + .18, y + .96, z, .40, .065, s.h + .09, 0xBC9B5D)
    }

    private fun sandbags(s: Shape.Box, h: Double) {
        val courses = 5
        val count = (s.w / (.84 + .07 * noise())).roundToInt()
        val pitch = s.w / count
        val phase = PI * noise()
        // Shared bedding lines press the upper load into the sacks below.
        fun bed(course: Int, u: Double) = course * h / courses + .014 * sin(phase + course * 2.3 + u * 4.3)
        for (course in 0 until courses) {
            val stagger = (course % 2) * .5
            val sacks = count + course % 2
            var left = .0
            for (i in 1..sacks) {
                val right = if (i == sacks) s.w else pitch * (i - stagger + .12 * noise())
                val lo = maxOf(.0, left - .022)
                val hi = minOf(s.w, right + .022)
                val start = mesh.size
                val jute = tone(if (noise() > .0) 0xBB935F else 0xAB8456, .98 + .10 * noise())
                val skew = .017 * noise()
                val seam = .46 + .09 * noise()
                val breadth = s.h / 2 - .024 - .004 * course + .004 * noise()
                val ribs = if (hi - lo < .60) 4 else 5

                // Each transverse section pinches at a folded seam, then flares at the lip.
                // Narrow the gathered ends and let the cloth sag between them.
                for (rib in 0 until ribs) {
                    val end = rib == 0 || rib == ribs - 1
                    val t = when (rib) {
                        0 -> .0
                        ribs - 1 -> 1.0
                        1 -> .14 + .05 * noise()
                        ribs - 2 -> .86 + .05 * noise()
                        else -> .5 + .11 * noise()
                    }
                    val u = lo + (hi - lo) * t
                    val base = if (course == 0) -.046 else bed(course, u) - .028
                    val top = if (course == courses - 1) h + .014 * noise() - (if (end) .034 else .0)
                        else bed(course + 1, u) + .023
                    val fold = seam + .027 * noise() - .28 * t * (1 - t)
                    val depth = breadth * (if (end) .87 else 1 + .014 * noise())
                    val z = s.y + s.h / 2 + skew * (2 * t - 1)
                    val wear = (if (end) .61 else 1.0) * (.96 + .077 * noise())
                    fun cloth(across: Double, rise: Double, light: Double) {
                        val point = Vec3(s.x + u, base + rise * (top - base), z + across * depth)
                        vertex(point, tone(jute, light * wear * (1 + .068 * noise())))
                    }
                    val crown = if (course == courses - 1) 1.20 else .64
                    cloth(.84, .0, .30)
                    cloth(.988, .24, .77)
                    cloth(.939, fold, .49)
                    cloth(1.0, fold + .075, 1.04)
                    cloth(.84, 1.0, crown)
                    cloth(-.84, 1.0, crown)
                    cloth(-1.0, fold + .12, 1.10)
                    cloth(-.941, fold + .04, .48)
                    cloth(-.98, .23, .78)
                    cloth(-.84, .0, .30)
                }
                for (rib in 1 until ribs) for (j in 0 until 10) {
                    val a = start + (rib - 1) * 10 + j
                    val b = start + (rib - 1) * 10 + (j + 1) % 10
                    mesh.face(a, a + 10, b)
                    mesh.face(b, a + 10, b + 10)
                }
                // Close both tucked ends across the thickness of the sack.
                val last = start + (ribs - 1) * 10
                for (j in 0..3) {
                    mesh.face(start + j, start + j + 1, start + 9 - j)
                    mesh.face(start + 9 - j, start + j + 1, start + 8 - j)
                    mesh.face(last + j, last + 9 - j, last + j + 1)
                    mesh.face(last + 9 - j, last + 8 - j, last + j + 1)
                }
                left = right
            }
        }
    }

    private fun snowbank(s: Shape.Box, y: Double, h: Double) {
        val width = 32
        val base = mesh.size
        for (i in 0..width) {
            val x = s.x + s.w * i / width
            val peak = if (i == width / 2) h else h * (.93 + .065 * noise())
            val mid = s.y + s.h * (.5 + .12 * noise())
            vertex(Vec3(x, y - .1, s.y), 0x71695D)
            vertex(Vec3(x, y + peak * .74, s.y + .16), 0xA0ABB3)
            vertex(Vec3(x, y + peak, mid), 0xE5E4D8)
            vertex(Vec3(x, y + peak * .78, s.y + s.h - .15), 0xBCC4CA)
            vertex(Vec3(x, y - .1, s.y + s.h), 0x645E55)
            if (i == 0) continue
            for (j in 0..3) {
                val a = base + (i - 1) * 5 + j
                mesh.face(a, a + 1, a + 5)
                mesh.face(a + 1, a + 6, a + 5)
            }
        }
        for (i in 1..3) {
            mesh.face(base, base + i + 1, base + i)
            val end = base + 5 * width
            mesh.face(end, end + i, end + i + 1)
        }
    }

    private fun logs(s: Shape.Box, y: Double, h: Double) {
        // Three, two, one. The 30-degree facets meet both supporting logs beneath each cut.
        val r = h * .19
        val rise = (h - 2 * r + .03) / 2
        for (row in 0..2) for (i in 0 until 3 - row) {
            val z = s.y + s.h / 2 + (i - (2 - row) * .5) * 2 * r
            val mid = y + r - .03 + row * rise
            val a = Vec3(s.x + .055 + .05 * noise(), mid, z)
            val b = Vec3(s.x + s.w - .055 + .05 * noise(), mid, z)
            val left = vertex(a, 0xA67748)
            val right = vertex(b, 0xA67748)
            fun offset(k: Int) = Vec3(0.0, cos(k * PI / 6), sin(k * PI / 6)) * r
            for (k in 0..11) {
                val c = offset(k)
                val d = offset(k + 1)
                quad(a + c, a + d, b + d, b + c, tone(0x69432B, 1 + .2 * noise()))
                val start = mesh.size - 4
                mesh.face(left, start + 1, start)
                mesh.face(right, start + 3, start + 2)
            }
        }
    }

    private fun tank(x: Double, y: Double, z: Double, w: Double, h: Double) {
        val base = Vec3(x, y, z)
        rounded(base - Vec3.UP * .14, w, w, .57, 0x655F55, 20)
        val bands = listOf(.26 to IRON, .46 to 0x566763, 1.12 to 0xAB9E7D, 1.29 to 0x4A5D59, 1.98 to IRON)
        for (i in 0 until 20) {
            fun at(k: Int, dy: Double, r: Double): Vec3 {
                val a = PI * k / 10
                return base + Vec3(r * cos(a), dy, r * sin(a))
            }
            val r = w / 2 - .07
            for ((j, band) in bands.withIndex()) {
                val low = band.first
                val high = bands.getOrNull(j + 1)?.first ?: h - .14
                quad(at(i, low, r), at(i, high, r), at(i + 1, high, r), at(i + 1, low, r), tone(band.second, 1 + .08 * noise()))
            }
            quad(at(i, h - .14, r), at(i, h - .03, .48), at(i + 1, h - .03, .48), at(i + 1, h - .14, r), IRON)
            if (i % 4 == 0) beam(at(i, .4, r), at(i, 2.0, r), .063, IRON)
        }
        rounded(base + Vec3.UP * (h - .10), 1.12, 1.12, .10, 0x67675D, 14)
    }

    // The sill remains when the roof is cut away. Keep the warm pool inside the door jambs.
    private fun threshold(x: Double, north: Double, half: Double) {
        for (side in listOf(-1.0, 1.0)) {
            fun step(z: Double, height: Double) = Vec3(x, height, north + z)
            val end = Vec3.RIGHT * (half * side)
            val foot = step(-.22, -.01)
            val edge = step(-.19, .028)
            val worn = step(-.15, .039)
            val back = step(.34, .020)
            wash(foot, foot + end, edge + end, edge, 0x432D28, 0x33251E, 0x5B3525, 0x935732)
            wash(edge, edge + end, worn + end, worn, 0xE19B54, 0x845131, 0x975D39, 0xFFB964)
            wash(worn, worn + end, back + end, back, 0xDA853D, 0x76422A, 0x443226, 0x7F4E33)
        }
    }

    private fun lantern(x: Double, north: Double) {
        val z = north - .20
        // Bracket ties into the lintel. The hood overhangs the glass and darkens its upper edge.
        box(x, 2.742, north - .075, .084, .063, .31, IRON)
        fun level(r: Double, h: Double) = arrayOf(
            Vec3(x - r, h, z - r), Vec3(x + r, h, z - r),
            Vec3(x + r, h, z + r), Vec3(x - r, h, z + r),
        )
        val base = level(.084, 2.494)
        val glass = level(.113, 2.69)
        val brim = level(.192, 2.69)
        val cap = level(.058, 2.822)
        for (i in 0..3) {
            val j = (i + 1) % 4
            wash(base[i], base[j], glass[j], glass[i], 0xFFDF9C, 0xFFCB69, 0xC6772B, 0xF69B47)
            quad(glass[i], glass[j], brim[j], brim[i], 0xAE622B)
            quad(brim[i], brim[j], cap[j], cap[i], IRON)
        }
        quad(base[0], base[1], base[2], base[3], 0x7E4827)
        quad(cap[3], cap[2], cap[1], cap[0], IRON)
    }

    fun floorsAndStair(lamps: List<Vec2>) {
        fun floorboards(x: Double, z: Double, w: Double, d: Double, n: Int) {
            val y = .015
            for (i in 0 until n) {
                val a = Vec3(x, y, z + i * d / n)
                val b = Vec3(x, y, z + (i + 1) * d / n)
                quad(a, b, b + Vec3.RIGHT * w, a + Vec3.RIGHT * w, tone(0x735439, .91 + .13 * noise()))
            }
        }
        floorboards(81.29, 93.29, 5.42, 5.42, 21)
        floorboards(49.79, 92.29, 8.42, 7.42, 29)
        threshold(81.95, 93.0, .64)
        threshold(54.3, 92.0, .79)
        val y = 0.0
        // The east entrance changes floors at x=87. The roof edge meets the top tread here.
        for (i in 1..12) {
            val x = 88.2 - (i - .5) * .1
            box(x, y + .25 * i - .07, 98.05, .18, .07, 1.14, 0x886644)
        }
        for (z in listOf(97.49, 98.61)) {
            beam(Vec3(88.21, y, z), Vec3(87.0, y + 3.0, z), .116, HEARTWOOD)
            beam(Vec3(88.21, y + .79, z), Vec3(87.0, y + 3.79, z), .057, IRON)
            for (end in listOf(0, 1)) box(88.2 - end * 1.2, y + end * 3, z, .054, .80, .054, IRON)
        }
        for (at in lamps) {
            box(at.x, -.1, at.y, .088, 2.61, .088, IRON)
            box(at.x, 2.51, at.y, .24, .32, .24, 0xFFCA73)
            box(at.x, 2.83, at.y, .43, .07, .43, 0x554636)
        }
    }

    fun signalRoof() {
        val y = 3.0
        // Walkable roof, with narrow standing seams and a fascia clear of the stair.
        box(84.0, y - .16, 96.0, 6.0, .16, 6.0, 0x586565)
        for (i in 0..23) box(81.125 + .25 * i, y, 96.0, .021, .018, 6.02, 0x727A74)
        for (z in listOf(92.91, 99.09)) box(84.0, y - .24, z, 6.38, .23, .19, 0x7C4630)
        box(80.91, y - .24, 96.0, .19, .23, 6.0, CEDAR)
        box(87.09, y - .24, 95.2, .19, .23, 4.4, CEDAR)
        box(81.95, y - .53, 93.15, 1.44, .39, .36, HEARTWOOD)
        lantern(81.95, 93.0)

        // Tripod feet converge on a radio mast. Keep the fire marker clear for the player.
        val mast = Vec3(86.05, y, 94.15)
        val head = mast + Vec3.UP * 2.18
        for (i in 0..2) {
            val a = 2 * PI * i / 3
            beam(mast + Vec3(.65 * cos(a), 0.0, .65 * sin(a)), head, .073, IRON)
        }
        box(mast.x, y + 1.73, mast.z, .083, 3.51, .083, IRON)
        for (i in 0..2) box(mast.x, y + 3.61 + i * .48, mast.z, 1.61 - .31 * i, .052, .052, 0x767774)
        box(mast.x, y + 5.24, mast.z, .14, .17, .14, 0xCE522C)
        val fire = Vec3(84.0, y, 95.0)
        rounded(fire, .85, .85, .35, 0x423A32, 12)
        for (i in 0..7) {
            val a = i * PI / 4
            val spoke = Vec3(cos(a), 0.0, sin(a))
            beam(fire + spoke * .31, fire + spoke * .45 + Vec3.UP * .56, .043, IRON)
        }
    }

    fun armouryRoof() {
        val y = 3.0
        box(54.3, y - .48, 92.15, 1.62, .47, .35, HEARTWOOD)
        lantern(54.3, 92.0)
        // Shallow sheet-metal gable: folded sheets and raised ribs catch alternate bands of light.
        val ridge = y + 1.33
        val pitch = 4.42
        for (side in listOf(-1, 1)) {
            val far = 96.0 + side * pitch
            fun line(x: Double, lift: Double) = Vec3(x, y - .11 + lift, far)
            for (i in 0 until 100) {
                val x = 49.10 + .098 * i
                val left = if (i % 2 == 0) .0 else .034
                val right = .034 - left
                val a = line(x, left)
                val b = line(x + .098, right)
                val c = Vec3(b.x, ridge + right, 96.0)
                val d = Vec3(a.x, ridge + left, 96.0)
                val sheet = tone(if (i / 12 == 5) 0x776C59 else 0x677775, 1 + noise() * .05)
                if (side > 0) quad(a, b, c, d, sheet) else quad(b, a, d, c, sheet)
            }
            box(54.0, y - .28, far, 9.88, .21, .16, HEARTWOOD)
            box(54.0, y - .04, 96.0 + side * 3.85, 9.20, .19, .31, CEDAR)
        }
        for (x in listOf(49.5, 58.5)) {
            val tip = Vec3(x, ridge, 96.0)
            val a = vertex(Vec3(x, y - .01, 92.0), 0x654331)
            vertex(tip, 0x92694B)
            vertex(Vec3(x, y - .01, 100.0), 0x594130)
            if (x < 54) mesh.face(a, a + 2, a + 1) else mesh.face(a, a + 1, a + 2)
            for (z in listOf(91.58, 100.42)) beam(Vec3(x, y - .11, z), tip, .155, CEDAR)
            box(x, y, 96.0, .14, 1.32, .14, HEARTWOOD)
        }
        box(54.0, ridge, 96.0, 9.97, .093, .22, 0x45524E)
        box(57.23, y + .21, 97.55, .39, 1.35, .45, 0x746256)
        box(57.23, y + 1.56, 97.55, .51, .10, .57, IRON)
    }
}

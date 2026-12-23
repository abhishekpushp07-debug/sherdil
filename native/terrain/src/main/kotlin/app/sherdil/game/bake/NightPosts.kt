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
private const val HOAR = 0xD0DEEA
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
    // Material selection lives in the existing normalized UV, shared by all
    // vertices of each face. Keep every destructible piece in its original draw.
    private fun vertex(p: Vec3, c: Int, finish: Float = 0f) =
        mesh.vertex(p.x.toFloat(), (p.y + nightLevel(p.z)).toFloat(), p.z.toFloat(), c, finish)

    private fun quad(a: Vec3, b: Vec3, c: Vec3, d: Vec3, colour: Int, finish: Float = 0f) {
        val n = ((b - a) cross (d - a)).unit()
        val light = .74 + n.y * .14 + .44 * maxOf(0.0, -.88 * n.x + .43 * n.y - .20 * n.z)
        val tint = tone(colour, light)
        val i = vertex(a, tint, finish)
        vertex(b, tint, finish)
        vertex(c, tint, finish)
        vertex(d, tint, finish)
        mesh.face(i, i + 1, i + 2)
        mesh.face(i, i + 2, i + 3)
    }

    private fun prism(o: Vec3, a: Vec3, b: Vec3, c: Vec3, tint: Int) {
        val finish = when (tint) {
            CEDAR, HEARTWOOD -> if (maxOf(abs(a.y), abs(b.y), abs(c.y)) >
                maxOf(abs(a.x), abs(b.x), abs(c.x), abs(a.z), abs(b.z), abs(c.z))) .1f else .2f
            HOAR -> .7f
            IRON -> .8f
            else -> 0f
        }
        fun pair(u: Vec3, v: Vec3, w: Vec3) {
            quad(o, o + v, o + v + u, o + u, tint, finish)
            quad(o + w, o + w + u, o + w + u + v, o + w + v, tint, finish)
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
    private fun wash(a: Vec3, b: Vec3, c: Vec3, d: Vec3, ca: Int, cb: Int, cc: Int, cd: Int,
                     finish: Float = 0f) {
        val i = vertex(a, ca, finish)
        vertex(b, cb, finish)
        vertex(c, cc, finish)
        vertex(d, cd, finish)
        mesh.face(i, i + 1, i + 2)
        mesh.face(i, i + 2, i + 3)
    }

    private fun window(armoury: Boolean, exterior: Boolean, at: (Double, Double, Double) -> Vec3) {
        // The boarding stays solid behind the glass. Three rings of faces make a projecting
        // casing and a 5 cm reveal. Light dies on the jamb behind the partly closed shutter.
        fun ring(r: Double, bottom: Double, top: Double, depth: Double) = arrayOf(
            at(-r, bottom, depth), at(r, bottom, depth), at(r, top, depth), at(-r, top, depth),
        )
        val root = ring(.58, 1.11, 2.32, .006)
        val lip = ring(.56, 1.12, 2.30, .116)
        // The lower reveal tucks under the weathered projecting sill.
        if (exterior) {
            lip[0] = at(-.56, 1.12, .108)
            lip[1] = at(.56, 1.12, .108)
        }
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
        // Cut the lit leaf into narrow lights, leaving the central rail in shadow.
        pane(.233, 1.22, .262, 2.19, .072, 0x301F1B, 0x613620, 0x593424, 0x231917)
        pane(-.34, 1.675, .46, 1.725, .084, 0x171313, 0x201918, 0x201716, 0x171211)
        if (!exterior) return

        // Pinjrakari diamonds span the upper lights of the house. At the signal
        // post the same transom sits behind three deep steel straps.
        pane(-.34, 1.894, .46, 1.934, .082, 0x271B19, 0x513324, 0x744E31, 0x35231D)
        for (i in 0..2) {
            val x = -.324 + i * .25
            if (armoury) {
                for (rising in listOf(true, false)) {
                    val a = if (rising) 1.93 else 2.18
                    val b = if (rising) 2.18 else 1.93
                    val z = if (rising) .083 else .089
                    wash(at(x, a, z), at(x + .036, a, z), at(x + .25, b, z), at(x + .214, b, z),
                        0x382417, 0x6B4329, 0x4D321F, 0x30221C)
                }
            } else {
                pane(x + .09, 1.924, x + .147, 2.18, .089, 0x151B1D, 0x454745, 0x505350, 0x1B201F)
            }
        }
        // Water sheds outwards. A dark underside separates the edge from the wall.
        wash(at(-.67, 1.212, .09), at(.67, 1.212, .09), at(.67, 1.139, .118), at(-.67, 1.139, .118),
            0x704631, 0xB17542, 0xAE8C63, 0x99724A)
        pane(-.67, 1.075, .67, 1.139, .118, 0x281D18, 0x39291F, 0x774C31, 0x805035)
        wash(at(-.67, 1.075, .118), at(.67, 1.075, .118), at(.67, 1.075, .012), at(-.67, 1.075, .012),
            0x36251E, 0x32231D, 0x170F0E, 0x170F0E)

        // Two leaves fold back against the frame. The strap ends catch the western light.
        for (side in listOf(-1.0, 1.0)) {
            val end = side * .67
            wash(at(end, 1.075, .012), at(end, 1.075, .118), at(end, 1.139, .118), at(end, 1.212, .09),
                0x39281B, 0x614531, 0x9D724B, 0x854D2D)
            val l = if (side < 0) -.921 else .58
            val timber = if (armoury) 0x915F39 else 0x656354
            val shadow = if (armoury) 0x3F241B else 0x272C2C
            pane(l, 1.215, l + .341, 2.255, .075, shadow, shadow, shadow, shadow)
            for (i in 0..1) {
                val a = l + i * .162 + .013
                pane(a, 1.23, a + .148, 2.24, .084, tone(timber, .72), timber,
                    tone(timber, if (i == 0) 1.14 else .87), tone(timber, .74))
            }
            for (y in listOf(1.36, 2.04))
                pane(l, y, l + .341, y + .074, .094, 0x131719, 0x1B1918, 0x595951, 0x433F37)
            val edge = if (side < 0) l else l + .341
            wash(at(edge, 1.215, .013), at(edge, 1.215, .075), at(edge, 2.255, .075), at(edge, 2.255, .013),
                shadow, shadow, timber, shadow)
            for (y in listOf(1.215, 2.255)) {
                wash(at(l, y, .012), at(l + .341, y, .012), at(l + .341, y, .075), at(l, y, .075),
                    shadow, shadow, timber, tone(timber, .72))
            }
        }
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
            val stone = if (!hut) h - .14 else if (armoury) .94 else 1.025
            val count = if (lengthHere < 5.0) 1 else 2
            val span = lengthHere / count
            // Pair each jamb with a load-bearing upright. Braces fill the gaps between
            // window bays rather than crossing the backs of the windows.
            val posts = mutableListOf(.073)
            for (k in 0 until count) {
                val x = (k + .5) * span
                posts.add(x - .638)
                posts.add(x + .638)
            }
            posts.add(lengthHere - .073)
            for (side in listOf(-1.0, 1.0)) {
                fun at(u: Double, height: Double, out: Double) = origin + delta * (start + u) +
                    Vec3.UP * height + across * ((thickness / 2 + out) * side)
                fun panel(u: Double, v: Double, w: Double, height: Double, depth: Double, tint: Int, finish: Float) {
                    val a = at(u, v, depth)
                    val b = at(u + w, v, depth)
                    val rise = Vec3.UP * height
                    if (east == (side > 0)) quad(a, b, b + rise, a + rise, tint, finish)
                    else quad(b, a, a + rise, b + rise, tint, finish)
                }
                if (!hut) {
                    // The stone scan carries the joints. Keep the sloping runs segmented
                    // only where the underlying grade changes.
                    panel(0.0, -.03, lengthHere, stone + .03, .012, tone(SLATE, 1.16), .3f)
                    continue
                }
                val centre = if (armoury) 54.0 else 84.0
                val facesNorthOrWest = if (east) s.y < 96.0 else s.x < centre
                val exterior = (side < 0) == facesNorthOrWest
                val course = stone / 4
                val blocks = ceil(lengthHere / .77).toInt()
                for (row in 0..3) {
                    var u = .009
                    for (j in 1..blocks) {
                        val stagger = if (row % 2 == 0) -.21 else .21
                        val next = if (j == blocks) lengthHere else (j + stagger + .14 * noise()) * lengthHere / blocks
                        val stoneTint = if (armoury) 0x978D79 else 0x888781
                        panel(u, row * course + .007, next - u - .009, course - .014, .017 + .006 * noise(),
                            tone(stoneTint, .77 + .09 * row + .19 * noise()), .3f)
                        u = next + .009
                    }
                }
                if (armoury) {
                    panel(.01, stone, lengthHere - .02, h - stone - .03, .01, 0xDAC6A2, .4f)
                    // Dhajji frame. A bevel, a dark arris and the cast shadow read as
                    // separate planes at the entry. The buried rear faces cost no triangles.
                    fun brace(a: Double, b: Double, low: Double, high: Double) {
                        val width = .106
                        val depth = if (a < b) .034 else .044
                        val l = at(a, low, depth)
                        val r = at(b, high, depth)
                        val acrossBrace = delta * width
                        wash(l, l + acrossBrace, r + acrossBrace, r,
                            0x412518, 0x845031, 0x62412F, 0x382317)
                        if (exterior) {
                            val foot = at(a + width + .045, low, .012)
                            val head = at(b + width + .045, high, .012)
                            wash(l + acrossBrace, foot, head, r + acrossBrace,
                                0x572F1A, 0x392518, 0x281E15, 0x6F4127)
                        }
                    }
                    for (j in 0 until posts.lastIndex step 2) {
                        val lo = posts[j] + .045
                        val hi = posts[j + 1] - .151
                        val bays = ceil((hi - lo) / 1.31).toInt()
                        val step = (hi - lo) / bays
                        for (k in 0 until bays) {
                            val a = lo + k * step
                            val b = a + step
                            if (k > 0) panel(a, 1.0, .106, 1.82, .036, CEDAR, .1f)
                            brace(a, b, 1.0, 2.37)
                            brace(b, a, 1.0, 2.37)
                            brace(if (k % 2 == 0) a else b, (a + b) / 2, 2.405, 2.85)
                        }
                    }
                    panel(0.0, 2.324, lengthHere, .107, .057, 0x714126, .2f)
                } else {
                    // Heavy horizontal timbers are keyed into the raised stone plinth.
                    // Stagger the sawn ends and let the upper courses fall into eave shadow.
                    val pitch = (h - stone) / 9
                    for (i in 0..8) {
                        val cut = (.46 + .17 * (i % 2) + .07 * noise()) * lengthHere
                        val y = stone + i * pitch
                        val colour = tone(0x9B7147, .93 + .18 * noise() - .18 * (i / 8.0))
                        panel(.006, y, cut - .014, pitch - .012, .018, colour, .2f)
                        panel(cut + .008, y, lengthHere - cut - .014, pitch - .012, .018,
                            tone(colour, 1.15 + .18 * noise()), .2f)
                    }
                    if (exterior) {
                        panel(0.0, 2.32, lengthHere, .22, .061, 0x594432, .2f)
                        for (u in posts) {
                            for (y in listOf(1.11, 2.57)) panel(u - .072, y, .144, .17, .067, IRON, 0f)
                        }
                    }
                }
                for (k in 0 until count) {
                    val u = (k + .5) * lengthHere / count
                    val direction = if (k == 0) 1.0 else -1.0
                    window(armoury, exterior) { offset, v, depth -> at(u + direction * offset, v, depth) }
                }
            }
            if (hut) {
                for (u in posts) {
                    block(u, stone - .04, .14, h - stone + .04, thickness + .09, HEARTWOOD)
                }
                for (v in listOf(stone - .07, h - .17)) block(lengthHere / 2, v, lengthHere, .14, thickness + .096, CEDAR)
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
                val breadth = s.h / 2 - .052 - .004 * course + .007 * noise()
                val ribs = if (hi - lo < .60 || course < 2) 4 else 5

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
                    val z = s.y + s.h / 2 - .019 + skew * (2 * t - 1)
                    val wear = (if (end) .61 else 1.0) * (.96 + .077 * noise())
                    fun cloth(across: Double, rise: Double, light: Double) {
                        val point = Vec3(s.x + u, base + rise * (top - base), z + across * depth)
                        vertex(point, tone(jute, light * wear * (1 + .068 * noise())), .5f)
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
        // A partly buried timber sill and five dark thrust posts brace the bags.
        // Keep even the bindings inside the authored footprint and below the gun line.
        val front = s.y + s.h
        box(s.x + s.w * .5, -.045, front - .085, s.w - .044, .188, .137, CEDAR)
        for (index in 0..4) {
            val x = s.x + .21 + index * (s.w - .42) * .25 + .093 * noise()
            val height = h - .085 + .055 * noise()
            val width = .165 + .024 * noise()
            box(x, -.042, front - .063, width, height + .042, .118, HEARTWOOD)
            for (y in listOf(.217, height - .16)) {
                box(x, y, front - .064, width + .018, .046, .128, IRON)
            }
            // Snow rests on the cut ends and varies with each post.
            box(x, height - .01, front - .065, width + .014, .042 + .008 * noise(), .122, HOAR)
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
        for (lamp in lamps) yardLight(lamp)
    }

    private fun yardLight(lamp: Vec2) {
        // Each fixture belongs to the existing ground assembly. The feet overlap the
        // grade, and each iron upright follows the taper of the glass under its cap.
        fun at(k: Int, y: Double, radius: Double): Vec3 {
            val a = PI * (k + .5) / 4
            return Vec3(lamp.x + radius * cos(a), y, lamp.y + radius * sin(a))
        }
        fun rim(y0: Double, r0: Double, y1: Double, r1: Double, tint: Int) {
            for (k in 0..7) quad(at(k, y0, r0), at(k, y1, r1), at(k+1, y1, r1),
                at(k+1, y0, r0), tint, .8f)
        }
        rim(-.08, .18, .09, .17, 0x515557)
        rim(.09, .17, .135, .103, 0x5D5850)
        rim(.135, .103, .34, .072, IRON)
        rim(.34, .072, .38, .048, IRON)
        rim(.38, .048, 2.38, .037, 0x4C524C)
        rim(2.38, .037, 2.43, .068, IRON)
        rim(2.43, .068, 2.49, .148, 0x69614F)
        rim(2.49, .148, 2.53, .148, IRON)
        for (k in 0..7) {
            val glow = if (k % 2 == 0) 0xFFE6AA else 0xFFCB78
            wash(at(k, 2.53, .133), at(k+1, 2.53, .133),
                at(k+1, 2.85, .185), at(k, 2.85, .185), glow, glow, 0xBC712C, 0xE4923F)
            beam(at(k, 2.505, .145), at(k, 2.86, .194), .021, IRON)
        }
        rim(2.846, .182, 2.875, .277, 0x342B24)
        rim(2.875, .277, 2.91, .277, 0x5C4B39)
        rim(2.91, .277, 3.048, .055, 0x3E4948)
        rim(3.048, .055, 3.12, .032, IRON)
        box(lamp.x, 3.115, lamp.y, .071, .012, .071, IRON)
    }

    fun signalRoof() {
        val y = 3.0
        // Folded seams sit 18 mm above the deck. No raised rim or parapet across the aim line.
        box(84.0, y - .16, 96.0, 6.0, .16, 6.0, 0x586565)
        for (i in 0..14) {
            val x = 81.2 + .4 * i
            val a = Vec3(x, y + .018, 93.0)
            val b = Vec3(x, y + .018, 99.0)
            for (side in listOf(-1, 1)) {
                val lip = Vec3(side * .018, -.018, 0.0)
                quad(a, b, b + lip, a + lip, if (side == 1) IRON else 0x929993, .6f)
            }
        }
        // Deep cast edge under a folded drip cap. Recess the lamp and leave the last
        // stair tread and both handrails open along the entire east landing.
        box(84.0, 2.57, 99.061, 6.26, .36, .137, 0x79796D)
        box(84.9, 2.57, 92.939, 4.46, .36, .137, 0x79796D)
        box(80.939, 2.57, 96.0, .137, .36, 6.0, 0x79796D)
        box(87.061, 2.57, 95.18, .137, .36, 4.36, 0x79796D)
        for (z in listOf(92.91, 99.09)) box(84.0, 2.93, z, 6.38, .07, .19, IRON)
        box(80.91, 2.93, 96.0, .19, .07, 6.0, IRON)
        box(87.09, 2.93, 95.18, .19, .07, 4.36, IRON)
        for (x in listOf(81.04, 86.96)) for (z in listOf(93.04, 98.96)) {
            box(x, 2.18, z, .345, .68, .345, 0x575851)
            box(x, 2.49, z, .412, .19, .412, 0x45443A)
        }
        for (x in listOf(81.36, 83.67, 84.33, 86.64)) {
            box(x, 2.54, 99.135, .118, .409, .046, 0x454B4C)
        }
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
        // A steep corrugated roof with projecting verges. Both sheets share the same
        // ridge. Bent folds meet on a common line partway down each slope.
        val pitch = 4.62
        val ridge = 6.0
        fun height(run: Double) = ridge - .68 * run
        for (side in listOf(-1, 1)) {
            val far = 96.0 + side * pitch
            val folds = Array(65) { i ->
                val x = 48.85 + 10.30 * i / 64
                val lift = if (i % 2 == 0) 0.0 else .055
                val kink = 2.6 + .20 * sin(i * .22) + .08 * noise()
                arrayOf(
                    Vec3(x, ridge + lift, 96.0),
                    Vec3(x + .016 * noise(), height(kink) + lift + .027 * noise(), 96.0 + side * kink),
                    Vec3(x, height(pitch) + lift + .011 * noise(), far),
                )
            }
            for (i in 0..63) for (row in 0..1) {
                val a = folds[i][row + 1]
                val b = folds[i + 1][row + 1]
                val c = folds[i + 1][row]
                val d = folds[i][row]
                val zinc = when (i / 8) { 1, 5 -> 0x6B7472; 6 -> 0x79635A; else -> 0x58696F }
                val sheet = tone(zinc, 1 + .075 * noise() - row * .04)
                if (side > 0) quad(a, b, c, d, sheet, .6f) else quad(b, a, d, c, sheet, .6f)
            }
            // Corbels between the window heads leave the lintel light unoccluded.
            box(54.0, 2.70, far, 10.38, .217, .144, HEARTWOOD)
            box(54.0, 2.94, 96.0 + side * 3.85, 9.20, .44, .31, CEDAR)
            for (x in listOf(49.55, 51.0, 52.88, 55.63, 57.0, 58.45)) {
                beam(Vec3(x, 2.42, 96.0 + side * 3.98), Vec3(x, 2.80, far), .153, 0x855230)
            }

            // A lip of wind-packed snow tapers to below the folds at every boundary.
            // Vary the downhill reach to leave tongues of exposed metal between the drifts.
            fun drift(x0: Double, width: Double, run: Double, depth: Double, spans: Int) {
                val first = mesh.size
                for (i in 0..spans) {
                    val t = i.toDouble() / spans
                    val belly = sin(t * PI)
                    val start = run + .17 * sin(t * 8.0) + .13 * noise()
                    val reach = depth * (.26 + .69 * belly + .17 * noise())
                    for (j in 0..4) {
                        val u = j * .25
                        val d = (start + reach * u).coerceIn(.10, 4.57)
                        val x = x0 + t * width + .25 * belly * (u - .5)
                        val edge = j == 0 || j == 4 || i == 0 || i == spans
                        val lift = if (edge) -.067 else .092 + .091 * belly * sin(PI * u) + .019 * noise()
                        val colour = if (edge) 0x7E91A3 else if (j == 1) 0xF5F4E7 else 0xCAD9E2
                        vertex(Vec3(x, height(d) + lift, 96.0 + side * d), tone(colour, 1 + .046 * noise()), .7f)
                    }
                    if (i == 0) continue
                    for (j in 0..3) {
                        val a = first + 5 * (i - 1) + j
                        mesh.face(a, a + 1, a + 5)
                        mesh.face(a + 1, a + 6, a + 5)
                    }
                }
            }
            if (side > 0) {
                drift(49.02, 6.6, .35, 2.9, 15)
                drift(54.16, 4.83, 2.62, 1.74, 11)
            } else {
                drift(51.71, 7.07, .31, 3.37, 13)
                drift(49.16, 2.70, 3.21, 1.13, 7)
            }
        }

        for (side in listOf(-1, 1)) {
            val x = 54.0 + 4.5 * side
            fun end(z: Double, h: Double, out: Double) = Vec3(x + side * out, h, 96.0 + z)
            // Weathered gable boards behind a king-post truss and lozenge-cut cedar trim.
            for (i in 0..15) {
                val z = i * .5 - 4.0
                val wood = tone(0x996541, .96 + noise() * .17)
                wash(end(z, 2.99, .0), end(z + .5, 2.99, .0),
                    end(z + .5, height(abs(z + .5)), .0), end(z, height(abs(z)), .0),
                    tone(wood, .69), wood, tone(wood, .58), tone(wood, .43), .1f)
            }
            beam(end(-4.0, 3.16, .085), end(4.0, 3.16, .085), .18, HEARTWOOD)
            beam(end(.0, 3.08, .09), end(.0, 5.92, .09), .205, 0x6B452D)
            for (sign in listOf(-1, 1)) {
                beam(end(.0, 3.23, .074), end(sign * 2.08, 4.51, .074), .146, HEARTWOOD)
                beam(end(.0, 5.91, .095), end(sign * pitch, 2.76, .095), .193, CEDAR)
                beam(end(.0, 5.94, .647), end(sign * pitch, 2.792, .647), .144, HEARTWOOD)
                beam(end(sign * 1.58, 3.22, .071), end(sign * 1.58, 4.79, .071), .115, CEDAR)
            }
            fun carving(w: Double, h: Double, out: Double, colour: Int) {
                wash(end(-w, 4.48, out), end(.0, 4.48 - h, out), end(w, 4.48, out),
                    end(.0, 4.48 + h, out), tone(colour, .72), colour, tone(colour, .82), tone(colour, 1.18))
            }
            carving(.337, .66, .199, 0xB17E49)
            carving(.225, .47, .21, HEARTWOOD)
            carving(.114, .25, .22, 0xA76B3A)
        }
        box(54.0, 5.74, 96.0, 10.49, .19, .24, HEARTWOOD)
        box(54.0, ridge, 96.0, 10.44, .107, .24, IRON)

        // The flue penetrates the roof and rises above the ridge. Leave an open throat
        // under its rain cap, with a pair of iron supports set back from the drip edge.
        val cx = 57.15
        val cz = 97.55
        box(cx, 4.63, cz, .448, 1.58, .501, 0x815D47)
        box(cx, 5.98, cz, .513, .083, .565, 0x56473F)
        box(cx, 6.16, cz, .58, .101, .62, 0x92765B)
        for (dx in listOf(-.19, .19)) box(cx + dx, 6.242, cz, .059, .212, .39, IRON)
        box(cx, 6.446, cz, .712, .068, .734, IRON)
    }
}

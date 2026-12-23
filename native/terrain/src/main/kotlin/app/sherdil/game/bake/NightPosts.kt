package app.sherdil.game.bake

import app.sherdil.actors.rig.Vec3
import app.sherdil.firstnight.ARMOURY_DOOR
import app.sherdil.firstnight.ChowkiId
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
private const val SPLIT_CEDAR = 0xCE9257
private const val HEARTWOOD = 0x513529
private const val HOAR = 0xD0DEEA
private const val IRON = 0x464947
private const val BRASS = 0xBD7F43
private const val SLATE = 0x70695E
private const val STONE_CORE = 0x47403B
private const val COPING = 0x958776
private const val FIELDSTONE_FINISH = .32f
private const val ZINC_FINISH = .82f
private const val STAIR_PLANK = 0x886644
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
    // Chowki's four signal walls own their trim. The roof and stair have separate IDs.
    private val signalWall = if (kind == CoverKind.HUT_WALL && id in 230L..233L) 1f else 0f
    private val random = Random(8021L + id * 907L)
    private fun noise() = random.nextDouble() * 2 - 1
    // Model heights are relative to the visible grade. Use every corner's own Z,
    // including the downhill side of a wall. The rules retain their original terraces.
    // Material selection lives in the existing normalized UV, shared by all
    // vertices of each face. Keep every destructible piece in its original draw.
    private fun vertex(p: Vec3, c: Int, finish: Float = 0f) =
        mesh.vertex(p.x.toFloat(), (p.y + nightLevel(p.z)).toFloat(), p.z.toFloat(), c, finish, signalWall)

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

    private fun prism(o: Vec3, a: Vec3, b: Vec3, c: Vec3, tint: Int, embeddedEnds: Boolean = false) {
        val finish = when (tint) {
            CEDAR, HEARTWOOD -> if (maxOf(abs(a.y), abs(b.y), abs(c.y)) >
                maxOf(abs(a.x), abs(b.x), abs(c.x), abs(a.z), abs(b.z), abs(c.z))) .1f else .2f
            SPLIT_CEDAR -> .2f
            STONE_CORE -> FIELDSTONE_FINISH
            // Snow covers the two low walls beyond the southern incline.
            COPING -> if (o.z > 142.5) .7f else 0f
            HOAR -> .7f
            IRON, BRASS -> .8f
            STAIR_PLANK -> .9f
            else -> 0f
        }
        fun pair(u: Vec3, v: Vec3, w: Vec3) {
            quad(o, o + v, o + v + u, o + u, tint, finish)
            quad(o + w, o + w + u, o + w + u + v, o + w + v, tint, finish)
        }
        if (!embeddedEnds) pair(a, b, c)
        pair(b, c, a)
        pair(c, a, b)
    }

    // X and Z centre, Y at the underside.
    private fun box(x: Double, y: Double, z: Double, w: Double, h: Double, d: Double, c: Int) {
        prism(Vec3(x - w / 2, y, z - d / 2), Vec3.RIGHT * w, Vec3.UP * h, south * d, c)
    }

    private fun beam(a: Vec3, b: Vec3, size: Double, tint: Int, embeddedEnds: Boolean = false) {
        val axis = (b - a).unit()
        val side = (axis cross if (abs(axis.y) > .98) south else Vec3.UP).unit() * size
        val up = axis cross side
        prism(a - (side + up) * .5, side, up, b - a, tint, embeddedEnds)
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
                    box(x, y, z + side, 1.0, .13, .1, HEARTWOOD)
                    if (side < 0 || piece.id != ChowkiId.CACHE)
                        box(x, y + .87, z + side, 1.0, .13, .1, HEARTWOOD)
                    beam(Vec3(x - .4, y + .13, z + side), Vec3(x + .4, y + .87, z + side), .09, CEDAR)
                }
                if (piece.id == ChowkiId.CACHE) {
                    // The upper south rail has pulled away from its western fastening.
                    // The fresh face hangs out over the brace, still seated on the east post.
                    val loose = Vec3(x - .468, y + .455, z + .530)
                    val rail = Vec3(x + .452, y + .840, z + .458) - loose
                    val width = Vec3(-rail.y, rail.x, 0.0).unit() * .147
                    prism(loose, rail, width, (rail cross width).unit() * .056, SPLIT_CEDAR)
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

        // Pinjrakari diamonds span the upper lights of the house.
        if (armoury) {
            pane(-.34, 1.894, .46, 1.934, .082, 0x271B19, 0x513324, 0x744E31, 0x35231D)
            for (i in 0..2) {
                val x = -.324 + i * .25
                for (rising in listOf(true, false)) {
                    val a = if (rising) 1.93 else 2.18
                    val b = if (rising) 2.18 else 1.93
                    val z = if (rising) .083 else .089
                    wash(at(x, a, z), at(x + .036, a, z), at(x + .25, b, z), at(x + .214, b, z),
                        0x382417, 0x6B4329, 0x4D321F, 0x30221C)
                }
            }
        } else {
            // Drop plates stop clear of the centre light. Chamfered edges catch a
            // thin line of amber, while the steel absorbs the spill at each end.
            for ((low, high) in listOf(1.202 to 1.399, 1.894 to 2.186)) {
                val rim = if (low < 1.5) high else low
                wash(at(-.474, low, .103), at(.474, low, .103), at(.474, high, .103), at(-.474, high, .103),
                    0x222625, 0x363732, 0x535046, 0x404035, .8f)
                wash(at(-.474, rim, .103), at(.474, rim, .103), at(.46, rim, .061), at(-.46, rim, .061),
                    0xA4784B, 0xCA9353, 0x60351E, 0x412C20)
                val hinge = if (low < 1.5) low + .034 else high - .076
                for (u in listOf(-.425, .213))
                    pane(u, hinge, u + .212, hinge + .043, .105, 0x191718, 0x3C3C35, 0x787567, 0x595852)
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

    /** Poured panels between the corner stiffeners. Leave the cedar lining on the
     * inside. Every return belongs to this particular wall so the chase camera can
     * open a view without leaving any armour suspended in front of the soldier.
     */
    private fun bunkerWall(length: Double, stone: Double, at: (Double, Double, Double) -> Vec3) {
        fun flat(a: Double, b: Double, low: Double, high: Double, depth: Double,
                 shade: Int, light: Int, finish: Float) {
            wash(at(a, low, depth), at(b, low, depth), at(b, high, depth), at(a, high, depth),
                shade, tone(shade, .94), light, tone(light, .92), finish)
        }
        // Broad cast faces. The top course falls into shade under the eaves.
        val spans = ceil(length / 1.6).toInt()
        for (i in 0 until spans) {
            val left = length * i / spans
            val right = length * (i + 1) / spans
            val value = 1.0 + .09 * noise()
            flat(left + .007, right - .007, stone, 2.43, .032,
                tone(0x998E75, value), tone(0x797966, value), .4f)
        }
        flat(.0, length, 2.40, 2.95, .025, 0x52504A, 0x302D2A, .4f)
        flat(.0, length, 2.325, 2.415, .063, 0x333739, 0x575852, .8f)
        // Wide reinforced piers with chamfered returns at each corner.
        for (side in listOf(-1, 1)) {
            fun atEnd(u: Double, y: Double, d: Double) = at(if (side < 0) u else length - u, y, d)
            fun strip(a: Double, b: Double, low: Double, high: Double, da: Double, db: Double,
                      light: Int, dark: Int) {
                wash(atEnd(a, low, da), atEnd(b, low, db), atEnd(b, high, db), atEnd(a, high, da),
                    tone(light, .59), tone(dark, .64), dark, light, .4f)
            }
            strip(.0, .24, .0, 2.414, .116, .116, 0x999581, 0xBDB394)
            strip(.24, .30, .0, 2.414, .116, .052, 0x807C6B, 0x494943)
            strip(.0, .0, .0, 2.414, .116, .0, 0x827E71, 0x564E41)
            strip(.30, .30, .0, 2.414, .052, .0, 0x4B4842, 0x242321)
            for (y in listOf(.86, 2.07)) {
                wash(atEnd(.0, y, .118), atEnd(.24, y, .118), atEnd(.24, y+.094, .118),
                    atEnd(.0, y+.094, .118), 0x2C2D2B, 0x333330, 0x757565, 0x514B40, .8f)
            }
        }
        // The two long faces have a blind central pier. A faded, split stencil
        // identifies Chowki 7 without an additional texture or a floating label.
        if (length >= 5.0) {
            val x = length / 2
            flat(x - .40, x + .40, 1.25, 2.10, .053, 0x524F43, 0x64664F, .4f)
            fun stroke(a: Double, b: Double, y: Double, top: Double, shift: Double = .0) {
                wash(at(x+a, y, .057), at(x+b, y, .057), at(x+b+shift, top, .057),
                    at(x+a+shift, top, .057), 0xC6B788, 0xD7C79C, 0xECDFBA, 0xDED0A5, .4f)
            }
            for (a in listOf(-.29, -.11)) {
                stroke(a, a+.065, 1.48, 1.86)
                stroke(a, a+.065, 1.86, 1.92, if (a < -.2) .044 else -.044)
                val step = if (a < -.2) .044 else -.044
                stroke(a+step, a+.065+step, 1.42, 1.48, -step)
            }
            stroke(.026, .30, 1.86, 1.92)
            stroke(.053, .135, 1.42, 1.834, .156)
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
            val stone = if (!hut) h - .14 else if (armoury) .94 else 1.025
            // Stop the stone core at the underside of the coping. Its top
            // otherwise competes with the lighter cap as the camera turns.
            val core = if (hut) h else stone
            block(lengthHere / 2, -.15, lengthHere, core + .15, thickness, if (hut) HEARTWOOD else STONE_CORE)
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
                    panel(0.0, -.03, lengthHere, stone + .03, .012, tone(SLATE, 1.16), FIELDSTONE_FINISH)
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
                        val depth = .017 + .006 * noise()
                        val tint = tone(stoneTint, .77 + .09 * row + .19 * noise())
                        val low = row * course + .007
                        if (exterior && !armoury) {
                            // The battered plinth inclines back from the grade. Darken
                            // the joints below each block, keeping the existing stone scan.
                            val high = low + course - .014
                            val front = depth + .092 - .074 * low
                            val back = depth + .092 - .074 * high
                            wash(at(u, low, front), at(next-.009, low, front),
                                at(next-.009, high, back), at(u, high, back),
                                tone(tint, .62), tone(tint, .69), tint, tone(tint, .95), .3f)
                        } else {
                            panel(u, low, next - u - .009, course - .014, depth, tint, .3f)
                        }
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
                } else if (exterior) {
                    bunkerWall(lengthHere, stone, ::at)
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
            } else block(lengthHere / 2, stone, lengthHere, h - stone, thickness + .05, COPING)
            start = end
        }
    }

    private fun door(s: Shape.Box, y: Double, h: Double) {
        val x = s.x + s.w / 2
        val z = s.y + s.h / 2
        // The jambs, worn sill and lintel stay behind. A continuous heartwood
        // core closes the joints and presents a solid edge as the leaf swings.
        val half = s.w / 2 - .020
        val bottom = .042
        val top = h - .51
        box(x, y + bottom, z, half * 2, top - bottom, .046, HEARTWOOD)
        val boards = IntArray(7) { tone(0x824929, .95 + .13 * noise()) }
        for (side in listOf(-1, 1)) {
            fun at(u: Double, v: Double, depth: Double) = Vec3(x + u, y + v, z + side * depth)

            // Raised work with four planed edges. The back is bedded in the
            // previous layer, so only the bevels and face need triangles.
            fun relief(left: Double, right: Double, low: Double, high: Double, bed: Double,
                       depth: Double, bevel: Double, tint: Int, finish: Float, board: Int? = null) {
                val a = at(left, low, bed)
                val b = at(right, low, bed)
                val c = at(right, high, bed)
                val d = at(left, high, bed)
                val e = at(left + bevel, low + bevel, depth)
                val f = at(right - bevel, low + bevel, depth)
                val g = at(right - bevel, high - bevel, depth)
                val k = at(left + bevel, high - bevel, depth)
                val shade = tone(tint, .51)
                val wear = tone(tint, 1.38)
                wash(a, b, f, e, shade, shade, shade, tint, finish)
                // Darkened outer bevels mark the joint at each jamb. The
                // bevels between adjacent boards keep their planed highlights.
                val joint = tone(tint, .27)
                if (board == boards.lastIndex) wash(b, c, g, f, joint, joint, joint, joint, finish)
                else wash(b, c, g, f, shade, shade, tint, shade, finish)
                wash(c, d, k, g, tint, tint, wear, wear, finish)
                if (board == 0) wash(d, a, e, k, joint, joint, joint, joint, finish)
                else wash(d, a, e, k, tint, shade, tint, wear, finish)
                wash(e, f, g, k, tone(tint, .79), tone(tint, .64), tone(tint, .95), tint, finish)
            }
            val pitch = 2 * half / boards.size
            for ((i, tint) in boards.withIndex()) {
                val u = i * pitch - half
                relief(u + .002, u + pitch - .002, bottom, top, .023, .034, .009, tint, .1f, board = i)
            }

            fun stud(u: Double, v: Double, bed: Double, radius: Double) {
                val point = vertex(at(u, v, bed + .008), 0xAE966F, .8f)
                for (i in 0..5) {
                    val a = i * PI / 3
                    vertex(at(u + radius * cos(a), v + radius * sin(a), bed),
                        if (i in 1..2) 0xE6C58D else 0x392F28, .8f)
                }
                for (i in 0..5) mesh.face(point, point + 1 + i, point + 1 + (i + 1) % 6)
            }
            for (v in listOf(.32, 2.18)) {
                relief(-.776, .776, v - .119, v + .119, .023, .044, .014, 0x88502B, .2f)
                relief(-.65, .768, v - .052, v + .052, .044, .053, .007, IRON, .8f)
                for (u in listOf(-.59, -.21, .25, .695)) stud(u, v, .053, .024)
            }

            // An eight-pointed khatamband star, cut from alternating wedges
            // of golden and dark wood. The relief catches the lintel light.
            val centre = vertex(at(.0, 1.32, .043), 0x673A22, .1f)
            for (i in 0..15) {
                val a = i * PI / 8
                val r = if (i % 2 == 0) .425 else .226
                val u = r * cos(a)
                val v = r * sin(a)
                vertex(at(u, 1.32 + v, .023), 0x46271A, .1f)
                vertex(at(.94 * u, 1.32 + .94 * v, if (i % 2 == 0) .055 else .039),
                    if (i % 2 == 0) 0xD79352 else 0x723D22, .1f)
            }
            for (i in 0..15) {
                val a = centre + 1 + 2 * i
                val b = centre + 1 + 2 * ((i + 1) % 16)
                mesh.face(a, b, b + 1)
                mesh.face(b + 1, a + 1, a)
                mesh.face(a + 1, b + 1, centre)
            }
            // The free end stays west on either face. Offset the brass lever
            // from its iron backplate so the grip reads in profile too.
            relief(-.635, -.455, .92, 1.25, .023, .043, .015, IRON, .8f)
            relief(-.602, -.488, 1.027, 1.153, .043, .054, .013, 0xB57631, .8f)
            relief(-.582, -.302, 1.052, 1.128, .054, .064, .012, 0xFFD378, .8f)
            quad(at(-.501, 1.052, .054), at(-.302, 1.052, .054),
                at(-.302, 1.128, .054), at(-.501, 1.128, .054), 0x9B5928, .8f)
            stud(-.545, .971, .043, .016)
        }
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
        val sections = 30
        val base = mesh.size
        val mid = s.y + s.h / 2
        // Closely spaced sections let the weathered ends fall away without
        // losing the high spine along the patrol's crouched crossing.
        for (i in 0..sections) {
            val end = minOf(i, sections - i)
            val centre = i == sections / 2
            val run = when (end) {
                0 -> .0
                1 -> .38 + .09 * noise()
                2 -> .89
                else -> .89 + (s.w / 2 - .89) * (end - 2) / (sections / 2 - 2) +
                    if (centre) .0 else .17 * noise()
            }
            val x = s.x + if (i > sections / 2) s.w - run else run
            val crest = h * when {
                end == 0 -> .135 + .04 * noise()
                end == 1 -> .65 + .06 * noise()
                centre -> 1.0
                else -> .943 + .032 * sin(1.47 * x) + .022 * noise()
            }
            val drift = if (centre) .0 else .045 * sin(.83 * x) + .012 * noise()
            val breadth = if (end == 0) .66 else if (end == 1) .90 else 1.0
            fun flank(side: Int) {
                // Wind scallops alternate between a steep lip and a long
                // apron of dirty snow. Stagger the folds across each section.
                val gust = .77 * sin(1.62 * x + side * 1.15) + .23 * noise()
                val toe = .47 + .047 * noise()
                val shoulder = .286 + .096 * gust + .021 * noise()
                fun fold(radius: Double, height: Double, colour: Int) {
                    val sweep = if (end == 0) .0 else .08 * noise()
                    vertex(Vec3(x + sweep, y + height, mid + side * radius * breadth), colour)
                }
                fun ground() = fold(.578 + .021 * noise(), -.09, tone(0x514637, 1 + .16 * noise()))
                fun earth() = fold(toe, crest * (.22 + .115 * noise()),
                    tone(if (noise() > .46) 0xA29D89 else 0x776753, 1 + .19 * noise()))
                fun snow() = fold(shoulder, crest * (.765 + .126 * gust + .045 * noise()),
                    tone(if (side < 0) 0xACB9C1 else 0xC5CFD1, .99 + .09 * noise()))
                if (side < 0) {
                    ground()
                    earth()
                    snow()
                } else {
                    snow()
                    earth()
                    ground()
                }
            }
            flank(-1)
            vertex(Vec3(x, y + crest, mid + drift), tone(0xE5E8E4, .97 + .06 * noise()))
            flank(1)
            if (i == 0) continue
            for (j in 0..5) {
                val a = base + (i - 1) * 7 + j
                if (noise() > 0) {
                    mesh.face(a, a + 1, a + 7)
                    mesh.face(a + 1, a + 8, a + 7)
                } else {
                    mesh.face(a, a + 1, a + 8)
                    mesh.face(a, a + 8, a + 7)
                }
            }
        }
        for (i in 1..5) {
            mesh.face(base, base + i + 1, base + i)
            val end = base + 7 * sections
            mesh.face(end, end + i, end + i + 1)
        }

        // Spalled clumps of crust collect at the foot of the drift. Each has
        // a pitched, broken crest and a buried five-sided skirt.
        fun clump(u: Double, side: Int, size: Double) {
            val first = mesh.size
            val half = size * (.86 + .16 * noise())
            fun chip(dx: Double, out: Double, rise: Double, tint: Int) {
                vertex(Vec3(s.x + u + dx * half, y + rise, mid + side * out), tint)
            }
            chip(-1.0, .50, -.035, 0x695748)
            chip(-.52, .59, -.046, 0x797063)
            chip(.62, .58, -.038, 0x978A79)
            chip(1.0, .46, -.06, 0x756857)
            chip(-.11, .28, -.08, 0x998D7D)
            chip(-.34, .48, size * (.90 + .18 * noise()), 0xAFBFC9)
            chip(.34, .526, size * (.82 + .21 * noise()), 0xD8DFDF)
            for (i in 0..4) mesh.face(first + i, first + (i + 1) % 5, first + if (i in 1..3) 6 else 5)
            mesh.face(first + 1, first + 6, first + 5)
            mesh.face(first + 4, first + 5, first + 6)
        }
        for (i in 0..4) {
            val u = s.w * (.08 + .21 * i) + .75 * noise()
            val side = if (i % 2 == 0) 1 else -1
            clump(u, side, .38 + .08 * noise())
            clump(u - .42, side, .23 + .08 * noise())
            if (i == 4) clump(u + .47, side, .19)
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
        val radius = w * .5
        val sides = 16
        val outward = Array(sides) { i ->
            val a = 2 * PI * i / sides
            Vec3(cos(a), .0, sin(a))
        }

        // Fold the zinc sheet between the hoops. Shared vertices keep each pressed
        // ridge continuous, including the weathering down the overlapping panels.
        val wear = DoubleArray(sides) { .98 + .09 * noise() }
        fun ring(level: Double, r: Double, tint: Int, finish: Float = .8f, stride: Int = 1): Int {
            val start = mesh.size
            for (i in outward.indices step stride) {
                val p = base + outward[i] * r + Vec3.UP * level
                vertex(p, tone(tint, wear[i] + .04 * noise()), finish)
            }
            return start
        }
        fun join(low: Int, high: Int, count: Int = sides) {
            for (i in 0 until count) {
                val j = (i + 1) % count
                mesh.face(low + i, high + i, high + j)
                mesh.face(low + i, high + j, low + j)
            }
        }
        val floor = ring(.365, radius - .02, 0x292723)
        for (i in 1 until sides - 1) mesh.face(floor, floor + i, floor + i + 1)
        join(floor, ring(.50, radius - .02, 0x79533D))
        var edge = ring(.50, radius - .02, 0x87928A, ZINC_FINISH)
        for (i in 1..7) {
            val fold = if (i % 2 == 0) ring(.50 + .17 * i, radius - .065, 0xAFB6AC, ZINC_FINISH)
                else ring(.50 + .17 * i, radius - .115, 0x687573, ZINC_FINISH)
            join(edge, fold)
            edge = fold
        }
        val lip = ring(1.745, radius, 0x292E2D, ZINC_FINISH)
        join(edge, lip)
        join(lip, ring(1.825, radius, 0x665349, ZINC_FINISH))

        // Pitched cover with a rolled edge and an overlapping inspection lid.
        val eave = ring(1.825, radius, 0x89928F, ZINC_FINISH)
        val apex = vertex(base + Vec3.UP * (h - .09), 0xC6C6AF, ZINC_FINISH)
        for (i in outward.indices) mesh.face(apex, eave + (i + 1) % sides, eave + i)
        val neck = ring(h - .195, .35, IRON, stride = 2)
        val lid = ring(h, .38, 0x918570, stride = 2)
        join(neck, lid, sides / 2)
        for (i in 1 until sides / 2 - 1) mesh.face(lid, lid + i + 1, lid + i)

        // The straps seat in both hoops. The feet flare out onto cut stone,
        // with the top and bottom end faces inside the vessel and the soil.
        for (i in 1 until sides step 4) {
            val strip = (outward[i] cross Vec3.UP) * .071
            val seat = base + outward[i] * (radius - .076) + Vec3.UP * .43
            prism(seat - strip * .5, strip, outward[i] * .024, Vec3.UP * 1.34, IRON, embeddedEnds = true)
        }
        for (east in listOf(-.77, .77)) for (south in listOf(-.77, .77)) {
            fun corner(i: Int, half: Double, level: Double) = base + Vec3(
                east + if (i == 1 || i == 2) half else -half, level, south + if (i < 2) -half else half,
            )
            for (i in 0..3) {
                val j = (i + 1) % 4
                val a = corner(i, .146, .15)
                val b = corner(j, .146, .15)
                quad(corner(i, .21, -.10), a, b, corner(j, .21, -.10), SLATE, .3f)
                quad(a, corner(i, .113, .405), corner(j, .113, .405), b, IRON, .8f)
            }
        }

        // Buried service line and a short stopcock on the cache side.
        val pipe = base + south * 1.24
        val valve = pipe + Vec3.UP * .185
        beam(pipe - Vec3.UP * .08, pipe + Vec3.UP * .41, .107, IRON, embeddedEnds = true)
        beam(valve, valve + south * .19, .055, IRON, embeddedEnds = true)
        box(x, y + .15, z + 1.43, .269, .07, .075, BRASS)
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

    /** Broken courses of local slate. The small stones bed into wet soil, leaving
     * the authored zero-step path and both clear openings unchanged. */
    private fun paving() {
        fun flag(x: Double, z: Double, rx: Double, rz: Double, fitted: Boolean = false) {
            val h = if (fitted) .012 + .004 * noise() else .019 + .007 * noise()
            val finish = if (fitted) .28f else .3f
            val rock = if (fitted) {
                if (noise() > .0) 0x898681 else 0x686D70
            } else if (noise() > .0) 0x958D81 else 0x767978
            val shade = tone(rock, 1.04 + .18 * noise())
            val points = Array(8) { i ->
                if (fitted) {
                    // Two chipped points per corner, in perimeter order.
                    val cut = .696 + .182 * noise()
                    val rim = .975 + .021 * noise()
                    val side = i % 4 == 0 || i % 4 == 3
                    val dx = if (side) rim else cut
                    val dz = if (side) cut else rim
                    Vec3(if (i in 2..5) -rx * dx else rx * dx, .0, if (i >= 4) -rz * dz else rz * dz)
                } else {
                    val t = PI * (.125 + i * .25) + .125 * noise()
                    val weight = .93 + .064 * noise()
                    Vec3(rx * cos(t) * weight, .0, rz * sin(t) * weight)
                }
            }
            val base = Vec3(x, -.012, z)
            val a = mesh.size
            // The buried edge is shared by the two adjoining chamfers.
            for (pt in points) vertex(base + pt, 0x221D19, finish)
            for (pt in points) {
                val crown = if (fitted) .953 + .012 * noise() else .85 + .067 * noise()
                vertex(Vec3(x, h, z) + pt * crown, tone(shade, 1.0 - pt.x * .37 + .09 * noise()), finish)
            }
            for (i in points.indices) {
                val j = (i + 1) % points.size
                mesh.face(a + i, a + i + 8, a + j + 8)
                mesh.face(a + j + 8, a + j, a + i)
                if (i in 1..6) mesh.face(a + 8, a + j + 8, a + i + 8)
            }
        }
        fun turn(x: Double, sign: Double, fitted: Boolean) {
            for (i in 0..8) {
                val centre = x + sign * (.50 * i + .016 * noise())
                val bend = 90.55 + .085 * sin(i * 1.03 + sign)
                val z = when {
                    !fitted -> bend
                    i < 2 -> 90.565
                    else -> maxOf(90.50, bend)
                }
                // Occasional whole slabs across the path, then dispersed remnants.
                if (i % 4 == 1) flag(centre, z, .238, .494, fitted)
                else {
                    val split = .12 * noise()
                    if (i != 6) flag(centre, z - .25 + split / 2, .233, .245 + split / 2, fitted)
                    if (i != 8) flag(centre, z + .25 + split / 2, .238, .245 - split / 2, fitted)
                }
            }
        }
        // The armoury retains its two short rows of rounded stones.
        val depth = (92.0 - .25 - 91.05) / 2
        for (i in 0..1) {
            val z = 92.0 - .25 - depth * (i + .5)
            val split = .13 * noise()
            flag(54.30 - .28 + split / 2, z, .276 + split / 2, depth * .49)
            flag(54.30 + .28 + split / 2, z, .276 - split / 2, depth * .49)
        }
        turn(54.30, 1.0, false)

        // One dressed landing below the signal sill, then stagger the joints.
        // Each slab is inset 4 mm from its course and chamfered into the soil.
        fun course(low: Double, high: Double, vararg cuts: Double) {
            for (i in 1 until cuts.size) {
                val left = cuts[i - 1]
                val right = cuts[i]
                flag(81.95 + (left + right) / 2, 93.0 + (low + high) / 2,
                    (right - left) / 2 - .004, (high - low) / 2 - .004, true)
            }
        }
        course(-.54, -.24, -.58, .58)
        course(-.96, -.54, -.56, -.091, .59)
        course(-1.35, -.96, -.59, -.22, .23, .55)
        course(-1.91, -1.35, -.54, .113, .579)
        turn(81.95, -1.0, true)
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
            box(x, y + .25 * i - .07, 98.05, .18, .07, 1.14, STAIR_PLANK)
        }
        for (z in listOf(97.49, 98.61)) {
            beam(Vec3(88.21, y, z), Vec3(87.0, y + 3.0, z), .116, HEARTWOOD)
            beam(Vec3(88.21, y + .79, z), Vec3(87.0, y + 3.79, z), .057, IRON)
            for (end in listOf(0, 1)) box(88.2 - end * 1.2, y + end * 3, z, .054, .80, .054, IRON)
        }
        for (lamp in lamps) yardLight(lamp)
        paving()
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

    /** Mitred edge of the signal slab. Free ends return into the wall at the door and stair. */
    private fun bunkerEdge(
        origin: Vec3, along: Vec3, out: Vec3, length: Double,
        mitreLeft: Boolean, mitreRight: Boolean, vararg ties: Double,
    ) {
        fun at(u: Double, d: Double, y: Double) = origin + along * u + out * d + Vec3.UP * y
        // Lower angle, cast core in shadow, projecting steel drip edge and a bevel
        // flush with the walking surface. Keep the ledges below the sight line.
        val depth = doubleArrayOf(.0, .14, .222, .222, .169, .169, .285, .285, .234, .0)
        val height = doubleArrayOf(2.412, 2.412, 2.485, 2.56, 2.56, 2.843, 2.874, 2.963, 3.0, 3.0)
        val colours = intArrayOf(0x272729, 0x393C3A, 0x515148, 0x9A7652, 0xBBB7A5,
            0x747A75, 0x393937, 0x565D5B, 0xA1A19A, 0x535955)
        fun profile(u: Double, mitre: Double) = Array(depth.size) { i ->
            at(u + mitre * depth[i], depth[i], height[i])
        }
        val a = profile(.0, if (mitreLeft) -1.0 else .0)
        val b = profile(length, if (mitreRight) 1.0 else .0)
        for (i in 0 until a.lastIndex) {
            val low = colours[i]
            val high = colours[i + 1]
            wash(a[i], b[i], b[i + 1], a[i + 1], low, tone(low, .88), high, tone(high, .91),
                if (i == 4) .4f else .8f)
        }
        fun close(p: Array<Vec3>) {
            quad(p[0], p[1], p[2], p[4], IRON, .8f)
            val tip = vertex(p[2], IRON, .8f)
            vertex(p[3], IRON, .8f)
            vertex(p[4], IRON, .8f)
            mesh.face(tip, tip + 1, tip + 2)
            quad(p[0], p[4], p[5], p[9], 0x917E6D, .4f)
            quad(p[5], p[6], p[7], p[8], IRON, .8f)
            val top = vertex(p[5], IRON, .8f)
            vertex(p[8], IRON, .8f)
            vertex(p[9], IRON, .8f)
            mesh.face(top, top + 1, top + 2)
        }
        if (!mitreLeft) close(a)
        if (!mitreRight) close(b)
        // Riveted web straps sit between the two flanges, bedded into the concrete.
        for (u in ties) {
            fun strap(offset: Double, d: Double, h: Double) = at(u + offset, d, h)
            for (sign in listOf(-1, 1)) {
                val rim = sign * .083
                val toe = sign * .118
                quad(strap(toe, .164, 2.555), strap(rim, .207, 2.555),
                    strap(rim, .207, 2.86), strap(toe, .164, 2.86), 0x64635A, .8f)
            }
            quad(strap(-.083, .207, 2.555), strap(.083, .207, 2.555),
                strap(.083, .207, 2.86), strap(-.083, .207, 2.86), IRON, .8f)
            for (h in listOf(2.625, 2.784)) {
                wash(strap(-.033, .207, h - .031), strap(.033, .207, h - .031),
                    strap(.033, .223, h + .031), strap(-.033, .223, h + .031),
                    0x493F38, 0x736356, 0xB1A384, 0x989895, .8f)
            }
        }
    }

    /** Wind rolls snow over the lip. Both ends and both long edges bury inside the slab. */
    private fun bunkerCornice(origin: Vec3, along: Vec3, out: Vec3, width: Double, segments: Int) {
        val first = mesh.size
        for (i in 0..segments) {
            val t = i.toDouble() / segments
            val wind = sin(PI * t) * (.85 + .14 * sin(16 * t) - .15 * cos(29 * t))
            val end = i == 0 || i == segments
            fun point(d: Double, h: Double, c: Int) {
                val offset = if (end) d * .39 else d
                val y = if (end) h - .042 else h
                vertex(origin + along * (width * t) + out * offset + Vec3.UP * y, c, .7f)
            }
            point(.026, 2.977, 0xA6BBD2)
            point(.152, 3.005 + .011 * wind, 0xF4F2EB)
            point(.272 + .03 * wind, 2.98 + .017 * wind, HOAR)
            point(.279 + .065 * wind, 2.958 - .175 * wind, 0xBDC8D6)
            point(.129, 2.931 - .187 * wind, 0x75818D)
            if (i == 0) continue
            for (j in 0..3) {
                val a = first + (i - 1) * 5 + j
                mesh.face(a, a + 1, a + 5)
                mesh.face(a + 1, a + 6, a + 5)
            }
        }
    }

    private fun bunkerVisor(origin: Vec3, along: Vec3, out: Vec3, snowy: Boolean) {
        fun at(u: Double, d: Double, h: Double) = origin + along * u + out * d + Vec3.UP * h
        fun cheek(sign: Double) = arrayOf(
            at(sign, .072, 2.518), at(sign * .93, .53, 2.376),
            at(sign * .93, .53, 2.302), at(sign, .072, 2.367),
        )
        val left = cheek(-1.0)
        val right = cheek(1.0)
        for (edge in listOf(left, right)) quad(edge[0], edge[1], edge[2], edge[3], IRON, .8f)
        quad(left[0], right[0], right[1], left[1], 0x757974, .6f)
        quad(left[1], right[1], right[2], left[2], 0x424645, .8f)
        quad(left[2], right[2], right[3], left[3], 0x2C2B29, .8f)
        if (!snowy) return
        val first = mesh.size
        for (i in 0..8) {
            val u = (i - 4) * .22
            val taper = sin(i * PI / 8)
            val lift = if (i == 0 || i == 8) -.015 else .019 * cos(3.6 * i) + .074 * taper
            vertex(at(u, .193, 2.442), 0x6F7D87, .7f)
            vertex(at(u, .292, 2.438 + lift), HOAR, .7f)
            vertex(at(u, .457 + .028 * sin(i * 3.9), 2.355 + lift), 0xECEFEF, .7f)
            vertex(at(u, .512, 2.341), 0x939DA4, .7f)
            if (i == 0) continue
            for (j in 0..2) {
                val a = first + (i - 1) * 4 + j
                mesh.face(a, a + 1, a + 4)
                mesh.face(a + 1, a + 5, a + 4)
            }
        }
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
        val east = Vec3.RIGHT
        fun base(x: Double, z: Double) = Vec3(x, 0.0, z)
        bunkerEdge(base(81.0, 99.0), east, south, 6.0, true, true, .38, 2.71, 3.29, 5.62)
        bunkerEdge(base(81.0, 93.0), south, -east, 6.0, true, true, .46, 2.85, 5.47)
        bunkerEdge(base(87.0, 93.0), south, east, 4.35, true, false, .45, 3.92)
        bunkerEdge(base(87.0, 98.74), south, east, .26, false, true)
        bunkerEdge(base(81.0, 93.0), east, -south, .28, true, false)
        bunkerEdge(base(82.62, 93.0), east, -south, 4.38, false, true, .49, 3.91)
        // Haunched corner bearings. The low, narrow feet remain against the end posts.
        for (x in listOf(81.04, 86.96)) for (z in listOf(93.04, 98.96)) {
            fun seat(r: Double, h: Double) = arrayOf(Vec3(x-r, h, z-r), Vec3(x+r, h, z-r),
                Vec3(x+r, h, z+r), Vec3(x-r, h, z+r))
            val foot = seat(.159, 2.128)
            val neck = seat(.159, 2.257)
            val crown = seat(.24, 2.42)
            val plate = seat(.24, 2.512)
            quad(foot[0], foot[1], foot[2], foot[3], IRON, .8f)
            for (i in 0..3) {
                val j = (i + 1) % 4
                quad(foot[i], foot[j], neck[j], neck[i], 0x564B3E, .8f)
                quad(neck[i], neck[j], crown[j], crown[i], 0xA29A86, .4f)
                quad(crown[i], crown[j], plate[j], plate[i], IRON, .8f)
            }
        }
        for (x in listOf(82.5, 85.5)) bunkerVisor(base(x, 99.0), east, south, true)
        for (z in listOf(94.425, 97.275)) bunkerVisor(base(81.0, z), south, -east, false)
        bunkerVisor(base(87.0, 95.2), south, east, false)
        bunkerVisor(base(84.65, 93.0), east, -south, false)
        bunkerCornice(base(81.09, 99.0), east, south, 3.61, 10)
        bunkerCornice(base(85.07, 99.0), east, south, 1.74, 6)
        bunkerCornice(base(81.0, 93.49), south, -east, 4.25, 7)
        box(81.95, 2.931, 92.88, 1.34, .069, .24, IRON)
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
        signalBasket(Vec3(84.0, y, 95.0))
    }

    /** Cold brazier at the mission mark. The rolled rim and folded uprights
     * frame the split fuel, leaving gaps through which the deck is visible. */
    private fun signalBasket(centre: Vec3) {
        val ash = centre + Vec3.UP * .178
        for (i in 0..9) {
            val angle = i * PI / 5
            val arm = Vec3(cos(angle), 0.0, sin(angle))
            val next = Vec3(cos(angle + PI / 5), 0.0, sin(angle + PI / 5))
            val across = Vec3(-arm.z, 0.0, arm.x)
            fun rim(rad: Double, h: Double) = centre + arm * rad + Vec3.UP * h
            fun band(low: Double, r0: Double, high: Double, r1: Double, colour: Int) {
                quad(rim(r0, low), rim(r0, low) + (next - arm) * r0,
                    rim(r1, high) + (next - arm) * r1, rim(r1, high), colour, .8f)
            }
            band(-.003, .271, .184, .345, 0x342923)
            val cap = vertex(ash, 0x191513, .8f)
            vertex(ash + arm * .344, 0x2B221C, .8f)
            vertex(ash + next * .344, 0x2B221C, .8f)
            mesh.face(cap, cap + 2, cap + 1)
            val base = rim(.338, .153)
            val top = rim(.450, .514)
            // Angle iron catches light from the side as well as head-on.
            for (edge in listOf(across * .048, arm * -.034)) {
                quad(base, base + edge, top + edge, top, IRON, .8f)
            }
            band(.484, .449, .554, .464, 0x674535)
            band(.554, .464, .559, .425, 0x96836C)
        }
        for (sign in listOf(-1, 1)) {
            val base = ash + Vec3.UP * .052 + south * (.107 * sign)
            beam(base - Vec3.RIGHT * .251, base + Vec3.RIGHT * .264, .105, HEARTWOOD)
            val top = ash + Vec3.UP * .153 + Vec3.RIGHT * (.093 * sign)
            val split = south * .26 + Vec3.RIGHT * (.051 * sign)
            beam(top - split, top + split, .101, CEDAR)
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
                // Both end faces are wholly inside the wall and fascia. Reuse
                // those triangles for the vents instead of drawing hidden caps.
                beam(Vec3(x, 2.42, 96.0 + side * 3.93), Vec3(x, 2.80, far), .153, 0x855230,
                    embeddedEnds = true)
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
            // Pinjrakari attic lights between the king-post braces and bargeboards.
            // Four amber openings read through a dark timber lattice at yard distance.
            for (sign in listOf(-1, 1)) {
                fun at(u: Double, h: Double, d: Double) = end(sign * (2.31 + u), 3.62 + h, d)
                fun panel(w: Double, h: Double, d: Double, base: Int, top: Int) {
                    wash(at(-w, -h, d), at(w, -h, d), at(w, h, d), at(-w, h, d),
                        base, base, top, top, .2f)
                }
                panel(.57, .33, .019, 0xAE7843, 0x6D472D)
                panel(.51, .275, .032, 0x432819, 0x281D1A)
                for (i in 0..3) {
                    val u = (i - 1.5) * .245
                    wash(at(u-.104, .0, .046), at(u, -.222, .046), at(u+.104, .0, .046),
                        at(u, .222, .046), 0xA95A27, 0xF5AB52, 0xD6823A, 0x7B421E)
                }
                wash(at(-.57, -.29, .019), at(.57, -.29, .019), at(.57, -.34, .091),
                    at(-.57, -.34, .091), 0x996838, 0x735334, 0xB17D47, 0xD09555, .2f)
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

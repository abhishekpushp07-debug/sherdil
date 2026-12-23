package app.sherdil.game.bake

import app.sherdil.game.terrain.HeightField
import app.sherdil.game.terrain.TerrainPoint
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import java.util.Random
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** The rules keep their stepped grid. The visible slope passes through each tread's centre. */
internal data class NightLandscape(val ground: HeightField, val land: Geometry, val forest: List<Geometry>)

internal fun nightLevel(z: Double): Double = ((142.5 - z) / 6.0).coerceIn(0.0, 4.0)

internal fun nightLandscape(world: World): NightLandscape {
    require(world.size.w == 160.0 && world.size.h == 220.0)
    val ground = HeightField(81, 111, 2.0) { x, z -> world.terrain.height(Vec2(x, z)) }

    // Extend 64 m beyond the map. Relief starts after an 8 m clear orbit for the camera.
    val apron = HeightField(145, 175, 2.0) { x, z -> relief(x - 64, z - 64) }
    fun root(x: Float, z: Float): Float {
        val slope = apron.floor(x + 64.0, z + 64.0)!!
        return (nightLevel(z.toDouble()) + slope.up).toFloat()
    }

    val shade = ForestShade()
    val forest = mutableListOf<Geometry>()
    val live = Geometry(layer = 255)
    for (cover in world.cover) if (cover.kind == CoverKind.TREE) {
        val tree = cover.shape as Shape.Circle
        deodar(tree.x.toInt(), tree.y.toInt(), true, live, ::root)
    }
    if (live.size > 0) forest.add(live)

    // All other trunks stay beyond the playable rectangle. Keep a gap behind the signal hut
    // and leave the western saddle and both southern entry bearings open.
    fun grove(vararg sites: Int) {
        val batch = Geometry(layer = 255)
        for (i in sites.indices step 2) {
            deodar(sites[i], sites[i + 1], false, batch, ::root)
            shade.mark(sites[i].toFloat(), sites[i + 1].toFloat())
        }
        forest.add(batch)
    }
    grove(
        9, -12, 14, -18, 21, -11, 33, -14, 38, -12, 42, -20, 51, -16, 56, -12,
        104, -12, 113, -16, 119, -12, 122, -18, 135, -14, 143, -11, 148, -16,
    )
    grove(
        -15, 19, -11, 28, -12, 35, -18, 52, -11, 59, -15, 65, -13, 80, -10, 86,
        -11, 144, -19, 148, -15, 153, -12, 166, -18, 170, -13, 190, -12, 197,
    )
    grove(
        172, 28, 176, 34, 172, 42, 180, 56, 174, 60, 171, 76, 174, 81, 178, 96,
        171, 103, 174, 109, 177, 116, 172, 146, 174, 151, 171, 197, 179, 202,
    )
    grove(
        12, 235, 22, 232, 27, 239, 37, 233, 51, 232, 55, 237, 61, 231,
        103, 236, 108, 231, 120, 232, 127, 238, 136, 233, 149, 237,
    )
    forest += treeBelts(::root, shade)

    // Shared rows at both ends of the incline keep the face planes exact. The intermediate
    // rows are the authored levels, with no vertical faces or colour seams between them.
    val cuts = sortedSetOf<Double>()
    for (z in -64..284 step 2) cuts.add(z.toDouble())
    for (step in 0..8) cuts.add(118.5 + 3 * step)
    val land = Geometry(layer = 155)
    for (z in cuts) {
        val first = land.size
        for (x in -64..224 step 2) {
            val slope = apron.floor(x + 64.0, z + 64.0)!!
            land.vertex(x.toFloat(), (nightLevel(z) + slope.up).toFloat(), z.toFloat(),
                shade.apply(x, z, diffuse(x.toDouble(), z, slope.normal)))
        }
        if (first > 0) for (col in 0 until apron.columns - 1) {
            val sw = first + col
            val nw = sw - apron.columns
            land.face(nw, sw, nw + 1)
            land.face(sw + 1, nw + 1, sw)
        }
    }

    return NightLandscape(ground, land, forest)
}

/** The live canopy map stops at the playable edge. Bake soft contacts into
 * the existing green light channel on the outer two-metre apron grid. */
private class ForestShade {
    private val cover = Array(175) { FloatArray(145) }

    fun mark(x: Float, z: Float) {
        if (z <= 130f) return
        val col = ((x + 64f) * .5f).roundToInt()
        val row = ((z + 64f) * .5f).roundToInt()
        for (j in row - 2..row + 2) for (i in col - 2..col + 2) {
            val dx = 2 * i - 64 - x
            val dz = 2 * j - 64 - z
            val weight = maxOf(0f, 1f - .06f * (dx * dx + dz * dz))
            cover[j][i] = maxOf(cover[j][i], weight * weight)
        }
    }

    fun apply(x: Int, z: Double, rgb: Int): Int {
        if (z <= 126 || (x in -6..166 && z <= 226)) return rgb
        val shade = cover[((z + 64) * .5).roundToInt()][(x + 64) / 2]
        val light = (((rgb ushr 8) and 255) * (1f - .74f * shade)).roundToInt()
        return (rgb and 0xff00ff) or (light shl 8)
    }
}

private fun smooth(t: Double): Double {
    val u = t.coerceIn(0.0, 1.0)
    return u * u * (3.0 - 2.0 * u)
}

private fun drainage(north: Double) = 84 - .14 * north + 3 * sin(.092 * north)

/** Overlapping moraine tongues on the two banks. Oblique axes keep the nearer toes
 * staggered against the higher, broken back of the ridge. Each blends into the apron. */
private fun moraine(x: Double, north: Double): Double {
    if (north <= 0.0) return 0.0
    fun spur(cx: Double, along: Double, width: Double, depth: Double, skew: Double): Double {
        val dz = north - along
        val dx = x - cx - skew * dz
        val d = hypot(dx / width, dz / depth)
        return smooth(1.0 - d)
    }
    val toes = 6.4 * spur(56.0, 14.0, 20.0, 13.0, -.68) +
        4.2 * spur(31.0, 11.0, 17.0, 12.0, .35) +
        8.6 * spur(108.0, 18.0, 23.0, 17.0, .52) +
        4.5 * spur(132.0, 10.0, 19.0, 11.0, -.64)
    val ridge = 11.8 * spur(60.0, 32.0, 24.0, 19.0, -.53) +
        9.4 * spur(114.0, 32.0, 26.0, 22.0, .74)
    val ribs = .13 * sin(.42 * x + .32 * north) + .07 * cos(.72 * x - .19 * north)
    return (toes + ridge) * (1 + ribs) * smooth(north / 6) *
        smooth((abs(x - drainage(north)) - 5) / 10)
}

private fun relief(x: Double, z: Double): Double {
    val d = hypot(x - x.coerceIn(-8.0, 168.0), z - z.coerceIn(-8.0, 228.0))
    if (d == 0.0) return 0.0
    // A long oblique drainage cut divides the northern slopes. Ribs run down into it
    // from either side, widening where they meet the valley floor.
    val north = maxOf(0.0, -z - 8)
    val shoulder = (.012 * abs(x - drainage(north))).coerceAtMost(1.0)
    val pass = .054 + .76 * shoulder
    val flank = .46 + .14 * sin(.056 * (x + z)) + .085 * cos(.101 * z - .04 * x)
    val rib = x + .53 * z + 4 * sin(.09 * z + .05 * x)
    val fold = .085 * sin(rib * .17) + .042 * sin(rib * .51 + .06 * z) +
        .026 * cos(x * .85 + z * .24)
    val rise = (flank + (pass - flank) * smooth(north / 14) + fold) * d * d / (d + 5) +
        moraine(x, north)
    // The outer skirt drops beneath the independent mountain mesh.
    return rise - (rise + 16) * smooth((d - 43) / 13)
}

private fun diffuse(x: Double, z: Double, n: TerrainPoint): Int {
    val light = .60 + .78 * maxOf(0.0, -.88 * n.east + .43 * n.up - .20 * n.south)
    val fleck = 9 * sin(x * .21 + cos(z * .35)) + 6 * cos(z * .52 + .16 * x)
    // Old snow below the west spur breaks into two unequal bars. A shallow
    // runnel of wet till shows through where the smaller bar thaws first.
    var drift = 0.0
    var damp = 0.0
    if (x in 16.0..56.0 && z in -22.0..76.0) {
        val reach = smooth((z + 22) / 14) * smooth((76 - z) / 20)
        val axis = 37.3 + 4 * sin(.156 * z + .63) + 1.18 * cos(.294 * z - .7)
        val u = x - axis + .88 * sin(.33 * x + .44 * z) + .72 * cos(.65 * x - .19 * z)
        val fork = smooth((z - 32) / 17)
        val tongue = smooth((5.7 + 1.3 * sin(.39 * z) - 1.6 * fork - abs(u + 6.4 * fork)) / 3)
        val bar = smooth((4.5 + .91 * cos(.33 * z) - abs(u - 4.9 * fork)) / 2.7)
        drift = reach * maxOf(tongue, bar * fork * smooth((69 - z) / 14))
        damp = reach * smooth((9 + 3 * fork - abs(u + .9)) / 4) * (1 - drift)
    }
    if (z < -8) {
        // The ground material reads brightness from green and frost from blue minus red.
        // Snow lodges in the shaded gullies while the rough, exposed faces stay dark.
        val north = -z - 8
        val cut = 1 - smooth((abs(x - drainage(north)) - 4) / 9)
        val flutes = .27 * sin(.37 * x + .21 * z) + .18 * sin(.19 * x - .49 * z)
        val snow = maxOf(drift, smooth(north / 10) * smooth(.12 + cut + .43 * n.east + .39 * n.up + flutes))
        val gravel = (90 + fleck - 24 * damp) * light
        val red = (gravel - 14 * snow).roundToInt().coerceIn(0, 255)
        val green = (gravel - 11 + 66 * snow).roundToInt().coerceIn(0, 255)
        val blue = (gravel - 34 + 118 * snow).roundToInt().coerceIn(0, 255)
        return (red shl 16) or (green shl 8) or blue
    }
    val snowline = 114 + 3.5 * sin(x * .12) + 2 * cos(x * .23 + z * .21)
    val frost = (.06 + .87 * smooth((z - snowline) / 19)) * n.up * n.up
    // Follow the gap between the two moraines down to the clearing. A dark
    // gravel bed splits the drift into unequal banks that rejoin on gravel bars.
    // Encode it in the existing frost and light channels, keeping the route dry.
    if (z < 86 && x in 16.0..142.0) {
        val fan = smooth((z + 8) / 8) * smooth((86 - z) / 15)
        val bend = 84 + 10 * sin(.105 * z) - 4 * sin(.177 * z)
        val across = x - bend + 1.6 * sin(.43 * z + .32 * x) + .9 * cos(.71 * z - .52 * x)
        val split = 7 + 2.3 * cos(.29 * z) - 1.7 * sin(.17 * z)
        fun bank(offset: Double, width: Double) = smooth((width - abs(across - offset)) / 3.6)
        val left = bank(-split, 6.6 + 1.5 * sin(.19 * z))
        val right = bank(split, 6.8 + 2 * cos(.24 * z + .3))
        val shoal = bank(-20 + 6 * sin(.09 * z), 5.8) * smooth(.39 + .71 * sin(.25 * z))
        val ice = maxOf(drift, fan * maxOf(left, right, shoal))
        val shadow = maxOf(damp, fan * smooth((split + 1 - abs(across)) / 3.6) * (1 - ice))
        val bed = fleck - 24 * shadow
        if (ice > 0 || shadow > 0) {
            val r = (106 + bed - 12 * ice).roundToInt()
            val g = (96 + bed + 66 * ice).roundToInt()
            val b = (79 + bed + 109 * ice).roundToInt()
            return (r shl 16) or (g shl 8) or b
        }
    }
    fun channel(earth: Int, ice: Int) =
        ((earth + (ice - earth) * frost + fleck) * light).roundToInt().coerceIn(0, 255)
    return (channel(102, 177) shl 16) or (channel(94, 198) shl 8) or channel(74, 218)
}

/** Eight separately cullable groups. The same spruce mask as the distant ridge costs two
 * faces per tree. Jittered contours and broad gaps in the timber expose the drainage cuts. */
private fun treeBelts(root: (Float, Float) -> Float, shade: ForestShade): List<Geometry> = List(8) { sector ->
    val trees = Geometry(232)
    val random = Random(9151L + sector)
    val edge = sector / 2
    val length = if (edge < 2) 128f else 110f
    val start = (sector % 2) * length - if (edge < 2) 48f else 0f
    for (row in 0 until 16) for (col in 0 until 52) {
        val depth = 11f + (row + random.nextFloat()) * 2.42f
        val along = start + (col + random.nextFloat()) * (length / 52f)
        val x = when (edge) { 2 -> -depth; 3 -> 160f + depth; else -> along }
        val z = when (edge) { 0 -> -depth; 1 -> 220f + depth; else -> along }
        val d = hypot(x - x.coerceIn(0f, 160f), z - z.coerceIn(0f, 220f))
        if (d > 49f) continue
        val stand = .61f + .26f * sin(.16f * x + .08f * z) + .23f * cos(.26f * z - .07f * x)
        // Leave a continuous opening down the drainage cut. Juvenile stands fill the toes
        // of the spurs in small islands instead of a straight wall of full-height trunks.
        var density = stand
        var scale = 1f
        if (edge == 0) {
            val bank = abs(x - drainage(depth - 8.0))
            if (bank < 8 || abs(x - 83f) < 10f) continue
            val tuft = .53f + .34f * sin(.39f * x + .17f * z) + .21f * cos(.66f * x - .25f * z)
            val age = smooth((depth - 15.5 + 2 * sin(.22 * x)) / 10).toFloat()
            val standDensity = stand * (.52f + .44f * tuft)
            density = (tuft + (standDensity - tuft) * age) * smooth((bank - 8) / 8).toFloat()
            scale = .30f + .14f * tuft + age * (.76f - .11f * tuft)
        }
        if (random.nextFloat() > density) continue

        shade.mark(x, z)
        val r = hypot(80f - x, 110f - z)
        val tx = (110f - z) / r
        val tz = (x - 80f) / r
        val height = (5.6f + 6.9f * random.nextFloat() + 1.3f * stand) * scale
        val buried = if (edge == 0) .25f + .065f * stand else .135f
        val base = root(x, z) - height * buried
        val width = height * (.17f + .105f * random.nextFloat())
        val lean = height * .085f * (random.nextFloat() - .5f)
        val sun = (.42f + .51f * random.nextFloat() + .22f * tz).coerceIn(0f, 1f)
        val flip = random.nextBoolean()
        val first = trees.size
        for (i in 0..3) {
            val crown = i >= 2
            val right = i % 2 == 1
            val side = if (right) 1f else -1f
            val offset = side * width + if (crown) lean else 0f
            val air = if (edge == 0) smooth((depth - 14.0) / 33).toFloat() else 0f
            val light = if (crown) .26f + .63f * sun - .17f * side * tx + .16f * air
                else .15f * sun + .26f * air
            val color = ((20 + 68 * light).toInt() shl 16) or
                ((39 + 77 * light).toInt() shl 8) or (38 + 33 * light + 17 * air).toInt()
            trees.vertex(x + offset * tx, if (crown) base + height else base, z + offset * tz,
                color, if (flip == right) 0f else 1f, if (crown) 0f else 1f)
        }
        trees.face(first, first + 1, first + 2)
        trees.face(first + 1, first + 3, first + 2)
    }
    trees
}

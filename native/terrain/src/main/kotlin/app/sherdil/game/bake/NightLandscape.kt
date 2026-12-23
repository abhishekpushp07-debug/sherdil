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
                diffuse(x.toDouble(), z, slope.normal))
        }
        if (first > 0) for (col in 0 until apron.columns - 1) {
            val sw = first + col
            val nw = sw - apron.columns
            land.face(nw, sw, nw + 1)
            land.face(sw + 1, nw + 1, sw)
        }
    }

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
        for (i in sites.indices step 2) deodar(sites[i], sites[i + 1], false, batch, ::root)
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
    forest += treeBelts(::root)
    return NightLandscape(ground, land, forest)
}

private fun smooth(t: Double): Double {
    val u = t.coerceIn(0.0, 1.0)
    return u * u * (3.0 - 2.0 * u)
}

private fun relief(x: Double, z: Double): Double {
    val d = hypot(x - x.coerceIn(-8.0, 168.0), z - z.coerceIn(-8.0, 228.0))
    if (d == 0.0) return 0.0
    // A long oblique drainage cut divides the northern slopes. Ribs run down into it
    // from either side, widening where they meet the valley floor.
    val north = maxOf(0.0, -z - 8)
    val channel = 84 - .14 * north + 3 * sin(.092 * north)
    val shoulder = (.012 * abs(x - channel)).coerceAtMost(1.0)
    val pass = .054 + .76 * shoulder
    val flank = .46 + .14 * sin(.056 * (x + z)) + .085 * cos(.101 * z - .04 * x)
    val rib = x + .53 * z + 4 * sin(.09 * z + .05 * x)
    val fold = .085 * sin(rib * .17) + .042 * sin(rib * .51 + .06 * z) +
        .026 * cos(x * .85 + z * .24)
    val rise = (flank + (pass - flank) * smooth(north / 14) + fold) * d * d / (d + 5)
    // The outer skirt drops beneath the independent mountain mesh.
    return rise - (rise + 16) * smooth((d - 43) / 13)
}

private fun diffuse(x: Double, z: Double, n: TerrainPoint): Int {
    val light = .60 + .78 * maxOf(0.0, -.88 * n.east + .43 * n.up - .20 * n.south)
    val fleck = 9 * sin(x * .21 + cos(z * .35)) + 6 * cos(z * .52 + .16 * x)
    val snowline = 114 + 3.5 * sin(x * .12) + 2 * cos(x * .23 + z * .21)
    val frost = (.06 + .87 * smooth((z - snowline) / 19)) * n.up * n.up
    fun channel(earth: Int, ice: Int) =
        ((earth + (ice - earth) * frost + fleck) * light).roundToInt().coerceIn(0, 255)
    return (channel(102, 177) shl 16) or (channel(94, 198) shl 8) or channel(74, 218)
}

/** Eight separately cullable groups. The same spruce mask as the distant ridge costs two
 * faces per tree. Jittered contours and broad gaps in the timber expose the drainage cuts. */
private fun treeBelts(root: (Float, Float) -> Float): List<Geometry> = List(8) { sector ->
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
        val density = if (z < 0 && abs(x - 84) < 11) .14f else stand
        if (random.nextFloat() > density) continue

        val r = hypot(80f - x, 110f - z)
        val tx = (110f - z) / r
        val tz = (x - 80f) / r
        val height = 5.6f + 6.9f * random.nextFloat() + 1.3f * stand
        val base = root(x, z) - height * .135f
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
            val light = if (crown) .26f + .63f * sun - .17f * side * tx else .15f * sun
            val color = ((20 + 68 * light).toInt() shl 16) or
                ((39 + 77 * light).toInt() shl 8) or (38 + 33 * light).toInt()
            trees.vertex(x + offset * tx, if (crown) base + height else base, z + offset * tz,
                color, if (flip == right) 0f else 1f, if (crown) 0f else 1f)
        }
        trees.face(first, first + 1, first + 2)
        trees.face(first + 1, first + 3, first + 2)
    }
    trees
}

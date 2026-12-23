package app.sherdil.game.bake

import app.sherdil.game.terrain.HeightField
import app.sherdil.game.terrain.TerrainPoint
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Shape
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** The regular grid feeds the shadow bake. Feet and visible terrace faces use the authored zones. */
internal data class NightLandscape(val ground: HeightField, val land: Geometry, val forest: List<Geometry>)

internal fun nightLandscape(world: World): NightLandscape {
    require(world.size.w == 160.0 && world.size.h == 220.0)
    val ground = HeightField(81, 111, 2.0) { x, z -> world.terrain.height(Vec2(x, z)) }

    // Extend the land 48 m beyond each edge. The relief is identically zero inside the map.
    val apron = HeightField(129, 159, 2.0) { x, z -> relief(x - 48, z - 48) }
    fun at(x: Double, z: Double) = Vec2(x.coerceIn(0.0, 160.0), z.coerceIn(0.0, 220.0))
    fun root(x: Float, z: Float): Float {
        val east = x.toDouble()
        val south = z.toDouble()
        val level = world.terrain.height(at(east, south))
        return (level + apron.floor(east + 48, south + 48)!!.up).toFloat()
    }

    val land = Geometry(layer = 155)
    fun row(z: Double, level: Double, snow: Boolean, ambient: Double): Int {
        val start = land.size
        for (x in -48..208 step 2) {
            val slope = apron.floor(x + 48.0, z + 48.0)!!
            val rgb = diffuse(x.toDouble(), z, snow, slope.normal, ambient)
            land.vertex(x.toFloat(), (level + slope.up).toFloat(), z.toFloat(), rgb)
        }
        return start
    }
    fun connect(north: Int, south: Int) {
        for (i in 0 until apron.columns - 1) {
            land.face(north + i, south + i, north + i + 1)
            land.face(south + i + 1, north + i + 1, south + i)
        }
    }

    // The mission terraces span the width of the valley. Include the odd-metre cuts too.
    val cuts = sortedSetOf<Double>()
    for (z in -48..268 step 2) cuts.add(z.toDouble())
    for (zone in world.zones) {
        val box = zone.shape as? Shape.Box ?: continue
        if (box.x == 0.0 && box.w == world.size.w) {
            cuts.add(box.y)
            cuts.add(box.y + box.h)
        }
    }
    var last = -1
    var previous = Double.NaN
    for ((north, south) in cuts.zipWithNext()) {
        val middle = at(80.0, (north + south) / 2)
        val level = world.terrain.height(middle)
        val snow = world.terrain.surface(middle) == Surface.SNOW
        if (level != previous) {
            // Duplicate the edge at the lower height. The two rows form the vertical riser.
            val first = row(north, level, snow, if (last < 0) 1.0 else 0.82)
            if (last >= 0) connect(last, first)
            last = first
        }
        val end = row(south, level, snow, 1.0)
        connect(last, end)
        last = end
        previous = level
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
    return NightLandscape(ground, land, forest)
}

private fun relief(x: Double, z: Double): Double {
    val d = hypot(x - x.coerceIn(0.0, 160.0), z - z.coerceIn(0.0, 220.0))
    if (d == 0.0) return 0.0
    fun blend(t: Double): Double {
        val u = t.coerceIn(0.0, 1.0)
        return u * u * (3 - 2 * u)
    }
    fun peak(u: Double): Double {
        val v = (1 - u * u).coerceAtLeast(0.0)
        return v * v
    }
    val pass = 6 + 29 * peak((x - 34) / 46) + 36 * peak((x - 134) / 42)
    val flank = 16 + 6 * sin((x + z) * .057) + 4 * cos(z * .14)
    val ribs = 3 * sin(x * .31 + z * .17) + 1.4 * cos(z * .41 - x * .15)
    val height = (flank + (pass - flank) * blend(-z / 12) + ribs) * blend(d / 25)
    // Bury the outer edge beneath the separate mountain belts.
    return height - (height + 16) * blend((d - 28) / 20)
}

private fun diffuse(x: Double, z: Double, snow: Boolean, n: TerrainPoint, ambient: Double): Int {
    val light = ambient * (.60 + .78 * maxOf(0.0, -.88 * n.east + .43 * n.up - .20 * n.south))
    val fleck = 9 * sin(x * .21 + cos(z * .35)) + 6 * cos(z * .52 + .16 * x)
    val frost = (if (snow) .93 else .06) * n.up * n.up
    fun channel(earth: Int, ice: Int) =
        ((earth + (ice - earth) * frost + fleck) * light).roundToInt().coerceIn(0, 255)
    return (channel(102, 177) shl 16) or (channel(94, 198) shl 8) or channel(74, 218)
}

package app.sherdil.game.bake

import app.sherdil.game.ridges.RidgeMesh
import kotlin.math.abs
import kotlin.math.sqrt

/** Dusk only. Test receivers on all three belts before they are split into sectors.
 * The grid accelerates lookup. Visibility comes from the exact triangles, so
 * there are no texel boundaries to shimmer as the camera turns. */
internal fun duskShadows(ranges: List<RidgeMesh>): List<RidgeMesh> {
    val count = ranges.sumOf { it.positions.size / 3 }
    if (count == 0) return ranges
    val x = DoubleArray(count)
    val u = DoubleArray(count)
    val v = DoubleArray(count)
    var base = 0
    for (range in ranges) {
        val p = range.positions
        // u and v are constant along (-.88, .43, -.20), from receiver to sun.
        for (i in p.indices step 3) {
            val j = base + i / 3
            x[j] = p[i].toDouble()
            u[j] = p[i + 2] - x[j] * (.20 / .88)
            v[j] = p[i + 1] + x[j] * (.43 / .88)
        }
        base += p.size / 3
    }

    val left = u.min()
    val bottom = v.min()
    fun column(i: Int) = ((u[i] - left) / 4).toInt()
    fun row(i: Int) = ((v[i] - bottom) / 4).toInt()
    val width = ((u.max() - left) / 4).toInt() + 1
    val height = ((v.max() - bottom) / 4).toInt() + 1
    val first = IntArray(width * height) { -1 }
    val next = IntArray(count)
    for (i in x.indices) {
        val bucket = row(i) * width + column(i)
        next[i] = first[bucket]
        first[bucket] = i
    }

    val blocked = BooleanArray(count)
    fun cast(a: Int, b: Int, c: Int) {
        val bu = u[b] - u[a]
        val bv = v[b] - v[a]
        val cu = u[c] - u[a]
        val cv = v[c] - v[a]
        val det = bu * cv - bv * cu
        if (abs(det) < 1e-10) return
        val low = minOf(row(a), row(b), row(c))
        val high = maxOf(row(a), row(b), row(c))
        val west = minOf(column(a), column(b), column(c))
        val east = maxOf(column(a), column(b), column(c))
        for (r in low..high) for (s in west..east) {
            var i = first[r * width + s]
            while (i >= 0) {
                if (!blocked[i]) {
                    val du = u[i] - u[a]
                    val dv = v[i] - v[a]
                    val f = (du * cv - dv * cu) / det
                    val g = (dv * bu - du * bv) / det
                    if (f >= -1e-8 && g >= -1e-8 && f + g <= 1.00000001) {
                        val caster = x[a] + f * (x[b] - x[a]) + g * (x[c] - x[a])
                        // Skip the receiver's own face and very shallow contacts.
                        blocked[i] = caster < x[i] - .50
                    }
                }
                i = next[i]
            }
        }
    }

    base = 0
    for (range in ranges) {
        fun vertex(i: Int) = base + (range.indices[i].toInt() and 65535)
        for (i in range.indices.indices step 3) cast(vertex(i), vertex(i + 1), vertex(i + 2))
        base += range.positions.size / 3
    }

    base = 0
    return ranges.map { range ->
        val rgb = range.colors.copyOf()
        val uv = requireNotNull(range.duskUv).copyOf()
        for (i in rgb.indices step 3) {
            val k = 2 * (i / 3)
            if (!blocked[base + i / 3] || range.positions[i + 1] < 0f || uv[k] <= 0f) continue
            // Keep diffuse sky bounce in shaded ice. The warm direct term
            // in valley.mat must fall away on the same side of the ridge.
            val bounce = sqrt(uv[k])
            rgb[i] *= 1f - .56f * bounce
            rgb[i + 1] *= 1f - .43f * bounce
            rgb[i + 2] *= 1f - .27f * bounce
            uv[k] = 0f
        }
        base += rgb.size / 3
        RidgeMesh(range.positions, rgb, range.indices, uv)
    }
}

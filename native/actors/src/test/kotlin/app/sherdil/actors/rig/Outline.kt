package app.sherdil.actors.rig

import kotlin.math.abs
import kotlin.math.floor

/** Outlines in black, as far as pixels of a given size can show them. */
object Outline {
    /** The pixels of [pixel] metres that the triangles cover, seen from the right after turning by [turned] degrees. */
    fun mask(places: FloatArray, corners: IntArray, pixel: Double, turned: Double = 0.0): Set<Pair<Int, Int>> {
        val turn = turnY(turned)
        val p = List(places.size / 3) { (turn * Vec3(places[it * 3].toDouble(), places[it * 3 + 1].toDouble(), places[it * 3 + 2].toDouble())).let { q -> -q.z / pixel to q.y / pixel } }
        return corners.toList().chunked(3).flatMap { (a, b, c) ->
            val t = listOf(p[a], p[b], p[c])
            fun side(u: Pair<Double, Double>, v: Pair<Double, Double>, x: Double, y: Double) = (v.first - u.first) * (y - u.second) - (v.second - u.second) * (x - u.first)
            val whole = side(t[0], t[1], t[2].first, t[2].second)
            if (abs(whole) < 1e-9) return@flatMap emptyList()
            (floor(t.minOf { it.first }).toInt()..floor(t.maxOf { it.first }).toInt()).flatMap { x ->
                (floor(t.minOf { it.second }).toInt()..floor(t.maxOf { it.second }).toInt()).filter { y ->
                    (0..2).all { side(t[it], t[(it + 1) % 3], x + 0.5, y + 0.5) * whole >= 0 }
                }.map { x to it }
            }
        }.toSet()
    }

    /** What two outlines share at best when one may slide over the other, from 0 to 1. */
    fun overlap(a: Set<Pair<Int, Int>>, b: Set<Pair<Int, Int>>) = (-6..6).maxOf { dx ->
        (-3..3).maxOf { dy -> b.count { (x, y) -> (x + dx to y + dy) in a }.let { it.toDouble() / (a.size + b.size - it) } }
    }
}

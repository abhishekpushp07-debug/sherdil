package app.sherdil.actors.hold

import kotlin.math.sqrt

/**
 * Metres, right-handed, with y up. In the scene x points east and -z north. On a weapon -z points where it is aimed
 * and x to its right, so a weapon held by a soldier who faces north needs no turn.
 */
data class Point(val x: Double, val y: Double, val z: Double) {
    operator fun plus(o: Point) = Point(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Point) = Point(x - o.x, y - o.y, z - o.z)
    operator fun times(k: Double) = Point(x * k, y * k, z * k)
    val length get() = sqrt(x * x + y * y + z * z)
}

internal fun blend(a: Point, b: Point, share: Double) = a + (b - a) * share

/** The place this much of the way along a broken line, from 0 to 1. */
internal fun along(share: Double, vararg line: Point): Point {
    var left = share * line.asList().zipWithNext { a, b -> (b - a).length }.sum()
    for (i in 1 until line.size) {
        val leg = (line[i] - line[i - 1]).length
        if (left < leg) return blend(line[i - 1], line[i], left / leg)
        left -= leg
    }
    return line.last()
}

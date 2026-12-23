package app.sherdil.rules

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

operator fun Vec2.plus(other: Vec2) = Vec2(x + other.x, y + other.y)
operator fun Vec2.minus(other: Vec2) = Vec2(x - other.x, y - other.y)
operator fun Vec2.times(scale: Double) = Vec2(x * scale, y * scale)

/** Metres lost to rounding at most. Distances such as 4.1 less 1.1 come out a little under or over what the map says. */
internal const val HAIR = 1e-9

/** Shares of a line closer than this are one place, such as a corner it touches or the edge two shapes have in common. */
internal const val SLIVER = 1e-12

val Vec2.length get() = sqrt(x * x + y * y)

fun distance(a: Vec2, b: Vec2) = (b - a).length

/** Metres from a point to the nearest place on the straight line between two others. */
fun distanceToLine(point: Vec2, a: Vec2, b: Vec2): Double {
    val line = b - a
    val away = point - a
    val square = line.x * line.x + line.y * line.y
    if (square == 0.0) return away.length
    val t = (away.x * line.x + away.y * line.y) / square
    return distance(point, between(a, b, t.coerceIn(0.0, 1.0)))
}

/** The point a share t of the way from a to b. */
fun between(a: Vec2, b: Vec2, t: Double) = Vec2(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

/** Radians clockwise from north. The strict version gives the same bits on every machine. */
fun headingOf(direction: Vec2) = StrictMath.atan2(direction.x, -direction.y)

/** One metre in the direction of a heading. */
fun forward(heading: Double) = Vec2(StrictMath.sin(heading), -StrictMath.cos(heading))

/** The signed turn from one heading to another, the short way round. */
fun turn(from: Double, to: Double): Double {
    var angle = (to - from) % (2 * PI)
    if (angle > PI) angle -= 2 * PI
    if (angle < -PI) angle += 2 * PI
    return angle
}

internal fun positive(value: Double) = value.isFinite() && value > 0.0

/** Edges count as inside. A value that is not a number is always outside. */
operator fun Size.contains(point: Vec2) = point.x in 0.0..w && point.y in 0.0..h

/** Edges count as inside. */
operator fun Shape.contains(point: Vec2): Boolean {
    return when (this) {
        is Shape.Circle -> {
            val dx = point.x - x
            val dy = point.y - y
            dx * dx + dy * dy <= r * r
        }
        is Shape.Box -> point.x in x..x + w && point.y in y..y + h
    }
}

/** Well inside. Someone who only touches the edge is not held. */
internal fun Shape.holds(point: Vec2) = when (this) {
    is Shape.Circle -> distance(Vec2(x, y), point) < r - HAIR
    is Shape.Box -> min(point.x - x, x + w - point.x) > HAIR && min(point.y - y, y + h - point.y) > HAIR
}

fun Shape.isSolid() = when (this) {
    is Shape.Circle -> positive(r)
    is Shape.Box -> positive(w) && positive(h)
}

/** West, north, east and south edges. */
internal val Shape.bounds get() = when (this) {
    is Shape.Circle -> doubleArrayOf(x - r, y - r, x + r, y + r)
    is Shape.Box -> doubleArrayOf(x, y, x + w, y + h)
}

fun Shape.fitsIn(size: Size) = when (this) {
    is Shape.Circle -> Vec2(x - r, y - r) in size && Vec2(x + r, y + r) in size
    is Shape.Box -> Vec2(x, y) in size && Vec2(x + w, y + h) in size
}

/**
 * Where an endless line first meets the shape, in steps of dx and dy from the start. It is negative behind the start.
 * A line that misses enters after it leaves.
 */
internal fun Shape.enter(from: Vec2, dx: Double, dy: Double): Double = when (this) {
    is Shape.Circle -> {
        val toX = x - from.x
        val toY = y - from.y
        val square = dx * dx + dy * dy
        // The cross product avoids subtracting two long squared distances when the line only grazes.
        val cross = toX * dy - toY * dx
        val reach = r * r * square - cross * cross
        when {
            square == 0.0 -> endless(from in this)
            reach < 0.0 -> endless(false)
            else -> (toX * dx + toY * dy - sqrt(reach)) / square
        }
    }
    is Shape.Box -> max(enterBand(x - from.x, x + w - from.x, dx), enterBand(y - from.y, y + h - from.y, dy))
}

internal fun Shape.leave(from: Vec2, dx: Double, dy: Double) = -enter(from, -dx, -dy)

private fun enterBand(near: Double, far: Double, step: Double) =
    if (step == 0.0) endless(near <= 0.0 && far >= 0.0) else min(near / step, far / step)

/** A line that never enters is either inside all the way or never. */
private fun endless(inside: Boolean) = if (inside) Double.NEGATIVE_INFINITY else Double.POSITIVE_INFINITY

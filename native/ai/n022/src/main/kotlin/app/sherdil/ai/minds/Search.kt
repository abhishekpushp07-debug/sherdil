package app.sherdil.ai.minds

import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.max
import kotlin.math.min

/** Cover farther than this from the last known place is not worth a look. */
private const val SEARCH_METRES = 20.0
private const val MOST_POINTS = 6

/** Two points closer than this are one place to look. */
private const val APART_METRES = 1.5

/** He stands this far behind the cover, so that he does not scrape along it. */
private const val BEHIND_METRES = BODY_RADIUS + 0.15
private const val BEHIND_STEP_METRES = 0.1
private const val BEHIND_STEPS = 50

/**
 * Where a man looks for someone he lost: first the last known place, and then behind the cover round it, nearest first.
 * Behind means the side away from the searcher, because from where he stands he sees the other one.
 */
fun searchPoints(world: World, lastKnown: Vec2, searcher: Vec2): List<Vec2> {
    val shapes = world.cover.map { it.shape }
    val behind = shapes.filter { metres(lastKnown, it) <= SEARCH_METRES }.mapNotNull { behind(it, lastKnown, searcher) }
        .filter { fits(it, world.size, shapes.asSequence()) }
        .sortedBy { distance(lastKnown, it) }
    val points = mutableListOf(lastKnown)
    for (point in behind) if (points.size < MOST_POINTS && points.all { distance(it, point) >= APART_METRES }) points += point
    return points
}

/** The spot on the far side of a piece, or null when the piece is too long to look behind it from here. */
private fun behind(shape: Shape, lastKnown: Vec2, searcher: Vec2): Vec2? {
    val middle = middle(shape, lastKnown)
    val away = middle - searcher
    if (away.length == 0.0) return null
    val step = away * (BEHIND_STEP_METRES / away.length)
    return (1..BEHIND_STEPS).firstNotNullOfOrNull { count -> (middle + step * count.toDouble()).takeIf { metres(it, shape) >= BEHIND_METRES } }
}

/** The middle of a round or square piece. A long wall has a middle line, and this is the place on it nearest to him. */
internal fun middle(shape: Shape, near: Vec2) = when (shape) {
    is Shape.Circle -> Vec2(shape.x, shape.y)
    is Shape.Box -> {
        val half = min(shape.w, shape.h) / 2
        // Not coerceIn, which stops the game when rounding leaves the two limits of a square the wrong way round.
        Vec2(min(max(near.x, shape.x + half), shape.x + shape.w - half), min(max(near.y, shape.y + half), shape.y + shape.h - half))
    }
}

package app.sherdil.ai.minds

import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Foe
import app.sherdil.rules.Shape
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.PI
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

/** Cover this near is what he came to look behind. */
private const val BESIDE_METRES = 1.5

/** He stands still for a moment before he goes to look, so the player has time to hide. */
private const val STARTLED_TICKS = 6 * TICKS_PER_SECOND / 10

/** How long he looks at each place, and at the only one. */
private const val GLANCE_TICKS = 3 * TICKS_PER_SECOND / 2
private const val SCAN_TICKS = 4 * TICKS_PER_SECOND

/**
 * Where a man looks for someone he lost: first the last known place, and then behind the cover round it, nearest first.
 * Behind means the side away from the searcher, because from where he stands he sees the other one.
 */
fun searchPoints(world: World, lastKnown: Vec2, searcher: Vec2): List<Vec2> {
    val shapes = world.cover.map { it.shape }
    val behind = shapes.filter { metres(lastKnown, it) <= SEARCH_METRES }.mapNotNull { behind(it, lastKnown, searcher) }
        .sortedBy { distance(lastKnown, it) }
    val points = mutableListOf(lastKnown)
    // Whether a body fits is the slow question, and a shot can raise it for 200 men at once. So it comes last.
    for (point in behind) {
        if (points.size == MOST_POINTS) break
        if (points.all { distance(it, point) >= APART_METRES } && fits(point, world.size, shapes.asSequence())) points += point
    }
    return points
}

/** The heading from him to a place. When he stands on it he keeps his own. */
internal fun towards(foe: Foe, at: Vec2) = if (at == foe.pos) foe.heading else headingOf(at - foe.pos)

/**
 * One tick of a man who wants to know what that was. He stops and turns, walks there with the weapon down and looks to
 * both sides. The time in his state ends the look.
 */
internal fun goAndLook(world: World, foe: Foe, mind: Mind, state: State.Suspicious, walker: Walker) {
    if (mind.there) {
        hold(foe, mind, Pose.STAND)
        mind.looked++
        face(world, foe, mind.look + sweep(mind.looked % SCAN_TICKS, SCAN_TICKS))
        return
    }
    if (mind.looked < STARTLED_TICKS) {
        hold(foe, mind, Pose.STAND)
        mind.looked++
        face(world, foe, towards(foe, state.spot))
        return
    }
    if (stroll(world, foe, mind, state.spot, walker) != Walk.WALKING) mind.lookRound(towards(foe, state.spot))
}

/** One tick of a search with the weapon up. The time in his state ends it, not the last place. */
internal fun search(world: World, foe: Foe, mind: Mind, state: State.Alert, walker: Walker) {
    hold(foe, mind, Pose.AIM)
    val points = state.points.ifEmpty { searchPoints(world, state.lastKnown, foe.pos).also { mind.state = state.copy(points = it) } }
    val point = points[mind.point]
    if (!mind.there) {
        val walk = walker(world, foe, point, SEARCH_SPEED)
        if (walk == Walk.WALKING) return
        mind.there = true
        // Where he cannot get to he at least looks.
        if (mind.looked == 0) mind.look = if (walk == Walk.STUCK) towards(foe, point) else backOfCover(world, foe)
        return
    }
    val ticks = if (points.size == 1) SCAN_TICKS else GLANCE_TICKS
    mind.looked++
    // Behind cover he watches the place where someone would lie. At the last known place he looks to both sides.
    face(world, foe, if (mind.point == 0) mind.look + sweep(mind.looked, ticks) else mind.look)
    if (mind.looked < ticks) return
    mind.looked = 0
    if (points.size == 1) {
        // With nowhere else to go he looks over the open ground, one quarter after the other.
        mind.look = turn(0.0, mind.look + PI / 2)
    } else {
        mind.point = (mind.point + 1) % points.size
        mind.there = false
    }
}

/** The heading to the cover beside him, or the one he has when there is none. */
private fun backOfCover(world: World, foe: Foe): Double {
    val near = world.cover.minByOrNull { metres(foe.pos, it.shape) }?.shape ?: return foe.heading
    return if (metres(foe.pos, near) <= BESIDE_METRES) headingOf(middle(near, foe.pos) - foe.pos) else foe.heading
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

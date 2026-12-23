package app.sherdil.ai.minds

import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Foe
import app.sherdil.rules.Shape
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.crossing
import app.sherdil.rules.distance
import app.sherdil.rules.forward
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
internal const val APART_METRES = 1.5

/** He stands this far behind the cover, so that he does not scrape along it. */
private const val BEHIND_METRES = BODY_RADIUS + 0.15
private const val BEHIND_STEP_METRES = 0.1
private const val BEHIND_STEPS = 50

/** Cover this near is what he came to look behind. */
private const val BESIDE_METRES = 1.5

/** How finely and how far he looks for free ground round a place that lies in a piece of cover. */
private const val GROUND_RING_METRES = 0.5
private const val GROUND_RINGS = 12
private const val GROUND_SPOTS = 16

/** He stands still for a moment before he goes to look, so the player has time to hide. */
private const val STARTLED_TICKS = 6 * TICKS_PER_SECOND / 10

/** So long after the last sound he believes that nobody makes one here any more. */
private const val QUIET_TICKS = 3 * TICKS_PER_SECOND / 2

/** How long he looks at each place, and at the only one. */
private const val GLANCE_TICKS = 3 * TICKS_PER_SECOND / 2
private const val SCAN_TICKS = 4 * TICKS_PER_SECOND

/**
 * Where a man looks for someone he lost: first the last known place, and then behind the cover round it, nearest first.
 * Behind means the side away from the searcher, because from where he stands he sees the other one.
 * A place that he passes on the way to the first is left out.
 */
fun searchPoints(world: World, lastKnown: Vec2, searcher: Vec2): List<Vec2> {
    val shapes = world.cover.map { it.shape }
    val behind = shapes.filter { metres(lastKnown, it) <= SEARCH_METRES }.mapNotNull { behind(it, lastKnown, searcher) }
        .filter { !passes(searcher, lastKnown, it, shapes) }
        .sortedBy { distance(lastKnown, it) }
    val points = mutableListOf(lastKnown)
    // Whether a body fits is the slow question, and a shot can raise it for 200 men at once. So it comes last.
    for (point in behind) {
        if (points.size == MOST_POINTS) break
        if (points.all { distance(it, point) >= APART_METRES } && fits(point, world.size, shapes.asSequence())) points += point
    }
    return points
}

/**
 * Where he goes when he wants to be at this place. A rough place can lie inside a crate or a wall, and then it is the
 * nearest spot with room for a body, on his side when there are several. Without any it is the place itself.
 */
internal fun ground(world: World, foe: Foe, at: Vec2): Vec2 {
    val reach = GROUND_RINGS * GROUND_RING_METRES + 2 * BODY_RADIUS
    val near = world.cover.map { it.shape }.filter { metres(at, it) < reach }
    fun free(spot: Vec2) = fits(spot, world.size, near.asSequence())
    if (free(at)) return at
    return (1..GROUND_RINGS).firstNotNullOfOrNull { ring ->
        (0 until GROUND_SPOTS).map { at + forward(it * 2 * PI / GROUND_SPOTS) * (ring * GROUND_RING_METRES) }.filter(::free).minByOrNull { distance(foe.pos, it) }
    } ?: at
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
        look(world, foe, mind, SCAN_TICKS)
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
    val leader = if (mind.covers) mind.partner?.let { world.foe(it) } else null
    if (leader != null) {
        // The leader's places are his too, so later phases see that he has arrived and searches.
        val places = (Minds.of(world)[leader].state as? State.Alert)?.points.orEmpty()
        if (state.points != places) mind.state = state.copy(points = places)
        return cover(world, foe, mind, leader, walker)
    }
    hold(foe, mind, Pose.AIM)
    val points = state.points
    val point = if (points.isEmpty()) state.lastKnown else points[mind.point]
    val setOff = mind.setOff ?: foe.pos.also { mind.setOff = it }
    if (!mind.there) {
        if (mind.still == 0 && queues(world, foe, point)) mind.still = STILL_TICKS
        if (mind.still > 0) {
            mind.still--
            return
        }
        val walk = if (inUse(world, foe, point)) Walk.STUCK else walker.go(world, foe, point, SEARCH_SPEED)
        if (foe.velocity.length > 0.0) mind.way = foe.velocity
        if (walk == Walk.WALKING) return
        // Only now does he need the other places. On the way each new sound would change them all.
        if (points.isEmpty()) mind.state = state.copy(points = searchPoints(world, state.lastKnown, setOff))
        // A man who was only interrupted goes on with the look he had begun.
        if (walk == Walk.ARRIVED && mind.looked > 0) mind.there = true
        // Where he cannot get to he at least looks.
        else mind.lookRound(if (walk == Walk.STUCK) towards(foe, point) else backOfCover(world, foe))
        return
    }
    // As long as it is loud here he stays and looks all round. When it is quiet he looks behind the cover.
    val loud = mind.point == 0 && world.tick - mind.noiseTick < QUIET_TICKS
    val ticks = if (loud || points.size == 1) SCAN_TICKS else GLANCE_TICKS
    look(world, foe, mind, ticks)
    if (mind.looked < ticks) return
    if (loud) {
        // With a wall in between he watches the place itself, however near it is.
        val hidden = world.cover.any { crossing(foe.pos, point, it.shape) != null }
        mind.lookRound(if (hidden) towards(foe, point) else turn(0.0, mind.look + PI / 2))
        return
    }
    nextPlace(world, foe, mind, points)?.let { return mind.next(it) }
    // From here he sees the cover from another side, so his next round does not repeat the last one.
    val next = searchPoints(world, state.lastKnown, foe.pos)
    if (points.size == 1 && next.size == 1) {
        // With nowhere else to go he looks over the open ground, one quarter after the other.
        mind.lookRound(turn(0.0, mind.look + PI / 2))
        return
    }
    mind.state = state.copy(points = next)
    mind.next(0)
}

/** One tick of a look to both sides, which takes so many ticks and then begins again. His time starts when he faces the middle. */
private fun look(world: World, foe: Foe, mind: Mind, ticks: Int) {
    if (mind.looked == 0 && foe.heading != mind.look) return face(world, foe, mind.look)
    mind.looked++
    face(world, foe, mind.look + sweep(foe, mind.looked % ticks, ticks))
}

/** The heading to the cover beside him, or the one he has when there is none. */
private fun backOfCover(world: World, foe: Foe): Double {
    val near = world.cover.minByOrNull { metres(foe.pos, it.shape) }?.shape ?: return foe.heading
    return if (metres(foe.pos, near) <= BESIDE_METRES) headingOf(middle(near, foe.pos) - foe.pos) else foe.heading
}

/** On a straight way to the last known place he comes close to this point, and no cover hides it from him there. */
private fun passes(from: Vec2, to: Vec2, point: Vec2, shapes: List<Shape>): Boolean {
    if (from == to) return false
    val nearest = nearest(from, to, point)
    return distance(nearest, point) < APART_METRES && shapes.none { crossing(nearest, point, it) != null }
}

/** The point of the line between two places that lies nearest to a third one. */
internal fun nearest(from: Vec2, to: Vec2, at: Vec2): Vec2 {
    val way = to - from
    if (way.length == 0.0) return from
    val share = ((at.x - from.x) * way.x + (at.y - from.y) * way.y) / (way.length * way.length)
    return between(from, to, share.coerceIn(0.0, 1.0))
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

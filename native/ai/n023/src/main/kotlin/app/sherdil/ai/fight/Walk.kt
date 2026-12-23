package app.sherdil.ai.fight

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Walk
import app.sherdil.ai.minds.walkTo
import app.sherdil.rules.DT
import app.sherdil.rules.Foe
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.minus
import app.sherdil.rules.slide
import app.sherdil.rules.times
import kotlin.math.min

/** This close he is there. Walking onto a place never leaves a larger rest. */
internal const val THERE_METRES = 0.001

/** walkTo is content this close to a place, and that is not close enough for a corner. */
private const val NEAR_METRES = 0.3

private val AT_REST = Vec2(0.0, 0.0)

/** Where a man in a fight believes the danger is. He keeps out of its sight on his way. */
private fun threatTo(world: World, foe: Foe) = when (val state = Minds.of(world)[foe].state) {
    is State.Combat -> state.lastKnown
    is State.Lost -> state.lastKnown
    else -> null
}

/**
 * Walks one tick towards a place, round whatever stands in the way. It can take the place of walkTo.
 * ARRIVED means exactly there. STUCK means that there is no way, or that he makes no progress on it and tries again.
 */
fun followPath(world: World, foe: Foe, to: Vec2, speed: Double): Walk {
    val fighting = Fighting.attach(world)
    fighting.refresh(world)
    val fighter = fighting[foe]
    foe.velocity = AT_REST
    if (distance(foe.pos, to) <= THERE_METRES) {
        fighting.forget(foe)
        return Walk.ARRIVED
    }
    // Somebody else moved him, so his old way may no longer begin here.
    if (fighter.route.left.let { it != null && it != foe.pos }) fighting.forget(foe)
    val route = fighter.route
    if (route.goal != to || route.avoid != fighter.avoid) fighting.ask(foe, to, threatTo(world, foe))
    val walk = if (route.stuck) Walk.STUCK else step(world, foe, fighting, to, speed)
    route.left = foe.pos
    return walk
}

/**
 * The same for a far man, who lives several ticks at once and outside the fight. A near man has his way one tick after
 * he asks, so the far man's search begins at once, with what the fighters left of this tick.
 */
fun followFarPath(world: World, foe: Foe, to: Vec2, speed: Double): Walk =
    followPath(world, foe, to, speed).also { Fighting.attach(world).searchOn(world) }

/** One tick along his path. While he waits for a new one he follows the old one as far as it is still free. */
private fun step(world: World, foe: Foe, fighting: Fighting, to: Vec2, speed: Double): Walk {
    val route = fighting[foe].route
    val points = route.path?.points ?: return Walk.WALKING
    // He may have walked on while the search ran, so he goes back to its first place only where he must.
    if (route.next == 0 && points.size > 1 && (foe.pos == points[0] || gridOf(world).clear(foe.pos, points[1]))) route.next = 1
    val corner = points.getOrNull(route.next) ?: return Walk.WALKING
    if (fighting.waits(foe) && !gridOf(world).clear(foe.pos, corner)) return Walk.WALKING
    val rest = distance(foe.pos, corner)
    val walk = if (rest <= NEAR_METRES) Walk.ARRIVED else walkTo(world, foe, corner, speed)
    // He takes the last bit without turning, so he neither cuts the corner nor stops short.
    val halted = walk == Walk.ARRIVED && !sidestep(world, foe, corner, min(1.0, speed * DT / rest))
    if (halted || walk == Walk.STUCK) {
        route.goal = null
        return Walk.STUCK
    }
    if (distance(foe.pos, corner) <= THERE_METRES) route.next++
    return if (distance(foe.pos, to) <= THERE_METRES) Walk.ARRIVED else Walk.WALKING
}

/** Moves him this share of the way to a corner. False if something holds him. */
internal fun sidestep(world: World, foe: Foe, corner: Vec2, share: Double): Boolean {
    val from = foe.pos
    foe.pos = slide(world, from, (corner - from) * share).end
    foe.velocity = (foe.pos - from) * TICKS_PER_SECOND.toDouble()
    return foe.pos != from
}

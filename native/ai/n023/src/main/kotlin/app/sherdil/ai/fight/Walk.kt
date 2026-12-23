package app.sherdil.ai.fight

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Walk
import app.sherdil.ai.minds.face
import app.sherdil.ai.minds.walkTo
import app.sherdil.ai.senses.Hearing
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.DT
import app.sherdil.rules.Foe
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.onStair
import app.sherdil.rules.slide
import app.sherdil.rules.times
import app.sherdil.rules.turn
import app.sherdil.rules.visionRange
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min

/** This close he is there. Walking onto a place never leaves a larger rest. */
internal const val THERE_METRES = 0.001

/**
 * After the last far shot nobody walks about for so long. Then he goes to look, as his mind wants. Everyone waits a little
 * longer or shorter by his id, so they do not all come out together.
 */
private const val WARY_TICKS = 13 * TICKS_PER_SECOND
private const val SPREAD_TICKS = 4 * TICKS_PER_SECOND

/** Has no common factor with the spread, so neighbours in the list come out well apart. */
internal const val SPREAD_STEP = 37

/** walkTo is content this close to a place, and that is not close enough for a corner. */
private const val NEAR_METRES = 0.3

/** walkTo sets off only once he faces his way to within 20 degrees. Until then a man in a fight moves at half his speed. */
internal const val SET_OFF_ANGLE = PI / 9
internal const val BACKING = 0.5

/** Nobody hurries on a stair, whatever is behind him. */
private const val STAIR_SPEED = 1.5

private val AT_REST = Vec2(0.0, 0.0)

/** Where a man believes the danger is. He keeps out of its sight on his way. A man who only searches has none. */
internal fun threatTo(world: World, foe: Foe) = when (val state = Minds.of(world)[foe].state) {
    is State.Combat -> state.lastKnown
    is State.Lost -> state.lastKnown
    is State.Alert -> state.lastKnown.takeIf { isShotAtFromAfar(world, foe) }
    else -> null
}

/**
 * He heard a shot a moment ago, from farther away than he can see. He cannot fire back, so he takes cover from it. Whoever
 * could see a standing man there looks for him and answers, even though a man who lies low is seen only from nearby.
 */
internal fun isShotAtFromAfar(world: World, foe: Foe): Boolean {
    val state = Minds.of(world)[foe].state as? State.Alert ?: return false
    val fighter = Fighting.of(world).fighters[foe.id]
    // A run that he has begun he finishes, wherever it takes him.
    val runs = fighter?.dash?.runs == true || fighter?.plan?.let { it.step == Step.RUN && it.spot != null } == true
    return runs && shotHeard(world, foe) != null || isUnderFarFire(world, foe, state.lastKnown)
}

/** Somebody fired a moment ago, and from where he is he would not see even a standing man at that place. */
internal fun isUnderFarFire(world: World, foe: Foe, place: Vec2) =
    shotHeard(world, foe) != null && distance(foe.pos, place) > visionRange(world, foe, place)

/** The tick of the last shot he heard, or null when it was too long ago to matter. */
internal fun shotHeard(world: World, foe: Foe): Long? {
    val fighter = Fighting.of(world).fighters[foe.id]
    val stays = WARY_TICKS + (foe.id * SPREAD_STEP).mod(SPREAD_TICKS)
    val heard = Senses.of(world)[foe].heard?.takeIf { it.radius >= Hearing.ALARM_METRES }?.tick
    return listOfNotNull(heard, fighter?.shotAt).maxOrNull()?.takeIf { world.tick - it < stays }
}

/**
 * Walks one tick towards a place, round whatever stands in the way. It can take the place of walkTo.
 * ARRIVED means exactly there, or beside it when somebody else stands on it. In a fight such a place is STUCK for him.
 * STUCK also means that there is no way, or that he makes no progress on it and tries again. He walks through nobody.
 * Where floors lie above each other, raised says which one is meant. Without it that is the one nearest to his own height.
 */
fun followPath(world: World, foe: Foe, to: Vec2, speed: Double, raised: Double? = null): Walk {
    val fighting = Fighting.attach(world)
    fighting.refresh(world)
    val fighter = fighting[foe]
    foe.velocity = AT_REST
    val leg = if (world.decks.isEmpty()) Leg(to, 0.0, climbs = false) else nextLeg(world, foe, to, raised)
    if (distance(foe.pos, leg.to) <= THERE_METRES) {
        fighting.forget(foe)
        return Walk.ARRIVED
    }
    if (fighter.route.goal == leg.to && isKeptFrom(world, foe, leg.to, fighter.route)) {
        if (fighter.plan == null && leg.to == to) return Walk.ARRIVED
        fighting.forget(foe)
        return Walk.STUCK
    }
    // Somebody else moved him, so his old way may no longer begin here.
    if (fighter.route.left.let { it != null && it != foe.pos }) fighting.forget(foe)
    val route = fighter.route
    if (route.goal != leg.to || route.avoid != fighter.avoid) {
        if (leg.climbs) fighting.climb(world, foe, leg) else fighting.ask(foe, leg.to, threatTo(world, foe))
    }
    val walk = if (route.stuck) Walk.STUCK else step(world, foe, fighting, leg.to, if (world.onStair(foe.pos, foe.raised)) min(speed, STAIR_SPEED) else speed)
    route.left = foe.pos
    return if (walk == Walk.ARRIVED && leg.to != to) Walk.WALKING else walk
}

/**
 * The same for a far man, who lives several ticks at once and outside the fight. A near man has his way one tick after
 * he asks, so the far man's search begins at once, with what the fighters left of this tick.
 */
fun followFarPath(world: World, foe: Foe, to: Vec2, speed: Double, raised: Double? = null): Walk =
    followPath(world, foe, to, speed, raised).also { Fighting.attach(world).searchOn(world) }

/** One tick along his path. While he waits for a new one he follows the old one as far as it is still free. */
private fun step(world: World, foe: Foe, fighting: Fighting, to: Vec2, speed: Double): Walk {
    val route = fighting[foe].route
    val points = route.path?.points ?: return Walk.WALKING
    // He may have walked on while the search ran, so he goes back to its first place only where he must.
    if (route.next == 0 && points.size > 1 && (foe.pos == points[0] || isFree(world, foe, foe.pos, points[1]))) route.next = 1
    // Somebody may stand on this corner, so he goes on to the next as soon as he can.
    if (route.crowded > 0) points.getOrNull(route.next + 1)?.let { if (isFree(world, foe, foe.pos, it)) route.next++ }
    val corner = points.getOrNull(route.next) ?: return Walk.WALKING
    if (fighting.waits(foe) && !isFree(world, foe, foe.pos, corner)) return Walk.WALKING
    val from = foe.pos
    val height = foe.raised
    val rest = distance(from, corner)
    val turns = rest > NEAR_METRES && fighting[foe].plan != null && abs(turn(foe.heading, headingOf(corner - from))) > SET_OFF_ANGLE
    val walk = when {
        rest <= NEAR_METRES -> Walk.ARRIVED
        turns -> Walk.WALKING
        else -> walkTo(world, foe, corner, speed)
    }
    var halted = false
    if (turns) {
        // Nobody waits in the open until he has turned round. He backs along his way meanwhile.
        face(world, foe, headingOf(corner - from))
        sidestep(world, foe, corner, min(1.0, speed * BACKING * DT / rest))
    } else if (walk == Walk.ARRIVED) {
        // He takes the last bit without turning, so he neither cuts the corner nor stops short.
        halted = !sidestep(world, foe, corner, min(1.0, speed * DT / rest))
    }
    keepApart(world, foe, from, height, corner, route)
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
    val moved = slide(world, from, (corner - from) * share, foe.raised)
    foe.pos = moved.end
    foe.raised = moved.raised
    foe.velocity = (foe.pos - from) * TICKS_PER_SECOND.toDouble()
    return foe.pos != from
}

package app.sherdil.rules

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.min

val CLIMB_TICKS = ceil(0.8 * TICKS_PER_SECOND).toInt()

/** The widest piece he can get over, in metres. */
private const val WIDEST = 2.0

/** A crouched man from his boots to the top of his helmet, in metres. */
private const val CROUCHED = 1.2

/** His middle and the four sides of his body, where his head must not touch a ceiling. */
private val BODY = listOf(Vec2(0.0, 0.0), Vec2(BODY_RADIUS, 0.0), Vec2(-BODY_RADIUS, 0.0), Vec2(0.0, BODY_RADIUS), Vec2(0.0, -BODY_RADIUS))

/** At the end he steps aside this far for other people and no farther, or he would leap over a crowd. */
private const val ASIDE = 4 * BODY_RADIUS

/** The search for room behind the wall goes on in steps of this many metres. */
private const val FARTHER = 0.01

/**
 * One press climbs over low cover when there is room for him behind it. A refusal costs nothing. The stick says which piece,
 * then the cover he hides behind, and otherwise it is the nearest.
 */
internal fun climbWhenAsked(world: World) {
    if (!world.controls.climb || world.lastControls.climb) return
    val soldier = world.soldier
    val action = soldier.action
    if (soldier.hp <= 0.0 || action is Action.Roll || action is Action.Recover || action is Action.Climb) return
    val way = wayOver(world) ?: return
    if (soldier.lockTicks > 0) {
        world.events += Event.Tired
        return
    }
    if (action !is Action.Swap && !freeHands(world)) return
    soldier.shelter?.let { leaveCover(world, it) }
    soldier.action = Action.Climb(CLIMB_TICKS, way)
}

private fun wayOver(world: World): Way? {
    val soldier = world.soldier
    val from = soldier.pos
    if (world.onStair(from, soldier.raised)) return null
    // The way he faces does not count, because he turns towards his target.
    val wish = world.stickHeading ?: soldier.shelter?.heading
    val piece = nearestInReach(world, from, soldier.raised) {
        it.kind.height == CoverHeight.LOW && (wish == null || abs(turn(wish, headingOf(it.frontFrom(from)))) <= HALF_ARC + HAIR)
    } ?: return null
    val front = piece.frontFrom(from)
    val wall = joined(world, piece)
    val near = piece.shape.enter(from, front.x, front.y)
    var far = piece.shape.leave(from, front.x, front.y)
    fun spot() = from + front * (far + BODY_RADIUS)
    while (wall.any { it.shape.gap(spot()) < BODY_RADIUS - HAIR }) far += FARTHER
    if (far - near > WIDEST + HAIR) return null
    val way = Way(piece.id, from, spot(), soldier.stanceAfter)
    // Ground as high as the piece itself is another floor, and he only climbs over things, not up or down.
    val level = (1..CLIMB_TICKS).all { abs(world.terrain.height(way.at(it)) - world.terrain.height(from)) < CoverHeight.LOW.metres - HAIR }
    // Nor does he climb on or off a deck, or past the side of a stair.
    val even = (1..CLIMB_TICKS).all { world.stepTo(from, way.at(it), soldier.raised, stairs = false) == soldier.raised }
    return way.takeIf { level && even && it.free(world, 1) && it.ends(world) }
}

/** The low pieces near him that join this one, directly or through each other. To him they are one wall. */
private fun joined(world: World, piece: Cover): List<Cover> {
    val low = world.grid.around(world.soldier.pos, COVER_REACH + WIDEST + 2 * BODY_RADIUS).filter { it.kind.height == CoverHeight.LOW }
    val wall = mutableListOf(piece)
    var next = 0
    while (next < wall.size) {
        val here = wall[next++]
        for (it in low) if (it !in wall && touching(here.shape, it.shape)) wall += it
    }
    return wall
}

private fun Way.at(step: Int) = between(from, to, min(1.0, step.toDouble() / CLIMB_TICKS))

/**
 * Whether he gets from where he is to the end, starting with this step: nothing high is in the way, beside him or between,
 * and he fits under every ceiling. Whatever is low he gets over. Something high right on top of him does not count, because
 * then he has no side of it to stay on.
 */
private fun Way.free(world: World, next: Int): Boolean {
    val at = world.soldier.pos
    val near = world.grid.around(between(from, to, 0.5), distance(from, to) / 2 + BODY_RADIUS)
    fun Shape.stops(spot: Vec2) = at !in this && (gap(spot) < min(BODY_RADIUS, gap(at)) - HAIR || crossing(at, spot, this) != null)
    fun fits(head: Vec2): Boolean {
        val ceiling = world.terrain.ceiling(head) ?: return true
        val lifted = near.maxOfOrNull { if (it.kind.height == CoverHeight.LOW && head in it.shape) it.kind.height.metres else 0.0 } ?: 0.0
        return lifted + CROUCHED <= ceiling + HAIR
    }
    return (next..CLIMB_TICKS).all { step ->
        val spot = at(step)
        near.none { it.kind.height != CoverHeight.LOW && it.shape.stops(spot) } && BODY.all { fits(spot + it) }
    }
}

/** Whether he has room where it ends. */
private fun Way.ends(world: World) =
    world.holds(to) && !world.crowded(to) && world.grid.around(to, BODY_RADIUS).none { it.shape.gap(to) < BODY_RADIUS - HAIR }

internal fun moveClimb(world: World) {
    val soldier = world.soldier
    val climb = soldier.action as? Action.Climb ?: return
    // Takes away what standOnTop gave him, before the mission says which floor he is on.
    if (soldier.raised == CoverHeight.LOW.metres && world.deckAt(soldier.pos, soldier.raised) == null) soldier.raised = 0.0
    climb.way?.let { follow(world, it, climb) }
    // Turning back or stopping has changed how long he still needs.
    val left = soldier.action?.ticksLeft ?: return
    if (left <= 1) comeClear(world, within = ASIDE, alone = true) || comeClear(world, within = WIDEST + 2 * BODY_RADIUS)
}

/**
 * Takes him one step along his way. When he cannot get to the far side any more he turns back to where he came from, and
 * when he cannot get there either the climb ends where he is.
 */
private fun follow(world: World, planned: Way, begun: Action.Climb) {
    val soldier = world.soldier
    var way = planned
    var left = begun.ticksLeft
    fun next() = CLIMB_TICKS - left + 1
    if (!way.back && !(way.free(world, next()) && way.ends(world))) {
        way = way.copy(from = way.to, to = way.from, back = true)
        left = CLIMB_TICKS - left
    }
    val stuck = way.back && !way.free(world, next())
    val spot = if (stuck) soldier.pos else way.at(next())
    soldier.action = Action.Climb(if (stuck) 1 else left, way)
    soldier.velocity = (spot - soldier.pos) * TICKS_PER_SECOND.toDouble()
    soldier.heading = headingOf(way.to - way.from)
    soldier.pos = spot
}

/**
 * On top of a piece his feet are as high as it is, so everyone sees him and can hit him. This comes after he and the mission
 * have moved him, because a mission may say every tick which floor he is on. That floor stays as it is. On the last tick he
 * gets down, wherever he is.
 *
 * Nothing may put cover where it shuts him in on top of a wall: panels before and behind him on joined pieces leave no way out.
 * Whoever builds the first drop of cover must keep a way out for him and test it.
 */
internal fun standOnTop(world: World) {
    val soldier = world.soldier
    val climb = soldier.action as? Action.Climb ?: return
    if (climb.ticksLeft <= 1 || soldier.raised != 0.0) return
    val onTop = world.grid.along(soldier.pos, soldier.pos).any { it.kind.height == CoverHeight.LOW && soldier.pos in it.shape }
    if (onTop) soldier.raised = CoverHeight.LOW.metres
}

internal fun advanceClimb(world: World) {
    val soldier = world.soldier
    val climb = soldier.action as? Action.Climb ?: return
    if (climb.ticksLeft > 1) soldier.action = climb.copy(ticksLeft = climb.ticksLeft - 1)
    else {
        soldier.action = null
        val then = climb.way?.then ?: Stance.STAND
        if (then != soldier.stance) soldier.change = StanceChange(then, CROUCH_TICKS)
    }
}

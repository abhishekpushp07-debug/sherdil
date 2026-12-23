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
    // A step as high as the piece itself leads to another floor, and he only climbs over things, not up or down.
    val step = abs(world.terrain.height(way.to) - world.terrain.height(from))
    return way.takeIf { step < CoverHeight.LOW.metres - HAIR && it.open(world) }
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

/** Whether nothing high is in the way, he fits under every ceiling, and he has room where it ends. Whatever is low he gets over. */
private fun Way.open(world: World): Boolean {
    val near = world.grid.around(between(from, to, 0.5), distance(from, to) / 2 + BODY_RADIUS)
    fun fits(at: Vec2): Boolean {
        val ceiling = world.terrain.ceiling(at) ?: return true
        val lifted = near.maxOfOrNull { if (it.kind.height == CoverHeight.LOW && at in it.shape) it.kind.height.metres else 0.0 } ?: 0.0
        return lifted + CROUCHED <= ceiling + HAIR
    }
    for (step in 1..CLIMB_TICKS) {
        val spot = between(from, to, step.toDouble() / CLIMB_TICKS)
        if (near.any { it.kind.height != CoverHeight.LOW && it.shape.gap(spot) < min(BODY_RADIUS, it.shape.gap(from)) - HAIR }) return false
        if (!BODY.all { fits(spot + it) }) return false
    }
    fun taken(at: Vec2) = distance(to, at) < 2 * BODY_RADIUS - HAIR
    return world.holds(to) && near.none { it.shape.gap(to) < BODY_RADIUS - HAIR } &&
        world.foes.none { it.hp > 0.0 && taken(it.pos) } && world.civilians.none { taken(it.pos) }
}

internal fun moveClimb(world: World) {
    val climb = world.soldier.action as? Action.Climb ?: return
    climb.way?.let { follow(world, it, climb) }
    // Turning back has changed how long he still needs.
    val left = world.soldier.action?.ticksLeft ?: return
    if (left <= 1) comeClear(world)
}

/** Takes him one step along his way. When the far side is no longer free he turns back to where he came from. */
private fun follow(world: World, planned: Way, begun: Action.Climb) {
    val soldier = world.soldier
    var way = planned
    var climb = begun
    val done = CLIMB_TICKS - climb.ticksLeft
    if (!way.back && !way.open(world)) {
        way = way.copy(from = way.to, to = way.from, back = true)
        climb = Action.Climb(done, way)
        soldier.action = climb
    }
    val step = CLIMB_TICKS - climb.ticksLeft + 1
    val spot = between(way.from, way.to, min(1.0, step.toDouble() / CLIMB_TICKS))
    soldier.velocity = (spot - soldier.pos) * TICKS_PER_SECOND.toDouble()
    soldier.heading = headingOf(way.to - way.from)
    soldier.pos = spot
}

/**
 * On top of a piece his feet are as high as it is, so everyone sees him and can hit him. This comes after he and the mission
 * have moved him, because a mission may say every tick which floor he is on. That floor stays as it is.
 */
internal fun standOnTop(world: World) {
    val soldier = world.soldier
    if (soldier.action !is Action.Climb) return
    val onTop = world.grid.along(soldier.pos, soldier.pos).any { it.kind.height == CoverHeight.LOW && soldier.pos in it.shape }
    if (onTop && soldier.raised == 0.0) soldier.raised = CoverHeight.LOW.metres else if (!onTop) getDown(soldier)
}

/** He only climbs from the ground, so this height came from the piece and not from the mission. */
private fun getDown(soldier: Soldier) {
    if (soldier.raised == CoverHeight.LOW.metres) soldier.raised = 0.0
}

internal fun advanceClimb(world: World) {
    val soldier = world.soldier
    val climb = soldier.action as? Action.Climb ?: return
    if (climb.ticksLeft > 1) soldier.action = climb.copy(ticksLeft = climb.ticksLeft - 1)
    else {
        soldier.action = null
        getDown(soldier)
        val then = climb.way?.then ?: Stance.STAND
        if (then != soldier.stance) soldier.change = StanceChange(then, CROUCH_TICKS)
    }
}

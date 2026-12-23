package app.sherdil.rules

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Half the width of a body in metres. */
const val BODY_RADIUS = 0.35

/** How far the stick must be pushed to walk, to run and to count as full. */
object Stick {
    const val WALK = 0.15
    const val RUN = 0.65
    const val FULL = 0.95

    /** A full push released and repeated within this many ticks means sprint. */
    const val DOUBLE_PUSH_TICKS = 9
}

/** No thinner wall can be jumped when every piece of a move is this short. */
internal const val LONGEST_PIECE = 0.1

/** One push for each side of a corner and a last look that he is clear. */
private const val LOOKS = 3

/** Overlap in metres that only rounding can cause. */
private const val ROUNDING = 1e-12

/** Less than this in one tick counts as standing still. */
private const val STILL_METRES = 0.001

val CROUCH_TICKS = ceil(0.25 * TICKS_PER_SECOND).toInt()
val PRONE_TICKS = ceil(0.6 * TICKS_PER_SECOND).toInt()

/** Turns whatever the stick reported into a push of length 1 or less. */
internal fun readControls(world: World) {
    val asked = world.controls
    val x = asked.mx.takeIf(Double::isFinite) ?: 0.0
    val y = asked.my.takeIf(Double::isFinite) ?: 0.0
    // Scale before squaring, so the largest finite values stay finite.
    val scale = max(1.0, max(abs(x), abs(y)))
    val length = max(1.0, Vec2(x / scale, y / scale).length)
    world.controls = asked.copy(mx = x / scale / length, my = y / scale / length)
}

/** Asking again for the old stance takes the change back. A new wish starts again from the old stance. */
internal fun changeStance(world: World) {
    val soldier = world.soldier
    val wish = world.controls.stance
    if (wish == soldier.stance) soldier.change = null
    else if (wish != null && wish != soldier.change?.to) {
        val low = wish == Stance.PRONE || soldier.stance == Stance.PRONE
        soldier.change = StanceChange(wish, if (low) PRONE_TICKS else CROUCH_TICKS)
    }
    val change = soldier.change ?: return
    if (change.ticksLeft > 1) {
        soldier.change = change.copy(ticksLeft = change.ticksLeft - 1)
        return
    }
    world.events += Event.StanceChanged(soldier.stance, change.to)
    soldier.stance = change.to
    soldier.change = null
}

/** He cannot shoot while he changes stance or sprints. */
val Soldier.handsBusy get() = change != null || gait == Gait.SPRINT

internal fun moveSoldier(world: World) {
    val soldier = world.soldier
    val stick = Vec2(world.controls.mx, world.controls.my)
    val push = stick.length
    val speed = world.pace(world.soldier, chooseGait(world, push))
    val moved = slide(world, soldier.pos, if (speed == 0.0) Vec2(0.0, 0.0) else stick * (speed * DT / push), soldier.raised)
    // Foes look before he aims again, so he keeps facing a man he aims at or watches.
    if (soldier.aim.target == null && soldier.aim.watched == null || soldier.gait == Gait.SPRINT) faceStick(world)
    val change = moved.end - soldier.pos
    soldier.pos = moved.end
    soldier.raised = moved.raised
    soldier.velocity = change * TICKS_PER_SECOND.toDouble()
    soldier.bumped = moved.bumped
    if (change.length < STILL_METRES) soldier.gait = Gait.STILL
    if (soldier.gait == Gait.STILL) return

    soldier.stride += moved.metres
    val stride = Steps.length(soldier.stance, soldier.gait)
    if (soldier.stride < stride) return
    // Changing from long steps to short ones may leave more than one stride, but a foot falls only once.
    soldier.stride %= stride
    val surface = world.terrain.surface(soldier.pos)
    world.events += Event.Step(soldier.id, soldier.pos, surface, stepRadius(soldier.stance, soldier.gait, surface), soldier.raised)
}

internal fun faceStick(world: World) {
    val stick = Vec2(world.controls.mx, world.controls.my)
    if (stick.length >= Stick.WALK) world.soldier.heading = headingOf(stick)
}

/** Sets the gait from the stick and answers with a speed in metres per second. */
private fun chooseGait(world: World, push: Double): Double {
    val soldier = world.soldier
    val upright = soldier.stance == Stance.STAND && soldier.change == null
    val canSprint = upright && soldier.lockTicks <= 0 && soldier.stamina > 0.0
    val full = canSprint && push >= Stick.FULL
    val last = soldier.fullPushTick
    // A thumb passes through the middle on its way out and back, so only a released stick arms the sprint
    // and only easing off straight from a full push ends it.
    if (full) soldier.fullPushTick = world.tick
    else if (!canSprint || last == null || world.tick - last > Stick.DOUBLE_PUSH_TICKS) {
        soldier.fullPushTick = null
        soldier.sprintArmed = false
    } else if (push < Stick.WALK) soldier.sprintArmed = true
    else if (last == world.tick - 1) soldier.sprintArmed = false
    val twice = full && soldier.sprintArmed
    val sprint = canSprint && (world.controls.sprint || twice)
    // Only a new wish to sprint breaks healing off: the button comes down, or the stick goes out while it is down. Until then he walks at most.
    val before = world.lastControls
    val wished = world.controls.sprint && (!before.sprint || Vec2(before.mx, before.my).length < Stick.RUN) || twice && last != world.tick - 1
    if (sprint && wished && push >= Stick.RUN) stopHealing(world)
    soldier.gait = when {
        push < Stick.WALK -> Gait.STILL
        !upright || push < Stick.RUN || soldier.healing || world.onStair(soldier.pos, soldier.raised) -> Gait.WALK
        sprint -> Gait.SPRINT
        else -> Gait.RUN
    }
    val change = soldier.change
    return when {
        soldier.gait == Gait.STILL -> 0.0
        change != null -> min(soldier.stance.row.speed, change.to.row.speed)
        soldier.stance != Stance.STAND -> soldier.stance.row.speed
        soldier.gait == Gait.WALK -> Player.WALK
        soldier.gait == Gait.RUN -> Player.RUN
        else -> Player.SPRINT
    }
}

/** Where a move ended, how much ground it covered, whether anything stood in the way, and how high his feet are now. */
class Moved(val end: Vec2, val metres: Double, val bumped: Boolean, val raised: Double)

/**
 * Moves a body in short pieces, sliding along whatever it touches. It never enters cover or leaves the map.
 * Someone who starts inside cover can walk out, but never deeper. Cover holds him on every floor, so on a roof he bumps
 * into what stands in the room below. Raised is how high his feet are, and only decks change it.
 * A roll passes no stair.
 */
fun slide(world: World, from: Vec2, by: Vec2, raised: Double = 0.0, stairs: Boolean = true): Moved {
    val distance = by.length
    if (distance == 0.0) return Moved(from, 0.0, bumped = false, raised)
    // Being pushed round a corner can carry him farther than he asked, but never twice as far.
    val near = world.grid.around(from, 2 * distance + BODY_RADIUS)
    val pieces = max(1, ceil(distance / LONGEST_PIECE).toInt())
    val piece = by * (1.0 / pieces)
    var at = from
    var metres = 0.0
    var bumped = false
    var height = raised
    val onDecks = world.decks.isNotEmpty()
    // Every piece is measured from where the tick began, so small steps never add up to more than one tread.
    fun footing(start: Vec2, next: Vec2) = world.stepTo(start, next, raised, stairs)?.takeIf { !world.meets(from, start, next, it) }
    repeat(pieces) {
        val start = at
        val aim = keepOnMap(start + piece, world.size)
        var next = keepClear(near, start, aim, world.size)
        if (onDecks && footing(start, next) == null) {
            // Along the edge that stops him only one of the two directions is left.
            next = listOf(Vec2(next.x, start.y), Vec2(start.x, next.y))
                .find { it != start && keepClear(near, start, it, world.size) == it && footing(start, it) != null } ?: start
        }
        if (next != aim) {
            bumped = true
            val step = next - start
            // Nothing may push him back against his own direction.
            if (step.x * piece.x + step.y * piece.y <= 0.0) return Moved(start, metres, bumped, height)
        }
        metres += distance(start, next)
        at = next
        if (onDecks) height = footing(start, next) ?: height
    }
    return Moved(at, metres, bumped, height)
}

/** Leaves the deepest piece first, so the seam between two walls has no corner to catch on. Without room he stays at the start. */
private fun keepClear(near: List<Cover>, start: Vec2, aim: Vec2, size: Size): Vec2 {
    var at = aim
    repeat(LOOKS) {
        var deepest: Shape? = null
        var depth = ROUNDING
        for (piece in near) {
            val into = piece.shape.roomFrom(start) - piece.shape.gapTo(at)
            if (into > depth) {
                depth = into
                deepest = piece.shape
            }
        }
        if (deepest == null) return at
        at = keepOnMap(pushOut(at, start, deepest), size)
    }
    return start
}

/** The room he must keep: half his width, or what little he had if he started inside. */
private fun Shape.roomFrom(start: Vec2) = min(BODY_RADIUS, gapTo(start))

/** Metres from the outline to a point, negative inside. */
private fun Shape.gapTo(at: Vec2): Double = when (this) {
    is Shape.Circle -> sqrt((at.x - x) * (at.x - x) + (at.y - y) * (at.y - y)) - r
    is Shape.Box -> {
        val across = max(x - at.x, at.x - (x + w))
        val along = max(y - at.y, at.y - (y + h))
        if (across > 0.0 && along > 0.0) sqrt(across * across + along * along) else max(across, along)
    }
}

private fun keepOnMap(at: Vec2, size: Size) = Vec2(keepIn(at.x, size.w), keepIn(at.y, size.h))

private fun keepIn(position: Double, size: Double) =
    if (size < 2 * BODY_RADIUS) size / 2 else position.coerceIn(BODY_RADIUS, size - BODY_RADIUS)

private fun pushOut(at: Vec2, start: Vec2, shape: Shape): Vec2 {
    val room = shape.roomFrom(start)
    return when (shape) {
        is Shape.Box -> pushOutOfBox(at, start, shape, room)
        is Shape.Circle -> pushOutOfCircle(at, start, shape, room)
    }
}

private fun pushOutOfBox(at: Vec2, start: Vec2, box: Shape.Box, room: Double): Vec2 {
    val right = box.x + box.w
    val bottom = box.y + box.h
    val edge = Vec2(at.x.coerceIn(box.x, right), at.y.coerceIn(box.y, bottom))
    val away = at - edge
    val gap = away.length
    if (gap > 0.0) return edge + away * (room / gap)

    // The centre is inside, so he leaves by the side he came from. The far side of a thin wall may be nearer.
    val nearest = min(min(start.x - box.x, right - start.x), min(start.y - box.y, bottom - start.y))
    return when (nearest) {
        start.x - box.x -> at.copy(x = box.x - room)
        right - start.x -> at.copy(x = right + room)
        start.y - box.y -> at.copy(y = box.y - room)
        else -> at.copy(y = bottom + room)
    }
}

/** Keeps the sideways part of the step and stops the inward part at the near arc. */
private fun pushOutOfCircle(at: Vec2, start: Vec2, circle: Shape.Circle, room: Double): Vec2 {
    val centre = Vec2(circle.x, circle.y)
    val radius = circle.r + room
    val now = at - centre
    val before = start - centre
    val out = before * (1.0 / before.length)
    val sideways = out.x * now.y - out.y * now.x
    val outward = sqrt(max(0.0, radius * radius - sideways * sideways))
    return Vec2(centre.x + out.x * outward - out.y * sideways, centre.y + out.y * outward + out.x * sideways)
}

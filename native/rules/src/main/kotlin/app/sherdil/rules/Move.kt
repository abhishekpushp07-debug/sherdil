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
private const val LONGEST_PIECE = 0.1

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
    val speed = chooseGait(world, push)
    val moved = slide(world, soldier.pos, if (speed == 0.0) Vec2(0.0, 0.0) else stick * (speed * DT / push))
    if (speed > 0.0) soldier.heading = headingOf(stick)
    val change = moved.end - soldier.pos
    soldier.pos = moved.end
    soldier.velocity = change * TICKS_PER_SECOND.toDouble()
    soldier.bumped = moved.bumped
    if (change.length < STILL_METRES) soldier.gait = Gait.STILL
    if (soldier.gait == Gait.STILL) return

    soldier.stride += moved.metres
    val stride = Steps.length(soldier.stance, soldier.gait)
    while (soldier.stride >= stride) {
        soldier.stride -= stride
        val surface = world.terrain.surface(soldier.pos)
        world.events += Event.Step(soldier.id, soldier.pos, surface, Steps.noise(soldier.stance, soldier.gait) * surface.loudness)
    }
}

/** Sets the gait from the stick and answers with a speed in metres per second. */
private fun chooseGait(world: World, push: Double): Double {
    val soldier = world.soldier
    val wish = world.controls.stance
    val upright = soldier.stance == Stance.STAND && soldier.change == null
    val canSprint = upright && (wish == null || wish == Stance.STAND) && soldier.lockTicks <= 0 && soldier.stamina > 0.0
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
    val sprint = canSprint && (world.controls.sprint || full && soldier.sprintArmed)
    soldier.gait = when {
        push < Stick.WALK -> Gait.STILL
        !upright || push < Stick.RUN -> Gait.WALK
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

/** Where a move ended, how much ground it covered and whether anything stood in the way. */
class Moved(val end: Vec2, val metres: Double, val bumped: Boolean)

/** Moves a body in short pieces, sliding along whatever it touches. It never ends inside cover or off the map. */
fun slide(world: World, from: Vec2, by: Vec2): Moved {
    val distance = by.length
    if (distance == 0.0) return Moved(from, 0.0, bumped = false)
    val pieces = max(1, ceil(distance / LONGEST_PIECE).toInt())
    val piece = by * (1.0 / pieces)
    var at = from
    var metres = 0.0
    var bumped = false
    repeat(pieces) {
        val start = at
        val aim = keepOnMap(start + piece, world.size)
        var next = aim
        // Two passes settle a corner of two pieces.
        repeat(2) { for (cover in world.cover) next = pushOut(next, start, cover.shape) }
        if (next != keepOnMap(next, world.size)) return Moved(start, metres, bumped = true)
        if (next != aim) bumped = true
        metres += distance(start, next)
        at = next
    }
    return Moved(at, metres, bumped)
}

private fun keepOnMap(at: Vec2, size: Size) = Vec2(keepIn(at.x, size.w), keepIn(at.y, size.h))

private fun keepIn(position: Double, size: Double) =
    if (size < 2 * BODY_RADIUS) size / 2 else position.coerceIn(BODY_RADIUS, size - BODY_RADIUS)

private fun pushOut(at: Vec2, start: Vec2, shape: Shape) = when (shape) {
    is Shape.Box -> pushOutOfBox(at, shape)
    is Shape.Circle -> pushOutOfCircle(at, start, shape)
}

private fun pushOutOfBox(at: Vec2, box: Shape.Box): Vec2 {
    val right = box.x + box.w
    val bottom = box.y + box.h
    val edge = Vec2(at.x.coerceIn(box.x, right), at.y.coerceIn(box.y, bottom))
    val away = at - edge
    val gap = away.length
    if (gap >= BODY_RADIUS) return at
    if (gap > 0.0) return edge + away * (BODY_RADIUS / gap)

    // The centre is inside, so the closest edge says which way is out.
    val nearest = min(min(at.x - box.x, right - at.x), min(at.y - box.y, bottom - at.y))
    return when (nearest) {
        at.x - box.x -> at.copy(x = box.x - BODY_RADIUS)
        right - at.x -> at.copy(x = right + BODY_RADIUS)
        at.y - box.y -> at.copy(y = box.y - BODY_RADIUS)
        else -> at.copy(y = bottom + BODY_RADIUS)
    }
}

/** Keeps the sideways part of the step and stops the inward part at the near arc. */
private fun pushOutOfCircle(at: Vec2, start: Vec2, circle: Shape.Circle): Vec2 {
    if (at == start) return at
    val centre = Vec2(circle.x, circle.y)
    val radius = circle.r + BODY_RADIUS
    val now = at - centre
    if (now.length >= radius) return at
    val before = start - centre
    val distance = before.length
    if (distance == 0.0) return at
    val out = before * (1.0 / distance)
    val sideways = out.x * now.y - out.y * now.x
    val outward = sqrt(max(0.0, radius * radius - sideways * sideways))
    return Vec2(centre.x + out.x * outward - out.y * sideways, centre.y + out.y * outward + out.x * sideways)
}

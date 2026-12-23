package app.sherdil.ai.minds

import app.sherdil.rules.DT
import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.pace
import app.sherdil.rules.plus
import app.sherdil.rules.slide
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sign

/** How one tick of a walk went. */
enum class Walk { WALKING, ARRIVED, STUCK }

/** Brings a foe one tick closer to a place, at so many metres per second. A path finder can stand in for [walkTo]. */
typealias Walker = (World, Foe, Vec2, Double) -> Walk

/** Every walk of a mind goes through here, so nobody is faster than his kind can be. */
internal fun Walker.go(world: World, foe: Foe, to: Vec2, speed: Double) = this(world, foe, to, min(speed, foe.kind.speed))

/**
 * How a walk is going: metres gained on the goal, and ticks spent, since the last sign of progress. At is where the
 * last step left him, so a man who stands elsewhere begins anew. Around is a spot beside something in his way.
 */
internal data class Progress(
    val to: Vec2, val at: Vec2, val gained: Double = 0.0, val ticks: Int = 0, val around: Vec2? = null, val arrived: Boolean = false,
) {
    fun digest(into: Digest) = with(into) {
        add(to)
        add(at)
        add(gained)
        add(ticks)
        addOptional(around) { add(it) }
        add(arrived)
    }
}

internal const val ARRIVAL_METRES = 0.3
private const val STUCK_METRES = 0.2
private const val STUCK_TICKS = 3 * TICKS_PER_SECOND

/** A goal that shifts by more than this in one tick is another goal. A man he follows never moves so fast. */
private const val NEW_GOAL_METRES = 0.5

/** This close to a place he stands on it. */
internal const val ON_IT_METRES = 0.001

/** A step that is cut to less than this share of its length is blocked. */
private const val BLOCKED_SHARE = 0.5

/** He looks for a way round only so far to each side. Anything wider is a wall. */
private const val ASIDE_STEPS = 10
private const val ASIDE_STEP_METRES = 0.1

/** He steps so far back first, or the corner he touches hides the way past it. */
private const val BACK_METRES = 0.2

/** The way ahead must be free for this far before he goes round. */
private const val AHEAD_METRES = 0.3

/** Ticks between two looks for a way round. */
private const val ASIDE_EVERY = 10

/** Radians a second. A machine gunner is so slow that the soldier can walk round behind him. */
private const val TURN = 4 * PI / 3
private const val MACHINEGUN_TURN = PI / 3

/** He sets off once he faces his way to within 20 degrees, so he never walks backwards. */
private const val SET_OFF_ANGLE = PI / 9

internal val AT_REST = Vec2(0.0, 0.0)

/** How far his kind turns in one tick. */
internal val Foe.turnPerTick get() = (if (kind == FoeKind.MACHINEGUN) MACHINEGUN_TURN else TURN) * DT

/** Turns him towards a heading for one tick, at half his speed while rounds keep him down. Of several calls in one tick the last one counts. */
fun face(world: World, foe: Foe, heading: Double) {
    val mind = Minds.of(world)[foe]
    val from = if (mind.thoughtTick == world.tick) mind.began else foe.heading
    val rest = turn(from, heading)
    val most = foe.turnPerTick * if (mind.pinned || mind.slowed) 0.5 else 1.0
    foe.heading = if (abs(rest) <= most) heading else from + sign(rest) * most
}

/**
 * Walks straight towards a place for one tick. He turns at a human rate, looks where he walks, slides along whatever he
 * touches and goes round a crate or a tree. ARRIVED means within 0.3 m. STUCK means less than 0.2 m of progress in 3 s
 * of walking, and the next call then tries afresh.
 */
fun walkTo(world: World, foe: Foe, to: Vec2, speed: Double): Walk {
    val mind = mindOf(world, foe)
    val from = foe.pos
    val before = distance(from, to)
    foe.velocity = AT_REST
    var progress = mind.progress
    // He stays where he arrived, so he does not shuffle about for the last few centimetres.
    if (progress != null && progress.arrived && progress.to == to && before <= ARRIVAL_METRES) return Walk.ARRIVED
    if (progress == null || progress.arrived || progress.at != from || distance(progress.to, to) > NEW_GOAL_METRES) {
        progress = Progress(to, from)
    }

    var around = progress.around?.takeIf { distance(from, it) > ON_IT_METRES }
    val way = (around ?: to) - from
    val length = way.length
    var blocked = false
    var ready = true
    if (length > 0.0) {
        val step = min(world.pace(foe, speed) * DT, length)
        val moved = slide(world, from, way * (step / length), foe.raised)
        val end = moved.end
        blocked = distance(from, end) < step * BLOCKED_SHARE
        val heading = headingOf(if (blocked) way else end - from)
        face(world, foe, mind.guard ?: heading)
        ready = mind.guard != null || abs(turn(foe.heading, heading)) <= SET_OFF_ANGLE
        if (ready && !blocked) {
            foe.pos = end
            foe.raised = moved.raised
            foe.velocity = (end - from) * TICKS_PER_SECOND.toDouble()
        }
        // Until he has turned he cannot tell what is in his way.
        blocked = blocked && ready
        if (blocked) around = if (around == null && progress.ticks % ASIDE_EVERY == 0) wayRound(world, from, way * (1 / length)) else null
    }

    // Measured against this tick's goal, so a goal that moves away does not hide that he walks well.
    val left = distance(foe.pos, to)
    // He walks right onto the place, and stops short of it only where something is in the way.
    val arrived = left < ON_IT_METRES || blocked && left <= ARRIVAL_METRES
    val gained = progress.gained + before - left
    // A slow man who still turns round is not stuck.
    val ticks = if (ready) progress.ticks + 1 else progress.ticks
    mind.progress = when {
        arrived -> Progress(to, foe.pos, arrived = true)
        gained >= STUCK_METRES -> Progress(to, foe.pos, around = around)
        ticks >= STUCK_TICKS -> null
        else -> Progress(to, foe.pos, gained, ticks, around)
    }
    return when {
        arrived -> Walk.ARRIVED
        mind.progress == null -> Walk.STUCK
        else -> Walk.WALKING
    }
}

/** The nearest spot to his right or left from which the way ahead is free, or null in front of a wall. */
private fun wayRound(world: World, from: Vec2, ahead: Vec2): Vec2? {
    fun free(at: Vec2) = fits(at, world.size, world.cover.asSequence().map { it.shape })
    val back = from - ahead * BACK_METRES
    var right = true
    var left = true
    for (step in 1..ASIDE_STEPS) {
        val aside = Vec2(-ahead.y, ahead.x) * (step * ASIDE_STEP_METRES)
        right = right && free(back + aside)
        if (right && free(from + aside + ahead * AHEAD_METRES)) return back + aside
        left = left && free(back - aside)
        if (left && free(from - aside + ahead * AHEAD_METRES)) return back - aside
    }
    return null
}

package app.sherdil.ai.minds

import app.sherdil.rules.DT
import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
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

/** How a walk is going: metres gained on the goal, and ticks spent, since the last sign of progress. */
internal data class Progress(val to: Vec2, val gained: Double, val ticks: Int, val tick: Long, val arrived: Boolean) {
    fun digest(into: Digest) = with(into) {
        add(to)
        add(gained)
        add(ticks)
        add(tick)
        add(arrived)
    }
}

private const val ARRIVAL_METRES = 0.3
private const val STUCK_METRES = 0.2
private const val STUCK_TICKS = 3 * TICKS_PER_SECOND

/** A goal that shifts by more than this in one tick is another goal. A man he follows never moves so fast. */
private const val NEW_GOAL_METRES = 0.5

/** Less than this in one tick is no progress. */
private const val HALTED_METRES = 0.001

/** Half a turn takes a second. */
private const val TURN_PER_TICK = PI / TICKS_PER_SECOND

/** He sets off once he faces his way to within 20 degrees, so he never walks backwards. */
private const val SET_OFF_ANGLE = PI / 9

internal val AT_REST = Vec2(0.0, 0.0)

/** Turns him towards a heading for one tick. */
internal fun face(foe: Foe, heading: Double) {
    val rest = turn(foe.heading, heading)
    foe.heading = if (abs(rest) <= TURN_PER_TICK) heading else foe.heading + sign(rest) * TURN_PER_TICK
}

/**
 * Walks straight towards a place for one tick, turning at a human rate and sliding along whatever is in the way.
 * ARRIVED means within 0.3 m. STUCK means less than 0.2 m of progress in 3 s, and the next call then tries afresh.
 */
fun walkTo(world: World, foe: Foe, to: Vec2, speed: Double): Walk {
    val mind = mindOf(world, foe)
    val before = distance(foe.pos, to)
    var progress = mind.progress
    foe.velocity = AT_REST
    // He stays where he arrived, so he does not shuffle about for the last few centimetres.
    if (progress != null && progress.arrived && progress.to == to && before <= ARRIVAL_METRES) return Walk.ARRIVED
    if (progress == null || progress.arrived || world.tick - progress.tick > 1 || distance(progress.to, to) > NEW_GOAL_METRES) {
        progress = Progress(to, gained = 0.0, ticks = 0, tick = world.tick, arrived = false)
    }

    var tried = false
    if (before > 0.0) {
        val way = to - foe.pos
        face(foe, headingOf(way))
        if (abs(turn(foe.heading, headingOf(way))) <= SET_OFF_ANGLE) {
            tried = true
            val from = foe.pos
            foe.pos = slide(world, from, way * (min(speed * DT, before) / before)).end
            foe.velocity = (foe.pos - from) * TICKS_PER_SECOND.toDouble()
        }
    }

    // Measured against this tick's goal, so a goal that moves away does not hide that he walks well.
    val left = distance(foe.pos, to)
    val gain = before - left
    val gained = progress.gained + gain
    val ticks = progress.ticks + 1
    // He walks right onto the place, and stops short of it only where something is in the way.
    val arrived = left < HALTED_METRES || tried && left <= ARRIVAL_METRES && gain < HALTED_METRES
    mind.progress = when {
        arrived -> Progress(to, 0.0, 0, world.tick, arrived = true)
        gained >= STUCK_METRES -> Progress(to, 0.0, 0, world.tick, arrived = false)
        ticks >= STUCK_TICKS -> null
        else -> Progress(to, gained, ticks, world.tick, arrived = false)
    }
    return when {
        arrived -> Walk.ARRIVED
        mind.progress == null -> Walk.STUCK
        else -> Walk.WALKING
    }
}

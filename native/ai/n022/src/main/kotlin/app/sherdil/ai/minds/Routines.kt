package app.sherdil.ai.minds

import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Routine
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.World
import app.sherdil.rules.hostile
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** Metres per second of a man who suspects nothing. */
private const val CALM_SPEED = 1.4

/** Seconds at each point, from "unaware.does" in design2/enemies.json: a pehredar pauses 4 s and a dhaava 2 s. */
private const val PAUSE = 4.0
private const val DHAAVA_PAUSE = 2.0

/** How far he looks to each side. */
private const val LOOK_ANGLE = PI / 4

/** Remembers where he began. It happens before anything can move him, and only once. */
internal fun settle(foe: Foe, mind: Mind) {
    if (mind.route.isNotEmpty()) return
    val routine = foe.routine
    mind.route = if (routine is Routine.Patrol && routine.points.isNotEmpty()) routine.points else listOf(foe.pos)
    mind.facing = foe.heading
}

/** One tick of his job. */
internal fun work(world: World, foe: Foe, mind: Mind, walker: Walker) {
    val usual = if (foe.kind == FoeKind.DHAAVA) DHAAVA_PAUSE else PAUSE
    when (val duty = mind.duty) {
        null -> if (foe.routine is Routine.Patrol) patrol(world, foe, mind, walker, usual) else stand(world, foe, mind, walker)
        is Duty.Patrol -> patrol(world, foe, mind, walker, duty.pause ?: usual)
        else -> stand(world, foe, mind, walker)
    }
}

/** One calm step towards the point of his route. */
private fun stroll(world: World, foe: Foe, mind: Mind, walker: Walker): Walk {
    val walk = walker(world, foe, mind.route[mind.leg], CALM_SPEED)
    // He turns on the spot before he sets off, and that is not walking.
    hold(foe, mind, if (foe.velocity == AT_REST) Pose.STAND else Pose.WALK)
    return walk
}

private fun stand(world: World, foe: Foe, mind: Mind, walker: Walker) {
    if (!mind.there) {
        mind.there = stroll(world, foe, mind, walker) != Walk.WALKING
        return
    }
    hold(foe, mind, Pose.STAND)
    face(foe, mind.facing)
}

private fun patrol(world: World, foe: Foe, mind: Mind, walker: Walker, pause: Double) {
    if (!mind.there) {
        val walk = stroll(world, foe, mind, walker)
        if (walk == Walk.WALKING) return
        if (walk == Walk.STUCK && !mind.balked) {
            // One blocked point costs him that point. After two in a row he rests, so he does not push at walls all day.
            nextLeg(mind)
            mind.balked = true
            return
        }
        mind.there = true
        // Someone may have moved him in the middle of a look round. Then he finishes that one.
        if (mind.ticksLeft == null) mind.facing = foe.heading
        return
    }
    hold(foe, mind, Pose.STAND)
    val ticks = (pause * TICKS_PER_SECOND).roundToInt()
    val waits = mind.waits { ticks }
    if (ticks > 0) face(foe, mind.facing + sweep(ticks - mind.ticksLeft!!, ticks))
    if (!waits) nextLeg(mind)
}

private fun nextLeg(mind: Mind) {
    mind.leg = (mind.leg + 1) % mind.route.size
    mind.there = false
    mind.balked = false
    mind.ticksLeft = null
}

/** One look to the right, one to the left and back to the middle. */
private fun sweep(tick: Int, ticks: Int) = LOOK_ANGLE * sin(2 * PI * tick / ticks)

/**
 * Lets a calm man who is far away go on with his job for so many ticks at once, on the same path and with the same
 * stops as if he were near. It reports nothing and uses no chance.
 */
fun walkRoutine(world: World, foe: Foe, ticks: Int, walker: Walker = ::walkTo) {
    val mind = Minds.of(world)[foe]
    if (!foe.hostile || mind.out || mind.state != State.Routine) return
    val own = mindOf(world, foe)
    settle(foe, own)
    repeat(ticks) {
        foe.velocity = AT_REST
        work(world, foe, own, walker)
    }
}

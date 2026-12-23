package app.sherdil.ai.minds

import app.sherdil.ai.senses.Sense
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Routine
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Metres per second of a man who suspects nothing. */
private const val CALM_SPEED = 1.4

/** Seconds at each point, from "unaware.does" in design2/enemies.json: a pehredar pauses 4 s and a dhaava 2 s. */
private const val PAUSE = 4.0
private const val DHAAVA_PAUSE = 2.0

/** How far he looks to each side. */
private const val LOOK_ANGLE = PI / 4

/** A sleeper needs 1.5 s to wake before he stands. */
private const val RISE_TICKS = 3 * TICKS_PER_SECOND / 2

/** A man at a post looks to both sides once in 6 s. */
private const val SWEEP_TICKS = 6 * TICKS_PER_SECOND

/** Remembers where he began. It happens before anything can move him, and only once. */
internal fun settle(world: World, foe: Foe, mind: Mind) {
    if (mind.route.isNotEmpty()) return
    val routine = foe.routine
    if (routine !is Routine.Patrol || routine.points.isEmpty()) return mind.stand(foe, foe.pos)
    // All men of one beat get their lanes together, so it does not matter which of them is near first.
    val minds = Minds.own(world)
    val men = world.foes.filter { it.routine == routine && minds[it].duty == null }.sortedBy { it.id }
    val lanes = men.map { minds[it].route }.filter { it.size == routine.points.size }.toMutableList()
    for (man in men) {
        val his = minds.own(man)
        if (his.route.isNotEmpty()) continue
        if (his.walkLane(man, routine.points, lanes, world, emptyList())) lanes += his.route else his.stand(man, man.pos)
    }
}

/** He stays at this place and looks the way he looks now. */
internal fun Mind.stand(foe: Foe, at: Vec2) {
    route = listOf(at)
    facing = foe.heading
}

/** One tick of his job. */
internal fun work(world: World, foe: Foe, mind: Mind, sense: Sense, walker: Walker) {
    val usual = if (foe.kind == FoeKind.DHAAVA) DHAAVA_PAUSE else PAUSE
    when (val duty = mind.duty) {
        null -> if (foe.routine is Routine.Patrol) patrol(world, foe, mind, walker, usual) else stay(world, foe, mind, walker, Pose.STAND)
        is Duty.Patrol -> patrol(world, foe, mind, walker, duty.pause ?: usual)
        is Duty.Post -> watch(world, foe, mind, walker)
        is Duty.Sleep -> sleep(world, foe, mind, sense, walker)
        is Duty.Fire -> stay(world, foe, mind, walker, Pose.WARM)
        is Duty.Work -> stay(world, foe, mind, walker, Pose.WORK)
        is Duty.Chat -> chat(world, foe, mind, sense, duty, walker)
        Duty.Stand -> stay(world, foe, mind, walker, Pose.STAND)
    }
}

/** One calm step towards a place. */
internal fun stroll(world: World, foe: Foe, mind: Mind, to: Vec2, walker: Walker): Walk {
    val walk = walker.go(world, foe, to, CALM_SPEED)
    // He turns on the spot before he sets off, and that is not walking.
    hold(foe, mind, if (foe.velocity == AT_REST) Pose.STAND else Pose.WALK)
    return walk
}

/** Whether he has taken his place. While he has not, this walks him there for one tick. */
private fun settled(world: World, foe: Foe, mind: Mind, walker: Walker): Boolean {
    // A man who sits at his fire already does not have to get up first.
    if (!mind.there && distance(foe.pos, mind.route[mind.leg]) > ON_IT_METRES) {
        mind.there = stroll(world, foe, mind, mind.route[mind.leg], walker) != Walk.WALKING
        return false
    }
    mind.there = true
    return true
}

/** He stays at his place and looks one way. The pose is for a man who could get there. */
internal fun stay(world: World, foe: Foe, mind: Mind, walker: Walker, pose: Pose) {
    if (!settled(world, foe, mind, walker)) return
    face(world, foe, mind.facing)
    // He turns on his feet and only then sits down.
    val ready = foe.heading == mind.facing && distance(foe.pos, mind.route[mind.leg]) <= ARRIVAL_METRES
    hold(foe, mind, if (ready) pose else Pose.STAND)
}

/** He is blind only while he lies on his bed. On the way there he sees like anyone else. */
private fun sleep(world: World, foe: Foe, mind: Mind, sense: Sense, walker: Walker) {
    // Someone may have moved him while he was far away.
    if (distance(foe.pos, mind.route.single()) > ON_IT_METRES) getUp(mind, sense)
    stay(world, foe, mind, walker, Pose.LIE)
    if (mind.pose != Pose.LIE) return
    sense.asleep = true
    mind.rise = RISE_TICKS + 1
}

/** Ends the sleep of a man whom his own duty laid down, and of nobody else. */
internal fun getUp(mind: Mind, sense: Sense) {
    if (mind.rise == 0) return
    mind.rise = 0
    sense.asleep = false
}

/**
 * A sleeper who has a reason to get up lies there for a moment, still blind, and then stands. This answers true while
 * that goes on, so that he does nothing else.
 */
internal fun wakes(foe: Foe, mind: Mind, sense: Sense): Boolean {
    if (mind.rise == 0 || mind.state == State.Routine && mind.duty is Duty.Sleep) return false
    if (mind.rise > 1) mind.rise-- else getUp(mind, sense)
    hold(foe, mind, if (mind.rise > 0) Pose.LIE else Pose.STAND)
    return true
}

internal fun watch(world: World, foe: Foe, mind: Mind, walker: Walker) {
    if (!settled(world, foe, mind, walker)) return
    hold(foe, mind, Pose.STAND)
    val more = mind.waits { SWEEP_TICKS }
    face(world, foe, mind.facing + sweep(foe, SWEEP_TICKS - mind.ticksLeft!!, SWEEP_TICKS))
    if (!more) mind.ticksLeft = null
}

private fun patrol(world: World, foe: Foe, mind: Mind, walker: Walker, pause: Double) {
    if (!mind.there) {
        val walk = stroll(world, foe, mind, mind.entry ?: mind.route[mind.leg], walker)
        if (walk == Walk.WALKING) return
        if (mind.entry != null) {
            mind.entry = null
            return
        }
        if (walk == Walk.STUCK && !mind.balked) {
            // One blocked point costs him that point. After two in a row he rests, so he does not push at walls all day.
            nextLeg(foe, mind)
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
    if (ticks > 0) face(world, foe, mind.facing + sweep(foe, ticks - mind.ticksLeft!!, ticks))
    if (!waits) nextLeg(foe, mind)
}

private fun nextLeg(foe: Foe, mind: Mind) {
    mind.leg = (mind.leg + 1) % mind.route.size
    // With one point he is there already. A new start would make each look begin where the last one ended.
    mind.there = distance(foe.pos, mind.route[mind.leg]) <= ON_IT_METRES
    mind.balked = false
    mind.ticksLeft = null
}

/**
 * One look to the right, one to the left and back to the middle. In a short time, or when he turns slowly, he looks less
 * far aside, so that he can follow it and ends in the middle.
 */
internal fun sweep(foe: Foe, tick: Int, ticks: Int) = min(LOOK_ANGLE, foe.turnPerTick * ticks / (2 * PI)) * sin(2 * PI * tick / ticks)

/**
 * Lets a calm man who is far away go on with his job for so many ticks at once, on the same path and with the same
 * stops as if he were near. It reports nothing and uses no chance.
 */
fun walkRoutine(world: World, foe: Foe, ticks: Int, walker: Walker = ::walkTo) {
    val mind = Minds.of(world)[foe]
    if (!foe.hostile || mind.out || mind.state != State.Routine) return
    val own = mindOf(world, foe)
    val sense = Senses.of(world)[foe]
    settle(world, foe, own)
    // He has lived these ticks, so he misses none when he is near again.
    own.thoughtTick += ticks
    repeat(ticks) {
        own.began = foe.heading
        foe.velocity = AT_REST
        if (!wakes(foe, own, sense)) work(world, foe, own, sense, walker)
    }
}

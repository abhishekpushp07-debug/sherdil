package app.sherdil.ai.pressure

import app.sherdil.ai.fight.Avoid
import app.sherdil.ai.fight.fighterOf
import app.sherdil.ai.fight.followPath
import app.sherdil.ai.minds.Walk
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.SquadRole
import app.sherdil.rules.Steps
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.loudness
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs

/** The soldier must turn farther than this before a man who fights from the front looks for a way again. */
private const val GLANCE = PI / 12

/** Between these distances from the soldier, in metres, a place at his side stays good when he moves. */
private const val NEAREST_SIDE = 5.0
private const val FARTHEST_SIDE = 15.0

/** A running man takes two steps in so many ticks, which is one each 0.35 seconds. */
private const val TWO_STEPS_TICKS = 21

/** Whoever has run after a soldier who keeps moving for this long without a shot, about 100 m, gives it up. */
private const val LONGEST_RUN = 20 * TICKS_PER_SECOND

/** If he gets no shot from where he is in this time either, he runs again. */
private const val LONGEST_WAIT = 5 * TICKS_PER_SECOND

/** He has come round and sees the soldier for the first time from there. */
data class Yell(val who: Long, val at: Vec2) : Event

/**
 * One man's way round the soldier: the front he plans by, the place he runs to, and whether he runs. He does not once he
 * has been there. Without a goal he fights from the front, because he was fired at on his way, ran too long, or finds no place at the side.
 */
internal data class Flank(
    val front: Avoid, val goal: Vec2?, val runs: Boolean = goal != null,
    /** So long he has run since his last shot, and then waited for one. */
    val ticks: Int = 0,
    val yelled: Boolean = false,
) {
    fun digest(into: Digest) = with(into) {
        add(front.at)
        add(front.heading)
        add(goal != null)
        goal?.let { add(it) }
        add(runs)
        add(ticks)
        add(yelled)
    }

    /** Good as long as his place still lies at the soldier's side, or, without a goal, until he knows that the soldier moved or turned. */
    fun suits(now: Avoid): Boolean {
        val same = distance(front.at, now.at) <= SAME_PLACE
        if (goal == null) return same && abs(turn(front.heading, now.heading)) <= GLANCE
        return same || distance(goal, now.at) in NEAREST_SIDE..FARTHEST_SIDE && !inFrontArc(now.at, front.heading, goal)
    }
}

/** What he does in the fight: what his squad wants, or else what his kind does. */
internal fun role(world: World, foe: Foe) = fighterOf(world, foe).role ?: foe.kind.squad

/** Every man whose part it is runs round to the side of the place where he remembers the soldier, and fights from there. */
internal fun goRound(world: World) {
    val flanks = Pressure.of(world).flanks
    flanks -= flanks.keys - world.foes.map { it.id }.toSet()
    for (foe in world.foes.sortedBy { it.id }) {
        val old = flanks[foe.id]?.let { if (world.events.any { e -> e is Event.Shot && e.who == foe.id }) it.copy(ticks = 0) else it }
        if (role(world, foe) != SquadRole.FLANK) {
            // His squad needs him elsewhere, so he stops, and the fight finds him cover where he is.
            if (old != null) {
                flanks -= foe.id
                fightHere(world, foe)
            }
            continue
        }
        val flank = plan(world, foe, old)?.yell(world, foe)
        if (flank == null) flanks -= foe.id else flanks[foe.id] = flank
        val fighter = fighterOf(world, foe)
        fighter.avoid = flank?.takeIf { it.goal != null }?.front
        val goal = flank?.goal?.takeIf { flank.runs } ?: continue
        keep(world, foe)
        // The search or the fight has moved him already in this tick.
        if (old?.runs != true) continue
        val walk = followPath(world, foe, goal, foe.kind.speed)
        if (walk == Walk.WALKING) {
            flanks[foe.id] = flank.step(world, foe)
            if (flank.ticks + 1 >= LONGEST_RUN) breakOff(world, foe)
            continue
        }
        flanks[foe.id] = flank.copy(goal = goal.takeIf { walk == Walk.ARRIVED }, runs = false)
        // The cover he had is far away now.
        fighter.spot = null
    }
}

/** Any cover near him will do, because what he had is far away now. */
private fun fightHere(world: World, foe: Foe) {
    fighterOf(world, foe).avoid = null
    fighterOf(world, foe).spot = null
}

/** He runs no farther. */
private fun breakOff(world: World, foe: Foe) {
    val flanks = Pressure.of(world).flanks
    flanks[foe.id] = flanks.getValue(foe.id).copy(goal = null, runs = false)
    fightHere(world, foe)
}

/** A hit or a round close by ends a run. Where the soldier looks does not. */
internal fun stopRunners(world: World) {
    for ((who, flank) in Pressure.of(world).flanks.toList()) {
        if (flank.runs && isStartled(world, who)) world.foe(who)?.let { breakOff(world, it) }
    }
}

/** Once he sees the soldier from the side he gives himself away. */
private fun Flank.yell(world: World, foe: Foe): Flank {
    if (yelled || !Senses.of(world)[foe].seesNow || inFrontArc(front.at, front.heading, foe.pos)) return this
    world.events += Yell(foe.id, foe.pos)
    return copy(yelled = true)
}

/** The soldier can hear him run. */
private fun Flank.step(world: World, foe: Foe): Flank {
    if ((ticks + 1) * 2 / TWO_STEPS_TICKS > ticks * 2 / TWO_STEPS_TICKS) {
        val surface = world.terrain.surface(foe.pos)
        world.events += Event.Step(foe.id, foe.pos, surface, Steps.RUN_NOISE * surface.loudness)
    }
    return copy(ticks = ticks + 1)
}

/** What he does now: the old plan while it is good, or a new one. Null when he does not go round at all. */
private fun plan(world: World, foe: Foe, old: Flank?): Flank? {
    val front = remembered(world, foe) ?: return null
    if (old != null && old.ticks in LONGEST_RUN until LONGEST_RUN + LONGEST_WAIT) return old.copy(front = front, ticks = old.ticks + 1)
    val waited = old != null && old.ticks >= LONGEST_RUN
    if (old != null && !waited && old.suits(front)) return old
    if (Pressure.of(world).hold || fighterOf(world, foe).holds) return old
    // A man who was stopped waits until the soldier looks elsewhere. Out of the dark only a shot from another place can tell him.
    val heardElsewhere = old != null && front == Pressure.of(world).shots[foe.id]?.front && distance(old.front.at, front.at) > SAME_PLACE
    if (old != null && old.goal == null && !waited && !heardElsewhere && inFrontArc(front.at, front.heading, foe.pos)) return old.copy(front = front)
    val ticks = if (old == null || waited) 0 else old.ticks
    // One who comes upon him from the side is where he wants to be.
    if (Senses.of(world)[foe].seesNow && distance(foe.pos, front.at) <= FLANK_METRES && !inFrontArc(front.at, front.heading, foe.pos)) {
        return (old ?: Flank(front, foe.pos)).copy(front = front, goal = foe.pos, runs = false, ticks = ticks)
    }
    // First the shot he has warned of.
    if (mindOf(world, foe).telling) return old
    val others = Pressure.of(world).flanks.filterKeys { it != foe.id }.values.mapNotNull { it.goal }
    val goal = flankGoal(world, foe.pos, front.at, front.heading, others)
    return Flank(front, goal, ticks = ticks, yelled = old?.yelled == true)
}

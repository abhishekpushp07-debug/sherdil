package app.sherdil.ai.pressure

import app.sherdil.ai.fight.Avoid
import app.sherdil.ai.fight.fighterOf
import app.sherdil.ai.fight.followPath
import app.sherdil.ai.minds.Walk
import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.SquadRole
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs

/** The soldier must turn farther than this before a running man thinks again. The goals lie as far apart. */
private const val GLANCE = PI / 12

/**
 * One man's way round the soldier: the front he plans by, the place he runs to, and whether he runs. He does not once he
 * has been there, or when no place at the side can be reached.
 */
internal data class Flank(val front: Avoid, val goal: Vec2?, val runs: Boolean = goal != null) {
    fun digest(into: Digest) = with(into) {
        add(front.at)
        add(front.heading)
        add(goal != null)
        goal?.let { add(it) }
        add(runs)
    }

    /** Good until he sees that the soldier went elsewhere, or, on the way, that the soldier turned. */
    fun suits(now: Avoid) = distance(front.at, now.at) <= SAME_PLACE &&
        (goal != null && !runs || abs(turn(front.heading, now.heading)) <= GLANCE)
}

/** Every man whose part it is runs round to the side of the place where he remembers the soldier, and fights from there. */
internal fun goRound(world: World) {
    val flanks = Pressure.of(world).flanks
    for (foe in world.foes.filter { it.kind.squad == SquadRole.FLANK }.sortedBy { it.id }) {
        val flank = plan(world, foe, flanks[foe.id])
        if (flank == null) flanks -= foe.id else flanks[foe.id] = flank
        val fighter = fighterOf(world, foe)
        fighter.avoid = flank?.front
        val goal = flank?.goal?.takeIf { flank.runs } ?: continue
        fighter.busy = true
        if (followPath(world, foe, goal, foe.kind.speed) != Walk.ARRIVED) continue
        flanks[foe.id] = flank.copy(runs = false)
        // The cover he had is far away now.
        fighter.spot = null
    }
}

/** What he does now: the old plan while it is good, or a new one. Null when he does not go round at all. */
private fun plan(world: World, foe: Foe, old: Flank?): Flank? {
    val front = remembered(world, foe) ?: return null
    if (old != null && old.suits(front)) return old
    if (Pressure.of(world).hold || fighterOf(world, foe).holds) return old
    return Flank(front, flankGoal(world, foe.pos, front.at, front.heading))
}

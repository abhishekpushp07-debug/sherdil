package app.sherdil.ai.squads

import app.sherdil.ai.fight.Spot
import app.sherdil.ai.fight.coverScore
import app.sherdil.ai.fight.coverSpots
import app.sherdil.ai.fight.fighterOf
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Foe
import app.sherdil.rules.SquadRole
import app.sherdil.rules.Stance
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.row
import app.sherdil.rules.times
import app.sherdil.rules.visionRange
import kotlin.math.abs

/** This near to his cover he is only stepping out and back. */
private const val AT_COVER_METRES = 1.5

/** Another place must be better by this much, or he stays where he is. */
private const val BETTER_METRES = 0.5

/** Each man looks at his distance again after so many ticks, and of the places that suit he compares so many. */
private const val EVERY_TICKS = TICKS_PER_SECOND / 2
private const val COMPARED = 8

/** So long a man waits at most for a mate in his way: in a fight, and while he searches. */
private const val PATIENCE_TICKS = TICKS_PER_SECOND
private const val SEARCHER_PATIENCE_TICKS = 10 * TICKS_PER_SECOND

/** He passes someone who stands still at this distance, and stops this far behind him. */
private const val PASSING_METRES = 2.0
private const val STOPPING_METRES = 3.0

/** The place where he last knew the soldier, while he fights. */
internal fun foughtPlace(world: World, foe: Foe) = when (val state = mindOf(world, foe).state) {
    is State.Combat -> state.lastKnown
    is State.Lost -> state.lastKnown
    else -> null
}

/** Where he is, or where he will be once he has reached the cover he runs to. */
internal fun placeOf(world: World, foe: Foe) = fighterOf(world, foe).spot?.at ?: foe.pos

/**
 * Men who fight take cover four to eight metres from the nearest of their mates. One man of a squad chooses in a tick.
 * Only whoever is too near to a mate has to go. A man who is far from the others keeps his cover and goes on firing.
 */
internal fun Squads.spread(world: World) {
    val present = presentFoes(world)
    val active = activeFoes(world)
    for (squad in all) {
        val men = squad.members.mapNotNull { present[it.id] }
        for (member in squad.members) {
            val foe = active[member.id]?.takeIf { (world.tick + it.id) % EVERY_TICKS == 0L } ?: continue
            val threat = foughtPlace(world, foe) ?: continue
            // A man who throws or goes round the soldier has his own way.
            if (fighterOf(world, foe).busy) continue
            val others = men.filter { it !== foe }
            val mates = others.map { placeOf(world, it) }
            val behind = if (member.job == SquadRole.COMMAND) behindTheLine(world, squad, active, foe, threat) else null
            fun fault(at: Vec2) = wrong(at, mates, member.job) + (behind?.wrong(distance(at, threat)) ?: 0.0)
            val here = placeOf(world, foe)
            val crowded = mates.any { distance(it, here) < SquadTable.LEAST_APART }
            val ahead = behind != null && distance(here, threat) < behind.least
            if (!crowded && !ahead) continue
            move(world, foe, member, threat, ::fault) { at ->
                // Nobody stands there, and nobody is on his way there.
                // From there a leader must still see the soldier, or he would walk to the front to look for him.
                (behind == null || distance(at, threat) <= behind.sight) &&
                    others.none { passes(foe.pos, at, it.pos) || passes(foe.pos, at, placeOf(world, it)) }
            }
            break
        }
    }
}

/** How far from the soldier a leader wants to be at least, and how far he can see him. */
private class Behind(val least: Double, val sight: Double) {
    fun wrong(metres: Double) = maxOf(least - metres, 0.0)
}

/** Behind the line as far as his sight allows. Null without a line, or with the soldier on top of him: he fights from where he can. */
private fun behindTheLine(world: World, squad: Squad, active: Map<Long, Foe>, foe: Foe, threat: Vec2): Behind? {
    val line = squad.members.filter { it.job == SquadRole.LINE }.mapNotNull { active[it.id] }
    if (line.isEmpty() || distance(foe.pos, threat) < SquadTable.COMMAND_FIGHTS_METRES) return null
    // A crouching man is seen less far. He goes by the stance he sees, and expects it when he sees none.
    val stance = if (Senses.of(world)[foe].seesNow) world.soldier.stance else Stance.CROUCH
    val sight = visionRange(world, foe, threat) * stance.row.sight - SquadTable.COMMAND_SIGHT_SPARE_METRES
    return Behind(minOf(line.map { distance(placeOf(world, it), threat) }.average() + SquadTable.COMMAND_BACK_METRES, sight), sight)
}

/** By how many metres he would be too near to his nearest mate, or too far from him. A flanker may be far away, and a leader farther than the line. */
private fun wrong(at: Vec2, mates: List<Vec2>, job: SquadRole?): Double {
    val metres = mates.minOf { distance(it, at) }
    val most = when (job) {
        SquadRole.FLANK -> Double.POSITIVE_INFINITY
        SquadRole.COMMAND -> SquadTable.COMMAND_MOST_APART
        else -> SquadTable.MOST_APART
    }
    return maxOf(SquadTable.LEAST_APART - metres, metres - most, 0.0)
}

/** Whether the straight way leads too close past somebody. */
private fun passes(from: Vec2, to: Vec2, mate: Vec2): Boolean {
    val way = to - from
    val metres = way.length
    if (metres == 0.0) return false
    val along = ((mate - from).x * way.x + (mate - from).y * way.y) / metres
    return along > 0.0 && distance(between(from, to, (along / metres).coerceAtMost(1.0)), mate) < PASSING_METRES
}

/** Sends him to the cover with the least fault, and of equals to the best. */
private fun move(world: World, foe: Foe, member: Member, threat: Vec2, fault: (Vec2) -> Double, free: (Vec2) -> Boolean) {
    val most = fault(placeOf(world, foe)) - BETTER_METRES
    // Where he was sent before and did not stay is no place for him.
    val best = coverSpots(world, foe, threat).filter { it != member.sent && fault(it.at) <= most && free(it.at) }
        .sortedWith(compareBy({ fault(it.at) }, { distance(it.at, foe.pos) })).take(COMPARED)
        .map { it to coverScore(world, foe, threat, it) }.filter { it.second > Double.NEGATIVE_INFINITY }
        .minWithOrNull(compareBy<Pair<Spot, Double>> { fault(it.first.at) }.thenByDescending { it.second })?.first ?: return
    fighterOf(world, foe).spot = best
    member.sent = best
}

private class Walker(val foe: Foe, val member: Member, val fights: Boolean, val way: Vec2) {
    /** Metres to a place along his way, and to the side of it. */
    fun ahead(at: Vec2) = (at - foe.pos).let { it.x * way.x + it.y * way.y }
    fun aside(at: Vec2) = (at - foe.pos).let { abs(it.x * way.y - it.y * way.x) }
}

/** A man on his way waits for the mate ahead of him. One who searches also waits behind a mate who stands in his way. */
internal fun Squads.keepBehind(world: World) {
    val present = presentFoes(world)
    val active = activeFoes(world)
    for (squad in all) {
        val walkers = squad.members.mapNotNull { member -> active[member.id]?.let { walker(world, it, member) } }.associateBy { it.foe.id }
        for (member in squad.members) {
            val walker = walkers[member.id]
            val blocked = walker != null && squad.members.any { mate ->
                mate !== member && present[mate.id]?.let { walker.waitsFor(it, walkers[mate.id]) } == true
            }
            if (walker == null || !blocked) {
                member.waited = 0
                continue
            }
            if (member.waited >= if (walker.fights) PATIENCE_TICKS else SEARCHER_PATIENCE_TICKS) continue
            member.waited++
            walker.foe.velocity = Vec2(0.0, 0.0)
            mindOf(world, walker.foe).taken = true
            if (walker.fights) fighterOf(world, walker.foe).busy = true
        }
    }
}

private fun Walker.waitsFor(mate: Foe, other: Walker?): Boolean {
    val metres = distance(foe.pos, mate.pos)
    if (ahead(mate.pos) <= 0.0) return false
    if (other == null) return metres < STOPPING_METRES && aside(mate.pos) < PASSING_METRES
    // When each is in the other's way, the first of them goes.
    return metres < SquadTable.LEAST_APART && (other.ahead(foe.pos) <= 0.0 || mate.id < foe.id)
}

/** Null when he does not walk, or when somebody else leads him. */
private fun walker(world: World, foe: Foe, member: Member): Walker? {
    if (foe.velocity.length == 0.0 && member.waited == 0) return null
    val fights = foughtPlace(world, foe) != null
    val fighter = fighterOf(world, foe)
    if (fighter.busy) return null
    if (fights) {
        val spot = fighter.spot ?: return null
        if (distance(foe.pos, spot.at) <= AT_COVER_METRES) return null
    } else if (mindOf(world, foe).state !is State.Alert) return null
    val way = if (foe.velocity.length > 0.0) foe.velocity * (1 / foe.velocity.length) else forward(foe.heading)
    return Walker(foe, member, fights, way)
}

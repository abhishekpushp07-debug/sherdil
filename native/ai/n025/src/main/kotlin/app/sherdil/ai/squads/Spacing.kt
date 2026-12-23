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
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.row
import app.sherdil.rules.visionRange

/** Another place must be better by this much, or he stays where he is. */
private const val BETTER_METRES = 0.1

/** Each man looks at his distance again after so many ticks, and of the places that suit he compares so many. */
private const val EVERY_TICKS = TICKS_PER_SECOND / 2
private const val COMPARED = 8

/** Nobody is sent on a way that leads past somebody closer than this. */
private const val PASSING_METRES = 2.0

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

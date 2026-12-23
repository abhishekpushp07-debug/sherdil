package app.sherdil.ai.pressure

import app.sherdil.ai.fight.coverScore
import app.sherdil.ai.fight.coverSpots
import app.sherdil.ai.fight.fighterOf
import app.sherdil.ai.fight.followPath
import app.sherdil.ai.minds.Walk
import app.sherdil.ai.minds.face
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.SquadRole
import app.sherdil.rules.Stance
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import kotlin.math.min

/** Below this part of his full health a man falls back. */
private const val HURT = 0.35
private const val FARTHER_METRES = 6.0

/** Only a man who is left alone this long can see to his wounds. */
private const val QUIET_TICKS = 8 * TICKS_PER_SECOND

/** One point of health in so many ticks is five a second. At this part of his full health he fights again. */
private const val POINT_TICKS = 6
private const val HEALED = 0.6

/** A hurt man: where he is going, or null while he stays down, and for how many ticks he has been left alone there. While he is not hidden the count stands still. */
internal data class Hurt(val goal: Vec2?, val quiet: Int)

/** A hurt man begins to dress his wounds. */
data class PatchesUp(val who: Long) : Event

/** A badly hurt man in the fight goes to cover farther from the soldier and stays down there, until the soldier comes round it. He does so until he has healed once. One who never takes cover fights on. */
internal fun fallBack(world: World) {
    val hurt = Pressure.of(world).hurt
    hurt -= hurt.keys - world.foes.filter { canFight(world, it) }.map { it.id }.toSet()
    for (foe in world.foes) {
        // Only his eyes tell him where to flee from.
        val known = Senses.of(world)[foe].lastSeen?.takeIf { huntsWhereHeSaw(world, foe, it) }
        // First the shot he has warned of. The fight has moved him already in the tick in which he decides.
        if (known != null && foe.id !in Pressure.of(world).healed && foe.hp < HURT * foe.kind.hp && foe.kind.squad != SquadRole.PUSH && !mindOf(world, foe).telling) {
            hurt[foe.id] = Hurt(coverBehind(world, foe, known), quiet = 0)
            keep(world, foe)
            continue
        }
        val goal = (hurt[foe.id] ?: continue).goal
        if (goal != null) {
            keep(world, foe)
            if (followPath(world, foe, goal, foe.kind.speed) != Walk.WALKING) hurt[foe.id] = Hurt(goal = null, quiet = 0)
            continue
        }
        val threat = Senses.of(world)[foe].clue
        if (threat == null || !isHidden(world, foe.pos, threat)) continue
        stayDown(world, foe, threat)
        patchUp(world, foe)
    }
}

/** After a while without trouble he gets some of his health back, and then returns to the fight. */
private fun patchUp(world: World, foe: Foe) {
    val pressure = Pressure.of(world)
    val hurt = pressure.hurt
    val quiet = hurt.getValue(foe.id).quiet + 1
    hurt[foe.id] = Hurt(goal = null, quiet)
    if (quiet < QUIET_TICKS || quiet % POINT_TICKS != 0) return
    if (quiet == QUIET_TICKS) world.events += PatchesUp(foe.id)
    foe.hp = min(foe.hp + 1, HEALED * foe.kind.hp)
    if (foe.hp < HEALED * foe.kind.hp) return
    hurt -= foe.id
    pressure.healed += foe.id
}

/** A hit or a round close by, and a hurt man begins his wait again. */
internal fun startle(world: World) {
    val pressure = Pressure.of(world)
    for ((who, hurt) in pressure.hurt.toList()) if (isStartled(world, who)) pressure.hurt[who] = hurt.copy(quiet = 0)
}

/** Whether he was hit in this tick or a round passed close to him. His strain then starts with the next tick. */
internal fun isStartled(world: World, who: Long) =
    Pressure.of(world).strains[who]?.since == world.tick + 1 || world.events.any { it is Event.Hit && it.target == who }

/** The best cover that is far enough from the soldier. The fight then takes it as his own. */
private fun coverBehind(world: World, foe: Foe, known: Vec2): Vec2? {
    val least = distance(foe.pos, known) + FARTHER_METRES
    val spot = coverSpots(world, foe, known).filter { distance(it.at, known) >= least }.map { it to coverScore(world, foe, known, it) }
        .filter { it.second > Double.NEGATIVE_INFINITY }.maxByOrNull { it.second }?.first ?: return null
    fighterOf(world, foe).spot = spot
    return spot.at
}

/** He looks towards the soldier, but does not rise. */
private fun stayDown(world: World, foe: Foe, known: Vec2) {
    keep(world, foe)
    foe.stance = Stance.CROUCH
    face(world, foe, headingOf(known - foe.pos))
}

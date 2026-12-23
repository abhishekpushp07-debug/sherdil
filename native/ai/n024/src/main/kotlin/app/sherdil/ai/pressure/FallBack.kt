package app.sherdil.ai.pressure

import app.sherdil.ai.fight.coverScore
import app.sherdil.ai.fight.coverSpots
import app.sherdil.ai.fight.fighterOf
import app.sherdil.ai.fight.followPath
import app.sherdil.ai.minds.Walk
import app.sherdil.ai.minds.face
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Foe
import app.sherdil.rules.SquadRole
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus

/** Below this part of his full health a man falls back. */
private const val HURT = 0.35
private const val FARTHER_METRES = 6.0

/** A hurt man: where he is going, or null while he stays down. */
internal data class Hurt(val goal: Vec2?)

/** A badly hurt man in the fight goes to cover farther from the soldier and stays down there, until the soldier comes round it. One who never takes cover fights on. */
internal fun fallBack(world: World) {
    val hurt = Pressure.of(world).hurt
    hurt -= hurt.keys - world.foes.filter { canFight(world, it) }.map { it.id }.toSet()
    for (foe in world.foes) {
        val known = quarry(world, foe)
        if (known != null && foe.hp < HURT * foe.kind.hp && foe.kind.squad != SquadRole.PUSH) hurt[foe.id] = Hurt(coverBehind(world, foe, known))
        val goal = (hurt[foe.id] ?: continue).goal
        if (goal != null) {
            keep(world, foe)
            if (followPath(world, foe, goal, foe.kind.speed) != Walk.WALKING) hurt[foe.id] = Hurt(goal = null)
        } else Senses.of(world)[foe].clue?.let { if (isHidden(world, foe.pos, it)) stayDown(world, foe, it) }
    }
}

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

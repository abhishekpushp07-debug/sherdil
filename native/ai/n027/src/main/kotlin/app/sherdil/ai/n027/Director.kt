package app.sherdil.ai.n027

import app.sherdil.rules.Event
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/** A squad came in here. */
data class Arrived(val squad: Long, val at: Vec2) : Event

/**
 * The whole game, with a director who decides when foes arrive and who thinks fully. Compose it last, because a damage
 * rule added after it would run after the arrivals and could open a wall in front of them. Foes must also have heard
 * the tick's noises before the director wakes them at its end.
 */
fun Rules.withDirector(below: Below): Rules = this
    .with(Stage.NOISE) { world ->
        sortFoes(world, below)
        catchUp(world, below)
    }
    .with(Stage.AI) { walkFar(it, below) }
    // After damage the whole tick is known, and nothing moves the soldier or breaks cover before the player sees it.
    .with(Stage.DAMAGE) { world ->
        feel(world, below)
        ease(world, below)
        bringIn(world, below)
    }
    .with(Stage.END) { wake(it, below) }

private fun bringIn(world: World, below: Below) {
    // Arriving takes a squad off the list, so walk through a copy.
    for (squad in below.due(world).toList()) {
        if (!mayArrive(world, squad)) continue
        val spots = fairEntry(world, squad) ?: continue
        below.arrive(world, squad, spots)
        world.events += Arrived(squad.id, spots.first())
    }
}

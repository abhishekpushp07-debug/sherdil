package app.sherdil.ai.n027

import app.sherdil.ai.squads.Squads
import app.sherdil.ai.squads.arrive
import app.sherdil.ai.squads.fairEntry
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.World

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
        bringIn(world)
    }
    .with(Stage.END) { wake(it, below) }

private fun bringIn(world: World) {
    for (squad in Squads.of(world).due) if (mayArrive(world, squad)) fairEntry(world, squad)?.let { arrive(world, squad, it) }
}

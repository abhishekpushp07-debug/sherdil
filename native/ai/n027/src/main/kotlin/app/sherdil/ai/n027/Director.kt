package app.sherdil.ai.n027

import app.sherdil.ai.squads.Squads
import app.sherdil.ai.squads.arrive
import app.sherdil.ai.squads.fairEntry
import app.sherdil.ai.squads.withSquads
import app.sherdil.rules.Foe
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.World

/** Lets a calm man live so many ticks of his routine at once, looking for nobody. */
internal typealias Stroll = (World, Foe, Int) -> Unit

/** A man with a routine stands still until N022 has its walkRoutine, near or far. */
private val STAND_STILL: Stroll = { _, _, _ -> }

/**
 * The whole enemy, with a director who decides when foes arrive and who thinks fully. A damage rule added after it
 * would run after the arrivals and could open a wall in front of them. Two phases are still missing in this chain:
 * N023, because withPressure stands on withMinds, and N026, because withMorale asks for an argument.
 */
fun Rules.withDirector(): Rules = withSquads().direct(STAND_STILL)

/** The director's own rules. Foes must have heard the tick's noises before he wakes them at its end. */
internal fun Rules.direct(stroll: Stroll): Rules = this
    .with(Stage.NOISE) { world ->
        sortFoes(world)
        catchUp(world, stroll)
    }
    .with(Stage.AI) { walkFar(it, stroll) }
    // After damage the whole tick is known, and nothing moves the soldier or breaks cover before the player sees it.
    .with(Stage.DAMAGE) { world ->
        feel(world)
        ease(world)
        bringIn(world)
    }
    .with(Stage.END, ::wake)

private fun bringIn(world: World) {
    for (squad in Squads.of(world).due) if (mayArrive(world, squad)) fairEntry(world, squad)?.let { arrive(world, squad, it) }
}

package app.sherdil.ai.n027

import app.sherdil.ai.fight.followFarPath
import app.sherdil.ai.minds.walkRoutine
import app.sherdil.ai.n026.withMorale
import app.sherdil.ai.squads.Squads
import app.sherdil.ai.squads.arrive
import app.sherdil.ai.squads.fairEntry
import app.sherdil.rules.Foe
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.World

/** Lets a calm man live so many ticks of his routine at once, looking for nobody. */
internal typealias Stroll = (World, Foe, Int) -> Unit

/**
 * The whole enemy, with a director who decides when foes arrive and who thinks fully. A damage rule added after it
 * would run after the arrivals and could open a wall in front of them.
 */
fun Rules.withDirector(): Rules = withMorale().direct { world, foe, ticks -> walkRoutine(world, foe, ticks, ::followFarPath) }

/** The director's own rules. Foes must have heard the tick's noises before he wakes them at its end. */
internal fun Rules.direct(stroll: Stroll): Rules = this
    .with(Stage.NOISE) { world ->
        sortFoes(world)
        catchUp(world, stroll)
    }
    // A mission may keep a man near by its own rule, in NOISE. He pays what he owes before he thinks, or he would start afresh.
    .with(Stage.SENSES) { catchUp(it, stroll) }
    .with(Stage.AI) { walkFar(it, stroll) }
    // After damage the whole tick is known, and nothing moves the soldier or breaks cover before the player sees it.
    .with(Stage.DAMAGE) { world ->
        catchUpHearers(world, stroll)
        feel(world)
        ease(world)
        bringIn(world)
    }
    .with(Stage.END, ::wake)

private fun bringIn(world: World) {
    for (squad in Squads.of(world).due) if (mayArrive(world, squad)) fairEntry(world, squad)?.let { arrive(world, squad, it) }
}

package app.sherdil.ai.n027

import app.sherdil.rules.Event
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/** A squad came in here. */
data class Arrived(val squad: Long, val at: Vec2) : Event

/** The whole game, with a director who decides when foes arrive and who thinks fully. */
fun Rules.withDirector(below: Below): Rules = this
    // After damage, when nothing will move the soldier or break cover before the player sees this tick.
    .with(Stage.DAMAGE) { bringIn(it, below) }

private fun bringIn(world: World, below: Below) {
    // Arriving takes a squad off the list, so walk through a copy.
    for (squad in below.due(world).toList()) {
        if (!mayArrive(world, squad)) continue
        val spots = fairEntry(world, squad) ?: continue
        below.arrive(world, squad, spots)
        world.events += Arrived(squad.id, spots.first())
    }
}

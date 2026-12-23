package app.sherdil.watch

import app.sherdil.ai.minds.Minds
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.World

/** What each man does in the finished tick, one line a man, and then everything that happened. */
fun tickLog(world: World) = buildString {
    val soldier = world.soldier
    appendLine("tick ${world.tick}  %.2f s".format(world.tick * DT))
    appendLine("  soldier  %.1f, %.1f  ${soldier.stance}  health %.0f".format(soldier.pos.x, soldier.pos.y, soldier.hp))
    val minds = Minds.of(world)
    for (foe in world.foes) {
        val mind = minds[foe]
        appendLine("  ${foe.id} ${foe.kind.id}  %.1f, %.1f  ${foe.stance}  health %.0f  ${mind.state::class.simpleName}  ${mind.pose}${if (foe.aiming) "  aims" else ""}".format(foe.pos.x, foe.pos.y, foe.hp))
    }
    for (event in world.events) if (event !is Event.Noise) appendLine("  > $event")
}

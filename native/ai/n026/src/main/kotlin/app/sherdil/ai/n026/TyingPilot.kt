package app.sherdil.ai.n026

import app.sherdil.rules.Input
import app.sherdil.rules.Pilot
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import app.sherdil.rules.minus
import app.sherdil.rules.times

/** A prisoner farther away than this is not worth the walk. */
private const val ERRAND = 20.0

/** Walks to every prisoner he sees nearby and ties him, while no enemy is in sight. Otherwise the other pilot plays. */
fun tyingPilot(base: Pilot): Pilot = { world ->
    val soldier = world.soldier
    val seen = world.visible.mapNotNull(world::foe)
    val man = if (seen.any { it.hostile }) null
    else seen.filter { it.surrendered && it.hp > 0.0 && distance(it.pos, soldier.pos) <= ERRAND }.minByOrNull { distance(it.pos, soldier.pos) }
    when {
        man == null -> base(world).copy(tie = false)
        inReach(world) != null -> Input(tie = true)
        else -> {
            val way = (man.pos - soldier.pos) * (1 / distance(man.pos, soldier.pos))
            Input(mx = way.x, my = way.y, tie = true)
        }
    }
}

package app.sherdil.ai.n027

import app.sherdil.rules.Foe
import app.sherdil.rules.World
import app.sherdil.rules.canSee
import app.sherdil.rules.distance

/** Where the full life of a calm foe ends. The amounts are our choices, in metres. */
object Near {
    const val FAR_BEYOND = 80.0

    /** A far foe comes back inside this, so nobody flickers on the border. */
    const val BACK_WITHIN = 75.0
}

/**
 * Decides who thinks fully in this tick. It runs before senses, once the soldier has moved. Being far only spares
 * thought: the soldier sees and aims at a far foe like any other.
 */
internal fun sortFoes(world: World, below: Below) {
    for (foe in world.foes) below.setFar(world, foe, isFar(world, below, foe))
}

private fun isFar(world: World, below: Below, foe: Foe): Boolean {
    val threat = below.threatOf(world, foe)
    if (threat != Threat.CALM) return threat == Threat.OUT
    val metres = distance(world.soldier.pos, foe.pos)
    if (metres < Near.BACK_WITHIN || metres <= Near.FAR_BEYOND && !below.isFar(world, foe)) return false
    // Lines of sight cost the most, so only the few who are within range get one.
    val reach = world.soldier.gun?.weapon?.sight?.limit ?: 0.0
    return !(metres <= reach && canSee(world, world.soldier, foe) || metres <= foe.kind.sight && canSee(world, foe, world.soldier))
}

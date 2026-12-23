package app.sherdil.ai.n027

import app.sherdil.ai.senses.Senses
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.World

/** A far foe nobody sees lives five times a second. */
private const val EVERY_TICKS = TICKS_PER_SECOND / 5

/**
 * Walks the far and calm along their routines, a few of them in each tick. One who is on the screen walks in every
 * tick, so he never stutters. The director remembers the last tick each of them has lived, so none is lost or doubled.
 */
internal fun walkFar(world: World, stroll: Stroll) {
    val lived = Director.of(world).lived
    val senses = Senses.of(world)
    for (foe in world.foes) {
        if (!senses[foe].far || threatOf(world, foe) != Threat.CALM) continue
        val last = lived[foe.id] ?: (world.tick - 1)
        if ((world.tick + foe.id) % EVERY_TICKS == 0L || foe.id in world.visible) {
            stroll(world, foe, (world.tick - last).toInt())
            lived -= foe.id
        } else {
            lived[foe.id] = last
        }
    }
}

/** A man who wakes first catches up with the ticks he has not lived yet. One who left the fight has nothing to catch up. */
internal fun catchUp(world: World, stroll: Stroll) {
    val lived = Director.of(world).lived
    val senses = Senses.of(world)
    if (lived.isEmpty()) return
    for (foe in world.foes) {
        val threat = threatOf(world, foe)
        if (senses[foe].far && threat == Threat.CALM) continue
        val last = lived.remove(foe.id) ?: continue
        val owed = (world.tick - 1 - last).toInt()
        if (threat != Threat.OUT && owed > 0) stroll(world, foe, owed)
    }
}

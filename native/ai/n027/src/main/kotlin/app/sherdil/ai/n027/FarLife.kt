package app.sherdil.ai.n027

import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Foe
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.World

/** A far foe nobody sees lives five times a second. */
private const val EVERY_TICKS = TICKS_PER_SECOND / 5

/**
 * Walks the far and calm along their routines, a few of them in each tick. One who is on the screen walks in every
 * tick, so he never stutters. The director remembers the last tick each of them has lived, so none is lost or doubled.
 * A rule that wants him near only now and then has to say so in NOISE.
 */
internal fun walkFar(world: World, stroll: Stroll) {
    val lived = Director.of(world).lived
    val senses = Senses.of(world)
    for (foe in world.foes) {
        if (!senses[foe].far) {
            // A rule made him near too late to pay. He has already thought, so the debt goes, or it would grow until he jumps.
            lived -= foe.id
            continue
        }
        if (threatOf(world, foe) != Threat.CALM) {
            catchUp(world, foe, stroll)
            continue
        }
        val last = lived[foe.id] ?: (world.tick - 1)
        if ((world.tick + foe.id) % EVERY_TICKS == 0L || foe.id in world.visible) {
            stroll(world, foe, (world.tick - last).toInt())
            lived -= foe.id
        } else {
            lived[foe.id] = last
        }
    }
}

/** Runs before anyone looks or thinks, so whoever wakes begins this tick where he should be. */
internal fun catchUp(world: World, stroll: Stroll) {
    if (Director.of(world).lived.isEmpty()) return
    val senses = Senses.of(world)
    for (foe in world.foes) if (!senses[foe].far || threatOf(world, foe) != Threat.CALM) catchUp(world, foe, stroll)
}

/** Walks the ticks before this one that he has not lived yet. The routine itself skips one who left the fight. */
private fun catchUp(world: World, foe: Foe, stroll: Stroll) {
    val last = Director.of(world).lived.remove(foe.id) ?: return
    val owed = (world.tick - 1 - last).toInt()
    if (owed > 0) stroll(world, foe, owed)
}

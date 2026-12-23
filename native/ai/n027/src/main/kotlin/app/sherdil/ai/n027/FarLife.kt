package app.sherdil.ai.n027

import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.World
import app.sherdil.rules.distance

/** A far foe nobody sees lives five times a second. */
private const val EVERY_TICKS = TICKS_PER_SECOND / 5

/** More than anybody walks between two of those times. */
private const val LAG_METRES = 1.0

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

/**
 * Runs before anyone hears this tick's noises. Whoever may hear one hears it where he should be, because he remembers the
 * way to it and later goes round by that. He has not walked in this tick yet, so this tick is paid as well.
 */
internal fun catchUpHearers(world: World, stroll: Stroll) {
    if (Director.of(world).lived.isEmpty()) return
    val noises = world.events.filterIsInstance<Event.Noise>()
    if (noises.isEmpty()) return
    for (foe in world.foes) if (noises.any { distance(it.at, foe.pos) <= it.radius + LAG_METRES }) catchUp(world, foe, stroll, until = world.tick)
}

/** Walks the ticks that he has not lived yet, up to that one. The routine itself skips one who left the fight. */
private fun catchUp(world: World, foe: Foe, stroll: Stroll, until: Long = world.tick - 1) {
    val last = Director.of(world).lived.remove(foe.id) ?: return
    val owed = (until - last).toInt()
    if (owed > 0) stroll(world, foe, owed)
}

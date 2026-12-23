package app.sherdil.ai.n027

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.World
import app.sherdil.rules.canSee
import app.sherdil.rules.distance

/** Where the full life of a calm foe ends. The amounts are our choices, in metres. */
object Near {
    const val FAR_BEYOND = 80.0

    /** A far foe comes back inside this, so nobody flickers on the border. */
    const val BACK_WITHIN = 75.0

    /** No more foes than this think fully in one tick. */
    const val MOST_FULL = 24

    /** A rival must be this much nearer to take the place of someone who thinks fully. */
    const val KEEP = 5.0
}

/** One threat outweighs any distance on any map, and the soldier's own target outweighs every threat. */
private const val THREAT_METRES = 1e6
private const val TARGET_METRES = 1e7

/** A man who would become far would drop the call or the throw he has already begun, only because the player looked at someone else. */
private const val TELLING_METRES = 2e7

/**
 * Decides who thinks fully in this tick. It runs before senses, once the soldier has moved. Being far only spares
 * thought: the soldier sees and aims at a far foe like any other.
 */
internal fun sortFoes(world: World) {
    val senses = Senses.of(world)
    val wounded = Director.of(world).wounded
    // The chosen so far, most pressing first. A lower rank presses more.
    val chosen = arrayOfNulls<Foe>(Near.MOST_FULL)
    val ranks = DoubleArray(Near.MOST_FULL)
    var count = 0
    for (foe in world.foes) {
        var threat = threatOf(world, foe)
        if (threat == Threat.OUT) {
            // He takes no place, and he is not far either, so that he can still run away or be watched.
            senses[foe].far = false
            continue
        }
        // A wound alarms him before his own mind has worked out what it means.
        if (threat < Threat.ALERT && foe.id in wounded) threat = Threat.ALERT
        val metres = distance(world.soldier.pos, foe.pos)
        val wasFar = senses[foe].far
        val target = isTarget(world, foe.id)
        val rank = metres - (if (wasFar) 0.0 else Near.KEEP) - threat.ordinal * THREAT_METRES -
            (if (target) TARGET_METRES else 0.0) - (if (Minds.of(world)[foe].telling) TELLING_METRES else 0.0)
        var place = count
        while (place > 0 && (rank < ranks[place - 1] || rank == ranks[place - 1] && foe.id < chosen[place - 1]!!.id)) place--
        // The free tests come first, because the last one may need a line of sight.
        if (place == Near.MOST_FULL || threat == Threat.CALM && !target && tooFar(world, foe, metres, wasFar)) {
            senses[foe].far = true
            continue
        }
        if (count == Near.MOST_FULL) senses[chosen[--count]!!].far = true
        for (later in count downTo place + 1) {
            chosen[later] = chosen[later - 1]
            ranks[later] = ranks[later - 1]
        }
        chosen[place] = foe
        ranks[place] = rank
        count++
    }
    for (index in 0 until count) senses[chosen[index]!!].far = false
}

/**
 * Runs last in a tick, after everyone has heard its noises. A far foe who was hurt, or who no longer is calm, wakes in
 * this tick and thinks from the next one on.
 */
internal fun wake(world: World) {
    val senses = Senses.of(world)
    val wounded = Director.of(world).wounded
    wounded.clear()
    for (event in world.events) if (event is Event.Hit) wounded += event.target
    val woken = world.foes.any { senses[it].far && (it.id in wounded || threatOf(world, it) > Threat.CALM) }
    if (woken) sortFoes(world)
}

/** A new tap counts as well, because the aim takes it over only after the foes have thought. */
private fun isTarget(world: World, id: Long) =
    id == world.controls.tap || id == world.soldier.aim.tapped || id == world.soldier.aim.target

/** Out where neither the soldier nor the foe himself could have the other in sight. */
private fun tooFar(world: World, foe: Foe, metres: Double, wasFar: Boolean): Boolean {
    if (metres < Near.BACK_WITHIN || metres <= Near.FAR_BEYOND && !wasFar) return false
    val reach = world.soldier.gun?.weapon?.sight?.limit ?: 0.0
    return !(metres <= reach && canSee(world, world.soldier, foe) || metres <= foe.kind.sight && canSee(world, foe, world.soldier))
}

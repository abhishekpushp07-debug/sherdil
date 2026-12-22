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

    /** No more foes than this think fully in one tick. */
    const val MOST_FULL = 24

    /** A rival must be this much nearer to take the place of someone who thinks fully. */
    const val KEEP = 5.0
}

/** One threat outweighs any distance on any map, and the soldier's own target outweighs every threat. */
private const val THREAT_METRES = 1e6
private const val TARGET_METRES = 1e7

/**
 * Decides who thinks fully in this tick. It runs before senses, once the soldier has moved. Being far only spares
 * thought: the soldier sees and aims at a far foe like any other.
 */
internal fun sortFoes(world: World, below: Below) {
    // The chosen so far, most pressing first. A lower rank presses more.
    val chosen = arrayOfNulls<Foe>(Near.MOST_FULL)
    val ranks = DoubleArray(Near.MOST_FULL)
    var count = 0
    for (foe in world.foes) {
        val threat = below.threatOf(world, foe)
        if (threat == Threat.OUT) {
            // He takes no place, and he is not far either, so that he can still run away or be watched.
            below.setFar(world, foe, false)
            continue
        }
        val metres = distance(world.soldier.pos, foe.pos)
        val wasFar = below.isFar(world, foe)
        val target = isTarget(world, foe.id)
        val rank = metres - (if (wasFar) 0.0 else Near.KEEP) - threat.ordinal * THREAT_METRES - (if (target) TARGET_METRES else 0.0)
        var place = count
        while (place > 0 && (rank < ranks[place - 1] || rank == ranks[place - 1] && foe.id < chosen[place - 1]!!.id)) place--
        // The free tests come first, because the last one may need a line of sight.
        if (place == Near.MOST_FULL || threat == Threat.CALM && !target && tooFar(world, foe, metres, wasFar)) {
            below.setFar(world, foe, true)
            continue
        }
        if (count == Near.MOST_FULL) below.setFar(world, chosen[--count]!!, true)
        for (later in count downTo place + 1) {
            chosen[later] = chosen[later - 1]
            ranks[later] = ranks[later - 1]
        }
        chosen[place] = foe
        ranks[place] = rank
        count++
    }
    for (index in 0 until count) below.setFar(world, chosen[index]!!, false)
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

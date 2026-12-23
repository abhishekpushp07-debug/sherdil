package app.sherdil.ai.n026

import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.freeHands
import app.sherdil.rules.lineOfSight

private const val REACH = 1.5
internal const val TIE_TICKS = 2 * TICKS_PER_SECOND

data class TiedMan(val pos: Vec2, val heading: Double)

/** Whom the soldier is tying, and for how many ticks already. */
internal data class Tying(val who: Long, val ticks: Int)

/** The prisoner the soldier can tie now: the one he has begun with, or else the nearest. A man who gave up in this very tick has to wait for the next. */
internal fun inReach(world: World): Foe? {
    val morale = Morale.peek(world)
    val soldier = world.soldier.takeIf { it.hp > 0.0 } ?: return null
    return world.foes.filter {
        it.surrendered && it.hp > 0.0 && morale?.prisoners?.get(it.id)?.since != world.tick && distance(soldier.pos, it.pos) <= REACH &&
            lineOfSight(world, soldier, it)
    }.minWithOrNull(compareBy({ it.id != morale?.tying?.who }, { distance(soldier.pos, it.pos) }, { it.id }))
}

/** His hands are on the rope, so they are not on the trigger. */
internal fun holdFire(world: World) {
    if (world.controls.tie && inReach(world) != null) world.controls = world.controls.copy(holdFire = true)
}

/**
 * Nor are they on a magazine. The rules begin a reload by themselves when his gun is empty, and he would give it up again in every
 * tick. So it is taken back in the tick it began in, before anyone hears of it.
 */
internal fun startNoReload(world: World) {
    if (!world.controls.tie || world.events.none { it is Event.ReloadStarted } || inReach(world) == null) return
    world.soldier.action = null
    world.events.removeAll { it is Event.ReloadStarted }
}

internal fun Morale.tie(world: World) {
    val soldier = world.soldier
    val undisturbed = world.controls.tie && world.events.none { it is Event.Hit && it.target == soldier.id }
    val man = if (undisturbed) inReach(world) else null
    // Asked last, because it ends a reload. What he cannot let go of, such as a belt that is nearly in, comes first.
    if (man == null || !freeHands(world)) {
        tying = null
        return
    }
    val ticks = 1 + (tying?.takeIf { it.who == man.id && world.lastControls.tie }?.ticks ?: 0)
    if (ticks < TIE_TICKS) {
        tying = Tying(man.id, ticks)
        return
    }
    tying = null
    leave(world, man)
    tied[man.id] = TiedMan(man.pos, man.heading).also { world.tied += it.pos }
    record(Deed(man.id, DeedKind.TIE))
    world.events += Tied(man.id)
    world.events += Intel(man.id, intel[man.id] ?: "remaining", comrades(world, man.id))
}

package app.sherdil.ai.n026

import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.NoHealing
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.addToBag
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
 * Nor are they on a magazine or a bandage. The rules begin a reload by themselves when his gun is empty, and he would give it up
 * again in every tick. A bandage would be gone for nothing. So what began in this tick is taken back before anyone hears of it.
 */
internal fun beginNothingElse(world: World) {
    val begun = world.events.indexOfFirst { it is Event.ReloadStarted || it is Event.HealStarted }
    if (!world.controls.tie || begun < 0 || inReach(world) == null) return
    world.soldier.action = null
    // A press of heal also gives up the reload that began just before it.
    val said = world.events.subList(begun, world.events.size)
    val heal = said.filterIsInstance<Event.HealStarted>().firstOrNull()
    said.removeAll { it is Event.ReloadStarted || it is Event.ReloadCancelled || it is Event.HealStarted }
    if (heal != null) {
        addToBag(world.soldier, heal.itemId, 1)
        world.events += Event.HealRefused(NoHealing.BUSY)
    }
}

internal fun Morale.tie(world: World) {
    val soldier = world.soldier
    val undisturbed = world.controls.tie && world.events.none { it is Event.Hit && it.target == soldier.id }
    val man = if (undisturbed) inReach(world) else null
    // Asked last, because it ends a reload or healing. What he cannot let go of, such as a belt that is nearly in, comes first.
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

package app.sherdil.rules

import kotlin.math.min

/** From the health rows of design2/gear.json. Nothing else in the bag heals. It takes this long whatever he still lacks. */
enum class Remedy(val id: String, val gives: Double, val limit: Double, val ticks: Int) {
    BANDAGE("bandage", 15.0, 75.0, 4 * TICKS_PER_SECOND),
    FIRST_AID("firstaid", 75.0, 75.0, 6 * TICKS_PER_SECOND),
    MEDKIT("medkit", 100.0, 100.0, 8 * TICKS_PER_SECOND),
}

/** How much of it is done, from 0 to 1, for the ring round the button. */
val Action.Heal.share: Double get() = Remedy.entries.find { it.id == itemId }?.let { (1.0 - ticksLeft.toDouble() / it.ticks).coerceIn(0.0, 1.0) } ?: 0.0

internal val Soldier.healing get() = action is Action.Heal

/** What he uses now: the smallest thing that is enough, or else the best of what he has. */
private fun remedyFor(soldier: Soldier): Remedy? {
    // Below this a bandage does not bring him to its limit.
    val low = soldier.hp < Remedy.BANDAGE.limit - Remedy.BANDAGE.gives - HAIR
    val order = if (low) listOf(Remedy.FIRST_AID, Remedy.BANDAGE, Remedy.MEDKIT) else Remedy.entries
    return order.find { soldier.hp < it.limit - HAIR && soldier.bag.any { stack -> stack.itemId == it.id } }
}

/** One press uses one thing. It leaves the bag now, and he gives up a reload for it. */
internal fun startHeal(world: World) {
    val soldier = world.soldier
    if (!world.controls.heal || world.lastControls.heal || soldier.hp <= 0.0) return
    val remedy = remedyFor(soldier)
    val refused = when {
        // Whatever ended it in this tick, the same press must not use a second thing.
        soldier.healing || world.events.any { it is Event.HealEnded } -> NoHealing.BUSY
        soldier.hp >= Player.HP - HAIR -> NoHealing.HEALTHY
        remedy == null -> NoHealing.NOTHING_THAT_HELPS
        !freeHands(world) -> NoHealing.BUSY
        else -> null
    }
    if (remedy == null || refused != null) {
        world.events += Event.HealRefused(refused ?: NoHealing.NOTHING_THAT_HELPS)
        return
    }
    takeOut(soldier, checkNotNull(itemRow(remedy.id)), 1)
    soldier.action = Action.Heal(remedy.id, remedy.limit, min(remedy.gives, remedy.limit - soldier.hp), remedy.ticks)
    world.events += Event.HealStarted(remedy.id, remedy.ticks)
}

/** An even share for this tick. */
internal fun advanceHeal(world: World) {
    val soldier = world.soldier
    val action = soldier.action as? Action.Heal ?: return
    if (soldier.hp <= 0.0) return
    val now = action.left / action.ticksLeft
    heal(soldier, now, action.limit)
    if (action.ticksLeft > 1) {
        soldier.action = action.copy(left = action.left - now, ticksLeft = action.ticksLeft - 1)
        return
    }
    soldier.action = null
    world.events += Event.HealEnded(action.itemId, done = true)
}

/**
 * Breaks it off: he keeps the health he has gained, and the thing is gone. False when he was not healing. These are all the
 * reasons: a hit on him, a sprint, a roll, a climb, another gun, a reload he asks for, taking something, dropping his gun, a
 * man he is told to shoot, and blind fire. Putting something down from the pack does not. Whoever begins one of them calls this
 * once it is certain that it begins.
 */
internal fun stopHealing(world: World): Boolean {
    val heal = world.soldier.action as? Action.Heal ?: return false
    world.soldier.action = null
    world.events += Event.HealEnded(heal.itemId, done = false)
    return true
}

/** A new press of the blind fire button that would fire if his hands were free. One that was held already does not count. */
internal fun stopForBlindFire(world: World) {
    val soldier = world.soldier
    val heal = soldier.action as? Action.Heal ?: return
    val gun = soldier.gun ?: return
    if (!world.controls.blind || world.lastControls.blind) return
    soldier.action = null
    val fires = firesBlind(world, gun)
    soldier.action = heal
    if (fires) stopHealing(world)
}

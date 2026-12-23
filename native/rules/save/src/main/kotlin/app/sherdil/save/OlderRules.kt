package app.sherdil.save

import app.sherdil.rules.Action
import app.sherdil.rules.Armour
import app.sherdil.rules.Item
import app.sherdil.rules.World
import app.sherdil.rules.itemRow

/**
 * Brings what a save from older rules holds down to what today's tables allow, because the rules rely on it.
 * Loose rounds above the limit are already gone. Extra rounds inside a gun do no harm once no reload is under way.
 */
internal fun World.fitToday() {
    for (gun in guns) if (gun.mode !in gun.weapon.modes) gun.mode = gun.weapon.firstMode!!
    // A smaller magazine may be full already, and the reload would then take rounds out of it.
    val reload = soldier.action as? Action.Reload
    if (guns.any { it.serial == reload?.gun && it.rounds >= it.weapon.magazine }) soldier.action = null
    // He keeps the health that he has gained.
    (soldier.action as? Action.Heal)?.let { heal ->
        soldier.action = heal.remedy?.let { heal.copy(ticksLeft = minOf(heal.ticksLeft, it.ticks)) }
    }
    for (body in foes + soldier) {
        body.vest = body.vest?.let { it.atMost(it.level.vestDurability) }
        body.helmet = body.helmet?.let { it.atMost(it.level.helmetDurability) }
    }
    items.replaceAll { item ->
        val left = item.left ?: return@replaceAll item
        val fits = itemRow(item.itemId)?.durability?.let { minOf(left, it) }
        Item(item.id, item.itemId, item.pos, item.count, item.gun, fits).also {
            it.held = item.held
            it.raised = item.raised
        }
    }
    soldier.bag.removeAll { !fitsInBag(it) }
    for (stack in soldier.bag) stack.count = minOf(stack.count, itemRow(stack.itemId)!!.stack)
}

private fun Armour.atMost(new: Double) = copy(left = minOf(left, new))

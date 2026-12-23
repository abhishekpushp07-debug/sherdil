package app.sherdil.save

import app.sherdil.rules.Armour
import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.Item
import app.sherdil.rules.Wear
import app.sherdil.rules.World
import app.sherdil.rules.itemRow

/**
 * Brings what a save from older rules holds down to what today's tables allow, because the rules rely on it.
 * Loose rounds above the limit are already gone, and extra rounds inside a gun do no harm.
 */
internal fun World.fitToday() {
    for (gun in guns) if (gun.mode !in gun.weapon.modes) gun.mode = gun.weapon.firstMode!!
    for (body in foes + soldier) {
        body.vest = body.vest?.let { it.atMost(it.level.vestDurability) }
        body.helmet = body.helmet?.let { it.atMost(it.level.helmetDurability) }
    }
    items.replaceAll { item ->
        val left = item.left
        val new = item.durabilityWhenNew
        if (left == null || new == null) item else Item(item.id, item.itemId, item.pos, item.count, item.gun, minOf(left, new))
    }
    soldier.bag.removeAll { itemRow(it.itemId) == null }
    for (stack in soldier.bag) stack.count = minOf(stack.count, itemRow(stack.itemId)!!.stack)
}

private fun Armour.atMost(new: Double) = copy(left = minOf(left, new))

private val Item.durabilityWhenNew: Double? get() {
    val row = itemRow(itemId) ?: return null
    return when (row.wear) {
        Wear.VEST -> ArmourLevel.entries[row.level - 1].vestDurability
        Wear.HELMET -> ArmourLevel.entries[row.level - 1].helmetDurability
        else -> null
    }
}

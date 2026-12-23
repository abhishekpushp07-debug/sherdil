package app.sherdil.rules

/** A gun needs an empty place and gear must be better than his own. Anything else only has to fit. */
private fun Soldier.wants(item: Item): Boolean {
    val row = itemRow(item.itemId) ?: return false
    return when (row.wear) {
        Wear.VEST -> row.level > (vest?.level?.ordinal ?: -1) + 1
        Wear.HELMET -> row.level > (helmet?.level?.ordinal ?: -1) + 1
        Wear.PACK -> row.level > pack
        null -> when (row.kind) {
            ItemKind.WEAPON -> item.gun != null && Slot.entries.any { it.fits(item.gun.weapon) && this[it] == null }
            else -> !item.held && room(row) > 0
        }
    }
}

/**
 * A test player who runs to the nearest thing he can use, takes it in reach and goes on. He names it himself, because the
 * button offers the nearest thing, wanted or not. He leaves rounds that he will walk over, and draws the gun he finds for his
 * second long place.
 */
val lootPilot: Pilot = { world ->
    val soldier = world.soldier
    val goal = world.items.filter(soldier::wants).minByOrNull { distance(it.pos, soldier.pos) }
    val way = goal?.let { it.pos - soldier.pos } ?: Vec2(0.0, 0.0)
    Input(
        mx = if (way.length > 0.0) way.x / way.length else 0.0,
        my = if (way.length > 0.0) way.y / way.length else 0.0,
        take = goal?.id.takeIf { goal != null && world.lastControls.take == null && soldier.near(goal, REACH) && !soldier.takesByWalking(goal) },
        swap = Slot.LONG1.takeIf { soldier[it] != null && soldier.hand != it && soldier.action == null },
    )
}

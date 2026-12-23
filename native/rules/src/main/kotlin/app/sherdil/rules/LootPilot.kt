package app.sherdil.rules

/** Near enough to say that he stands on it, in metres. One tick of running is 0.14. */
private const val ON_IT = 0.2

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
 * A test player who runs to the nearest thing he can use, takes it and goes on. He tries each thing once,
 * so a refusal never stops him, and he draws the gun he finds for his second long place.
 */
fun lootPilot(): Pilot {
    val tried = mutableSetOf<Long>()
    return { world ->
        val soldier = world.soldier
        fun open(item: Item) = item.id !in tried && soldier.wants(item)
        val released = world.lastControls.take == null
        val taken = offeredItem(world)?.takeIf { released && open(it) }
        if (taken != null) tried += taken.id
        val goal = world.items.filter(::open).minByOrNull { distance(it.pos, soldier.pos) }
        val way = goal?.let { it.pos - soldier.pos } ?: Vec2(0.0, 0.0)
        // He stands on it, yet it is not what the button offers.
        if (goal != null && released && taken == null && way.length < ON_IT) tried += goal.id
        Input(
            mx = if (way.length > 0.0) way.x / way.length else 0.0,
            my = if (way.length > 0.0) way.y / way.length else 0.0,
            take = taken?.id,
            swap = Slot.LONG1.takeIf { soldier[it] != null && soldier.hand != it && soldier.action == null },
        )
    }
}

package app.sherdil.rules

enum class ItemKind(val id: String) {
    WEAPON("weapon"), AMMO("ammo"), ATTACHMENT("attachment"), GEAR("gear"),
    THROWABLE("throwable"), HEALTH("health"), INTEL("intel"), KEY("key"),
}

/** Gear that has its own place on the body instead of in the bag. */
enum class Wear(val id: String) { VEST("vest"), HELMET("helmet"), PACK("pack") }

/** What every item of one id has in common. The weight is in points for each unit. */
data class ItemRow(
    val id: String, val kind: ItemKind, val weight: Double, val tier: Tier, val stack: Int = 1, val calibre: Calibre? = null,
    val wear: Wear? = null, val level: Int = 0,
) {
    /** The same weight in whole tenths. Sums and comparisons use this, so a full pack is exactly full. */
    val tenths = StrictMath.round(weight * 10).toInt()

    /** What a new vest or helmet can take before it breaks. Nothing else wears out. */
    val durability: Double? get() = when (wear) {
        Wear.VEST -> ArmourLevel.entries[level - 1].vestDurability
        Wear.HELMET -> ArmourLevel.entries[level - 1].helmetDurability
        else -> null
    }
}

// Guns and rounds take their weight and their limit from the tables that already hold them.
private fun gun(weapon: Weapon) = ItemRow(weapon.id, ItemKind.WEAPON, weapon.weight, weapon.tier)

private fun rounds(calibre: Calibre, type: String, tier: Tier) =
    ItemRow("ammo_${calibre.id}_$type", ItemKind.AMMO, calibre.weight, tier, calibre.carry, calibre)

private fun worn(wear: Wear, level: Int, weight: Double, tier: Tier) =
    ItemRow("${wear.id}$level", ItemKind.GEAR, weight, tier, wear = wear, level = level)

/** The authored items, in the order of design2/items.json. */
val ITEM_ROWS: List<ItemRow> = listOf(
    gun(Weapon.KHUKRI),
    gun(Weapon.PISTOL),
    gun(Weapon.SMG),
    gun(Weapon.SHOTGUN),
    gun(Weapon.INSAS),
    gun(Weapon.AK),
    gun(Weapon.CARBINE),
    gun(Weapon.LMG),
    gun(Weapon.DMR),
    gun(Weapon.SNIPER),
    gun(Weapon.UBGL),
    gun(Weapon.ROCKET),
    rounds(Calibre.MM9, "ball", Tier.AAM),
    rounds(Calibre.MM9, "subsonic", Tier.ACHHA),
    rounds(Calibre.MM556, "ball", Tier.AAM),
    rounds(Calibre.MM556, "ap", Tier.DURLABH),
    rounds(Calibre.MM556, "tracer", Tier.AAM),
    rounds(Calibre.MM762, "ball", Tier.AAM),
    rounds(Calibre.MM762, "ap", Tier.DURLABH),
    rounds(Calibre.MM762, "subsonic", Tier.ACHHA),
    rounds(Calibre.MM762, "tracer", Tier.AAM),
    rounds(Calibre.BORE12, "ball", Tier.AAM),
    rounds(Calibre.BORE12, "incendiary", Tier.DURLABH),
    rounds(Calibre.BORE12, "slug", Tier.ACHHA),
    rounds(Calibre.MM86, "ball", Tier.AAM),
    rounds(Calibre.MM86, "ap", Tier.DURLABH),
    rounds(Calibre.MM40, "ball", Tier.AAM),
    rounds(Calibre.MM84, "ball", Tier.AAM),
    ItemRow("att_reddot", ItemKind.ATTACHMENT, 2.0, Tier.ACHHA),
    ItemRow("att_scope2", ItemKind.ATTACHMENT, 2.0, Tier.DURLABH),
    ItemRow("att_scope4", ItemKind.ATTACHMENT, 2.0, Tier.DURLABH),
    ItemRow("att_scope8", ItemKind.ATTACHMENT, 2.0, Tier.DURLABH),
    ItemRow("att_suppressor", ItemKind.ATTACHMENT, 2.0, Tier.DURLABH),
    ItemRow("att_compensator", ItemKind.ATTACHMENT, 2.0, Tier.ACHHA),
    ItemRow("att_choke", ItemKind.ATTACHMENT, 2.0, Tier.ACHHA),
    ItemRow("att_extmag", ItemKind.ATTACHMENT, 2.0, Tier.DURLABH),
    ItemRow("att_quickmag", ItemKind.ATTACHMENT, 2.0, Tier.ACHHA),
    ItemRow("att_foregrip", ItemKind.ATTACHMENT, 2.0, Tier.ACHHA),
    ItemRow("att_bipod", ItemKind.ATTACHMENT, 2.0, Tier.DURLABH),
    ItemRow("att_bayonet", ItemKind.ATTACHMENT, 2.0, Tier.ACHHA),
    ItemRow("att_ubgl", ItemKind.ATTACHMENT, 2.0, Tier.DURLABH),
    ItemRow("frag", ItemKind.THROWABLE, 5.0, Tier.ACHHA, 4),
    ItemRow("smoke", ItemKind.THROWABLE, 4.0, Tier.AAM, 3),
    ItemRow("stun", ItemKind.THROWABLE, 4.0, Tier.ACHHA, 3),
    ItemRow("firebottle", ItemKind.THROWABLE, 5.0, Tier.ACHHA, 2),
    ItemRow("c4", ItemKind.THROWABLE, 8.0, Tier.ACHHA, 3),
    ItemRow("claymore", ItemKind.THROWABLE, 10.0, Tier.ACHHA, 2),
    ItemRow("decoy", ItemKind.THROWABLE, 2.0, Tier.AAM, 3),
    ItemRow("flare", ItemKind.THROWABLE, 3.0, Tier.AAM, 2),
    ItemRow("stone", ItemKind.THROWABLE, 0.0, Tier.AAM, 99),
    worn(Wear.VEST, 1, 12.0, Tier.AAM),
    worn(Wear.VEST, 2, 16.0, Tier.ACHHA),
    worn(Wear.VEST, 3, 22.0, Tier.DURLABH),
    worn(Wear.HELMET, 1, 6.0, Tier.AAM),
    worn(Wear.HELMET, 2, 8.0, Tier.ACHHA),
    worn(Wear.HELMET, 3, 10.0, Tier.DURLABH),
    worn(Wear.PACK, 1, 0.0, Tier.AAM),
    worn(Wear.PACK, 2, 0.0, Tier.ACHHA),
    worn(Wear.PACK, 3, 0.0, Tier.DURLABH),
    ItemRow("dhaal", ItemKind.GEAR, 30.0, Tier.DURLABH),
    ItemRow("cloak", ItemKind.GEAR, 4.0, Tier.ACHHA),
    ItemRow("nvg", ItemKind.GEAR, 5.0, Tier.DURLABH),
    ItemRow("binoculars", ItemKind.GEAR, 4.0, Tier.ACHHA),
    ItemRow("rope", ItemKind.GEAR, 8.0, Tier.ACHHA),
    ItemRow("jammer", ItemKind.GEAR, 6.0, Tier.DURLABH),
    ItemRow("cutter", ItemKind.GEAR, 3.0, Tier.AAM),
    ItemRow("designator", ItemKind.GEAR, 7.0, Tier.KHAAS),
    ItemRow("flaregun", ItemKind.GEAR, 6.0, Tier.KHAAS),
    ItemRow("mine", ItemKind.GEAR, 6.0, Tier.ACHHA, 4),
    ItemRow("radio", ItemKind.INTEL, 2.0, Tier.DURLABH),
    ItemRow("bandage", ItemKind.HEALTH, 2.0, Tier.AAM, 5),
    ItemRow("firstaid", ItemKind.HEALTH, 6.0, Tier.ACHHA, 2),
    ItemRow("medkit", ItemKind.HEALTH, 12.0, Tier.DURLABH, 2),
    ItemRow("chai", ItemKind.HEALTH, 5.0, Tier.AAM, 2),
    ItemRow("painkiller", ItemKind.HEALTH, 1.0, Tier.ACHHA, 5),
    ItemRow("adrenaline", ItemKind.HEALTH, 2.0, Tier.DURLABH, 2),
    ItemRow("heatpack", ItemKind.HEALTH, 1.0, Tier.AAM, 5),
)

/** Papers and keys belong to a mission, so they weigh nothing and have no authored row. */
private val MISSION_ROWS = listOf(
    ItemRow("intel", ItemKind.INTEL, 0.0, Tier.AAM),
    ItemRow("key", ItemKind.KEY, 0.0, Tier.AAM),
)

private val ROW_BY_ID = (ITEM_ROWS + MISSION_ROWS).associateBy { it.id }

/** The row of an item id, or null when nothing in the game has that id. */
fun itemRow(id: String): ItemRow? = ROW_BY_ID[id]

/** Squared, and without a new vector, because every item on the map is measured each tick. */
private fun Soldier.squaredTo(item: Item): Double {
    val dx = item.pos.x - pos.x
    val dy = item.pos.y - pos.y
    val dz = item.raised - raised
    return dx * dx + dy * dy + dz * dz
}

/** Also false for a place that is not a number. */
internal fun Soldier.near(item: Item, metres: Double) = squaredTo(item) <= metres * metres

/** The item a new press names. He must let go before the next one, so a button that follows the offer never slides to a neighbour. */
internal val World.newTake get() = controls.take.takeIf { lastControls.take == null }

/** Guns are taken by their own rule, because they go to a slot. */
internal fun takeItem(world: World) {
    val wanted = world.newTake ?: return
    // Taking would end the healing that this tick began, and what he uses for it would be lost.
    if (world.events.any { it is Event.HealStarted }) return
    val item = world.items.find { it.id == wanted } ?: return
    val row = itemRow(item.itemId) ?: return
    if (world.soldier.hp <= 0.0 || !world.soldier.near(item, REACH)) return
    val there = item.count
    when {
        row.kind == ItemKind.WEAPON -> return
        row.wear != null -> wear(world, item, row)
        world.soldier.gunsFor(row).isNotEmpty() -> fit(world, item, row)
        else -> {
            takeIntoPack(world, item)
            // It was too heavy, so he took nothing.
            if (item.count == there) return
        }
    }
    stopHealing(world)
}

/** The guns he carries that take this part, with the one in his hand first. */
internal fun Soldier.gunsFor(row: ItemRow) = if (row.kind != ItemKind.ATTACHMENT) emptyList() else (listOf(gun) + Slot.entries.map { this[it] }).filterNotNull().distinct().filter { it.takes(row.id) }

/** A part goes straight onto a gun he carries. With no such gun it goes into the pack, and onto the next gun he takes that it fits. */
private fun fit(world: World, item: Item, row: ItemRow) {
    world.soldier.gunsFor(row).first().attachments += row.id
    if (--item.count == 0) world.items -= item
    world.events += Event.Picked(row.id, 1)
}

/** One press puts down units from the bag or the reserve. Rounds have no type in the reserve, so only the plain ones have a name here. */
internal fun dropFromPack(world: World) {
    val (itemId, count) = world.controls.dropPack ?: return
    if (world.lastControls.dropPack != null || world.soldier.hp <= 0.0 || count <= 0) return
    val row = itemRow(itemId) ?: return
    if (row.calibre != null) {
        if (row != plainRounds(row.calibre)) return
        // The last rounds cannot leave a reload with nothing to load. A belt past its middle keeps them.
        if (world.soldier.isLoading(row.calibre) && count >= world.soldier.ammo[row.calibre] && !cancelReload(world)) return
    }
    val out = takeOut(world.soldier, row, count)
    if (out > 0) putDown(world, itemId, out)
}

/** Puts something at the soldier's feet as a new thing on the ground. */
internal fun putDown(world: World, itemId: String, count: Int = 1, gun: Gun? = null, left: Double? = null) {
    world.addItem(itemId, world.soldier.pos, count, gun, left, world.soldier.raised)
    world.items.last().held = true
    world.events += Event.Dropped(itemId, count)
}

/** Puts a piece on. Whatever was in its place falls at his feet as worn as it was. */
private fun wear(world: World, item: Item, row: ItemRow) {
    val soldier = world.soldier
    world.items -= item
    when (row.wear) {
        Wear.VEST, Wear.HELMET -> {
            val piece = if (row.wear == Wear.VEST) ArmourPiece.VEST else ArmourPiece.HELMET
            soldier[piece]?.let { putDown(world, "${row.wear.id}${it.level.number}", left = it.left) }
            soldier[piece] = Armour(ArmourLevel.entries[row.level - 1], item.left ?: checkNotNull(row.durability))
        }
        else -> {
            if (soldier.pack > 0) putDown(world, "pack${soldier.pack}")
            soldier.pack = row.level
        }
    }
    world.events += Event.Picked(item.itemId, 1)
    if (row.wear == Wear.PACK) dropOverflow(world)
}

internal val ArmourLevel.number get() = ordinal + 1

/** How close he must pass to pick rounds up by walking, in metres. */
private const val WALK_OVER = 1.0

/** How far he must go before walking takes back what he put down, in metres. */
private const val LET_GO = 1.5

/** Whether some of these rounds go into the reserve just by walking over them. Nothing else ever does. */
internal fun Soldier.takesByWalking(item: Item): Boolean {
    val row = itemRow(item.itemId) ?: return false
    val calibre = row.calibre ?: return false
    return !item.held && Slot.entries.any { this[it]?.weapon?.accepts(calibre) == true } && room(row) > 0
}

/** Rounds that fit a gun he carries go into the reserve without a press. What does not fit stays where it is. */
internal fun walkOver(world: World) {
    val soldier = world.soldier
    if (soldier.hp <= 0.0) return
    var index = 0
    while (index < world.items.size) {
        val item = world.items[index]
        if (item.held && !soldier.near(item, LET_GO)) item.held = false
        if (soldier.near(item, WALK_OVER) && soldier.takesByWalking(item)) takeIntoPack(world, item)
        // An empty pile has left the list, and the next one stands in its place.
        if (world.items.getOrNull(index) === item) index++
    }
}

/** What goes in the hands or on the body needs no room in the pack. */
private fun Soldier.fits(row: ItemRow) = row.kind == ItemKind.WEAPON || row.wear != null || gunsFor(row).isNotEmpty() || room(row) > 0

/** The nearest thing in reach that the take button should name, or null when nothing needs a choice. */
fun offeredItem(world: World): Item? {
    val soldier = world.soldier
    if (soldier.hp <= 0.0) return null
    var best: Item? = null
    var bestSquared = REACH * REACH
    for (item in world.items) {
        val squared = soldier.squaredTo(item)
        if (!(squared <= bestSquared)) continue
        val row = itemRow(item.itemId) ?: continue
        // A blade on the ground is no gun he can take, and he always has his own.
        if (row.kind == ItemKind.WEAPON && item.gun == null || soldier.takesByWalking(item)) continue
        // All he puts down lies on one spot, so there a thing that would be refused must not hide one that fits.
        if (best != null && squared == bestSquared) {
            val fits = soldier.fits(row)
            val bestFits = soldier.fits(checkNotNull(itemRow(best.itemId)))
            if (if (fits == bestFits) item.id > best.id else bestFits) continue
        }
        best = item
        bestSquared = squared
    }
    return best
}

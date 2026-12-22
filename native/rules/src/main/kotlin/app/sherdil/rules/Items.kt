package app.sherdil.rules

enum class ItemKind(val id: String) {
    WEAPON("weapon"), AMMO("ammo"), ATTACHMENT("attachment"), GEAR("gear"),
    THROWABLE("throwable"), HEALTH("health"), INTEL("intel"), KEY("key"),
}

/** How rare a find is, from the plainest to the best. */
enum class Tier(val id: String) { AAM("aam"), ACHHA("achha"), DURLABH("durlabh"), KHAAS("khaas") }

/** What every item of one id has in common. The weight is in points for each unit. */
data class ItemRow(
    val id: String, val kind: ItemKind, val weight: Double, val tier: Tier, val stack: Int = 1, val calibre: Calibre? = null,
) {
    /** The same weight in whole tenths. Sums and comparisons use this, so a full pack is exactly full. */
    val tenths = StrictMath.round(weight * 10).toInt()
}

// Guns and rounds take their weight and their limit from the tables that already hold them.
private fun gun(weapon: Weapon, tier: Tier) = ItemRow(weapon.id, ItemKind.WEAPON, weapon.weight, tier)

private fun rounds(calibre: Calibre, type: String, tier: Tier) =
    ItemRow("ammo_${calibre.id}_$type", ItemKind.AMMO, calibre.weight, tier, calibre.carry, calibre)

/** The authored items, in the order of design2/items.json. */
val ITEM_ROWS: List<ItemRow> = listOf(
    gun(Weapon.KHUKRI, Tier.AAM),
    gun(Weapon.PISTOL, Tier.AAM),
    gun(Weapon.SMG, Tier.AAM),
    gun(Weapon.SHOTGUN, Tier.ACHHA),
    gun(Weapon.INSAS, Tier.AAM),
    gun(Weapon.AK, Tier.AAM),
    gun(Weapon.CARBINE, Tier.DURLABH),
    gun(Weapon.LMG, Tier.DURLABH),
    gun(Weapon.DMR, Tier.DURLABH),
    gun(Weapon.SNIPER, Tier.KHAAS),
    gun(Weapon.UBGL, Tier.DURLABH),
    gun(Weapon.ROCKET, Tier.KHAAS),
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
    ItemRow("vest1", ItemKind.GEAR, 12.0, Tier.AAM),
    ItemRow("vest2", ItemKind.GEAR, 16.0, Tier.ACHHA),
    ItemRow("vest3", ItemKind.GEAR, 22.0, Tier.DURLABH),
    ItemRow("helmet1", ItemKind.GEAR, 6.0, Tier.AAM),
    ItemRow("helmet2", ItemKind.GEAR, 8.0, Tier.ACHHA),
    ItemRow("helmet3", ItemKind.GEAR, 10.0, Tier.DURLABH),
    ItemRow("pack1", ItemKind.GEAR, 0.0, Tier.AAM),
    ItemRow("pack2", ItemKind.GEAR, 0.0, Tier.ACHHA),
    ItemRow("pack3", ItemKind.GEAR, 0.0, Tier.DURLABH),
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

/** The thing on the ground that the take button should name, or null when nothing needs a choice. */
fun offeredItem(world: World): Item? = TODO("N011.08")

package app.sherdil.game.night

import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.Step
import app.sherdil.rules.Item
import app.sherdil.rules.Soldier
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.itemName

/** Only name a hidden item once the mission has counted the search, even if it did not fit. */
internal fun NightSession.fieldPrompt(): String? {
    val id = view.button ?: return null
    if (!view.goals.cacheFound && id == Night.of(world).mission.cache) return "Search"
    return when (id) {
        ChowkiId.SOUTH_SPOT, ChowkiId.EAST_SPOT -> "Hold to plant"
        ChowkiId.FIRE -> "Hold to light"
        // Defence allows one inspection. Collection starts with a new press and ends on release.
        ChowkiId.RADIO -> when (view.step) {
            is Step.Defend -> "Inspect"
            is Step.Collect -> if (Night.of(world).holding == id) "Release" else "Take radio"
            else -> null
        }
        else -> world.items.find { it.id == id }?.pickupName()
    }
}

/** Use the same short gun and cartridge names as the loadout, and the catalogue for other supplies. */
private fun Item.pickupName() = when (itemId) {
    "vest1" -> "Take vest"
    "helmet1" -> "Helmet"
    "pack1" -> "Take pack"
    "ak" -> "Take AK"
    "pistol" -> "Take pistol"
    "ammo_9mm_ball" -> "9mm Ball"
    "ammo_9mm_subsonic" -> "9mm Subsonic"
    "ammo_5.56_ball" -> "5.56 Ball"
    "ammo_7.62_ball" -> "7.62 Ball"
    else -> gun?.weapon?.fieldName ?: itemName(itemId)?.english ?: "Pick up"
}

internal data class Ammunition(
    val title: String,
    val calibre: String,
    val kind: String,
    val rounds: Int,
    val spare: Int,
    val low: Boolean,
    val pulse: Boolean,
)

internal fun Soldier.readAmmo(tick: Long): Ammunition {
    val held = gun ?: return Ammunition("Khukri", "", "", 0, 0, false, false)
    val calibre = held.weapon.calibre
    val kind = held.ammoType?.substringAfterLast('_')?.replaceFirstChar { it.uppercaseChar() } ?: "Ball"
    return Ammunition(held.weapon.title, calibre?.id.orEmpty(), kind, held.rounds,
        calibre?.let { ammo[it] } ?: 0, held.low, held.low && tick % TICKS_PER_SECOND < TICKS_PER_SECOND / 2)
}

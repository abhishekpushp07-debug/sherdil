package app.sherdil.game.night

import app.sherdil.rules.Soldier
import app.sherdil.rules.TICKS_PER_SECOND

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

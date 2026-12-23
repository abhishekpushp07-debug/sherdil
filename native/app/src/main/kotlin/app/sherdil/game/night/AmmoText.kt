package app.sherdil.game.night

import app.sherdil.rules.Weapon

/** Both panels keep their existing touch footprints. Measurements are logical screen units. */
internal object AmmoText {
    const val divider = 153f
    const val roundsSize = 28f
    const val titleSize = 24f
    const val detailSize = 24f
    const val modeSize = 24f
    const val swapSize = 24f
    const val titleY = 21f
    const val roundsY = 48f
    const val detailY = 74f

    // Condense only long lines, preserving cap height and the full ammunition name.
    fun fit(width: Float) = if (width > 138f) 138f / width else 1f
}

internal val Weapon.fieldName get() = when (this) {
    Weapon.KHUKRI, Weapon.PISTOL, Weapon.SMG, Weapon.SHOTGUN, Weapon.INSAS, Weapon.AK, Weapon.UBGL -> title
    Weapon.CARBINE -> "Commando"
    Weapon.LMG -> "MMG 7.62"
    Weapon.DMR -> "Nishanchi"
    Weapon.SNIPER -> "Sher Nazar"
    Weapon.ROCKET -> "84mm Rocket"
}

internal val Ammunition.detail get() = when {
    calibre.isEmpty() -> ""
    kind == "Ap" -> "$calibre AP"
    else -> "$calibre $kind"
}

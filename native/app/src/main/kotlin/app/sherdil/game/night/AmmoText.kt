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
    const val warningInset = 8f
    const val warningTop = 27f
    const val warningBaseline = 49f
    const val warningBottom = 53f
    val warningInk = 0xff101d23.toInt()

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

/** Single-shot launchers go straight from loaded to dry. Show a steady strip at zero. */
private val Ammunition.warn get() = low || rounds == 0 && calibre.isNotEmpty()

internal val Ammunition.countLabel get() = when {
    calibre.isEmpty() -> ""
    warn -> "! $rounds / $spare"
    else -> "$rounds / $spare"
}

internal val Ammunition.warningStrip get() = when {
    !warn -> 0
    pulse -> FieldLabel.text
    else -> EdgeWarnings.rangeInk
}

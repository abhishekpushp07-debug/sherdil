package app.sherdil.game.night

import app.sherdil.rules.Weapon

/** Visual scale relative to the INSAS and the luminous length in metres.
 * Flight and hit resolution still belong to the rules. */
internal enum class GunLight(val scale: Double, val trail: Double) {
    PISTOL(.51, 1.25),
    SMG(.63, 1.65),
    SHOTGUN(1.38, .88),
    CARBINE(.86, 2.82),
    INSAS(1.0, 3.38),
    AK(1.13, 3.05),
    LMG(1.20, 4.35),
    DMR(1.06, 5.40),
    SNIPER(1.43, 6.80);

    companion object {
        fun of(weapon: Weapon?) = when (weapon) {
            Weapon.PISTOL -> PISTOL
            Weapon.SMG -> SMG
            Weapon.SHOTGUN -> SHOTGUN
            Weapon.CARBINE -> CARBINE
            Weapon.INSAS -> INSAS
            Weapon.AK -> AK
            Weapon.LMG -> LMG
            Weapon.DMR -> DMR
            Weapon.SNIPER -> SNIPER
            Weapon.UBGL, Weapon.ROCKET, Weapon.KHUKRI, null -> null
        }
    }
}

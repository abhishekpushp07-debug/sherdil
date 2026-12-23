package app.sherdil.actors.rig

import app.sherdil.rules.Weapon

/**
 * How far the handle, slide, bolt or pump goes back when a hand works it, in metres. It starts at the bolt socket. The barrel of the
 * grenade launcher opens forward, so its travel is negative. Nothing moves on a khukri, and the rocket's trigger lever stays where it is.
 */
val Weapon.actionTravel: Double get() = when (this) {
    Weapon.PISTOL -> 0.038
    Weapon.SMG, Weapon.INSAS, Weapon.SNIPER -> 0.080
    Weapon.SHOTGUN, Weapon.CARBINE -> 0.060
    Weapon.AK, Weapon.DMR -> 0.090
    Weapon.LMG -> 0.110
    Weapon.UBGL -> -0.070
    Weapon.KHUKRI, Weapon.ROCKET -> 0.0
}

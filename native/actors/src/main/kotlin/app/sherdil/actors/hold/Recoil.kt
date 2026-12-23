package app.sherdil.actors.hold

import app.sherdil.actors.rig.mix
import app.sherdil.rules.Calibre
import app.sherdil.rules.Weapon

/** How far a shot has pushed the gun back, in metres, and thrown its muzzle up, in degrees. */
data class Kick(val back: Double, val up: Double) {
    companion object {
        val NONE = Kick(0.0, 0.0)
    }
}

/** How hard a round pushes, for the picture only. Divided by the weight of the gun it gives centimetres. */
private fun push(calibre: Calibre) = when (calibre) {
    Calibre.MM9 -> 9.0
    Calibre.MM556 -> 26.0
    Calibre.MM762 -> 45.0
    Calibre.BORE12 -> 80.0
    Calibre.MM86 -> 170.0
    Calibre.MM40 -> 40.0
    // The tube is open at the back.
    Calibre.MM84 -> 60.0
}

/** Degrees up for each centimetre back. A stock against the shoulder holds the muzzle down, and a pistol turns in the wrists. */
private const val STOCK_LIFTS = 1.6
private const val WRISTS_LIFT = 10.0

/** What one shot does to a gun that is at rest. */
fun kick(weapon: Weapon): Kick {
    val back = push(weapon.calibre ?: return Kick.NONE) / weapon.weight
    return Kick(back / 100, back * if (weapon == Weapon.PISTOL) WRISTS_LIFT else STOCK_LIFTS)
}

/** The share that is left of each after a tick. The muzzle comes down quickly and the shoulder comes forward slowly. */
private const val BACK_STAYS = 0.75
private const val UP_STAYS = 0.6

/**
 * Follows the kick of one actor's shots from tick to tick, and adds up the shots of a burst.
 *
 * On the tick of a shot the muzzle is down, because the drawn barrel has to lie on the line of the round. That shot
 * pushes from the next tick on.
 */
internal class Recoil {
    private var back = 0.0
    private var up = 0.0
    private var fired = emptyList<Weapon>()
    private var before = Kick.NONE
    private var now = Kick.NONE

    fun advance(shots: List<Weapon>) {
        back *= BACK_STAYS
        up *= UP_STAYS
        for (weapon in fired) kick(weapon).let {
            back += it.back
            up += it.up
        }
        fired = shots
        before = now
        now = Kick(back, if (shots.isEmpty()) up else 0.0)
    }

    fun at(fraction: Double) = Kick(mix(before.back, now.back, fraction), mix(before.up, now.up, fraction))
}

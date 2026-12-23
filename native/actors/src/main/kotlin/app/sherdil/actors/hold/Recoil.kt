package app.sherdil.actors.hold

import app.sherdil.actors.rig.mix
import app.sherdil.rules.Calibre
import app.sherdil.rules.Weapon
import kotlin.math.pow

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

/**
 * Degrees up for a centimetre back. A stock against the shoulder holds the muzzle down, the more the harder it pushes,
 * and a pistol turns in the wrists.
 */
private const val STOCK_LIFTS = 2.8
private const val WRISTS_LIFT = 10.0

/** What one shot does to a gun that is at rest. */
fun kick(weapon: Weapon): Kick {
    val back = push(weapon.calibre ?: return Kick.NONE) / weapon.weight
    return Kick(back / 100, if (weapon == Weapon.PISTOL) WRISTS_LIFT * back else STOCK_LIFTS * back.pow(0.65))
}

/** The share that is left of each after a tick. The muzzle comes down quickly and the shoulder comes forward slowly. */
private const val BACK_STAYS = 0.75
private const val UP_STAYS = 0.6

/** So much of the climb shows while a burst goes on. The whole of it would shake, because every round brings the muzzle back on the line. */
private const val HELD_DOWN = 0.5

/**
 * Follows the kick of one actor's shots from tick to tick, and adds up the shots of a burst.
 *
 * A shot pushes the gun back at once. Its muzzle rises from the next tick on, because on the tick of the shot the drawn
 * barrel has to lie on the line of the round. After the last round of a burst he lets it climb.
 */
internal class Recoil {
    private var back = 0.0
    private var up = 0.0
    private var fired = emptyList<Weapon>()
    private var before = Kick.NONE
    private var now = Kick.NONE

    /** [more] says that the burst goes on. */
    fun advance(shots: List<Weapon>, more: Boolean) {
        back = back * BACK_STAYS + shots.sumOf { kick(it).back }
        up = up * UP_STAYS + fired.sumOf { kick(it).up }
        fired = shots
        before = now
        now = Kick(back, if (shots.isNotEmpty()) 0.0 else if (more) up * HELD_DOWN else up)
    }

    fun at(fraction: Double) = Kick(mix(before.back, now.back, fraction), mix(before.up, now.up, fraction))
}

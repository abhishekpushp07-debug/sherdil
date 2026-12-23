package app.sherdil.actors.hold

import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.turnY
import app.sherdil.actors.rig.turnZ
import app.sherdil.rules.Weapon

/** Both ends of the line he looks along. On an optic they are the two ends of its axis. */
data class SightLine(val rear: Vec3, val front: Vec3)

/**
 * The places on one weapon that hands, eye, shoulder and effects use, for a right-handed soldier. A null means that
 * this weapon does not have the part. The weapon's own frame starts in the middle of the closed right hand, in metres,
 * with +x to the right, +y up and -z where the muzzle points.
 *
 * The two grips are what the palm sockets of the rig have to meet: the middle of what the closed hand wraps, with the
 * thumb's side along +y and the fingers pointing along -z.
 */
data class Sockets(
    /** Where the round leaves. A blade has its tip here. */
    val muzzle: Vec3,

    /** How far the foot of the grip lies behind its top, in degrees. */
    val rake: Double,

    /** Where the middle of the stock meets the shoulder. The rocket's faces down onto the top of it. */
    val butt: Vec3? = null,
    val support: Frame? = null,
    val sight: SightLine? = null,

    /** The magazine well, the loading port, the feed cover or the breech. */
    val feed: Vec3? = null,

    /** What a hand pulls to work the action. */
    val bolt: Vec3? = null,
) {
    val grip = Frame(Vec3.ZERO, turnX(-rake))
}

private fun at(ahead: Double, up: Double, right: Double = 0.0) = Vec3(right, up, -ahead)

/** The left hand under a fore-end: thumb to the left, fingers ahead and across, palm up and a little to the right. */
private val UNDER = turnY(-32.0) * turnZ(-26.0) * Quat.ofAxes(Vec3.UP, -Vec3.RIGHT, -Vec3.FORWARD)

private fun under(ahead: Double, up: Double) = Frame(at(ahead, up), UNDER)

/** Proportions typical of each kind of weapon, until a finished mesh gives its own. */
val SOCKETS: Map<Weapon, Sockets> = mapOf(
    Weapon.KHUKRI to Sockets(rake = 0.0, muzzle = at(0.31, -0.03)),
    Weapon.PISTOL to Sockets(
        rake = 12.0,
        muzzle = at(0.15, 0.07),
        support = Frame(at(0.02, -0.02, -0.012), turnY(-35.0) * turnX(-12.0)),
        sight = SightLine(rear = at(-0.04, 0.085), front = at(0.14, 0.085)),
        feed = at(-0.01, -0.06),
        bolt = at(-0.03, 0.075),
    ),
    Weapon.SMG to Sockets(
        rake = 10.0,
        muzzle = at(0.33, 0.085),
        butt = at(-0.35, 0.03),
        support = under(0.21, 0.07),
        sight = SightLine(rear = at(-0.05, 0.13), front = at(0.30, 0.13)),
        // The box goes in from the left.
        feed = at(0.12, 0.085, -0.035),
        bolt = at(0.02, 0.09, 0.03),
    ),
    Weapon.SHOTGUN to Sockets(
        rake = 25.0,
        muzzle = at(0.68, 0.06),
        butt = at(-0.32, -0.02),
        support = under(0.32, 0.03),
        sight = SightLine(rear = at(0.02, 0.085), front = at(0.66, 0.085)),
        feed = at(0.13, 0.02),
        // The pump.
        bolt = at(0.32, 0.03),
    ),
    Weapon.INSAS to Sockets(
        rake = 18.0,
        muzzle = at(0.67, 0.09),
        butt = at(-0.28, 0.05),
        support = under(0.34, 0.07),
        sight = SightLine(rear = at(-0.03, 0.15), front = at(0.58, 0.15)),
        feed = at(0.12, 0.045),
        bolt = at(0.21, 0.10, -0.03),
    ),
    Weapon.AK to Sockets(
        rake = 20.0,
        muzzle = at(0.61, 0.09),
        butt = at(-0.27, 0.04),
        support = under(0.31, 0.07),
        sight = SightLine(rear = at(0.20, 0.145), front = at(0.55, 0.145)),
        feed = at(0.12, 0.045),
        bolt = at(0.09, 0.095, 0.035),
    ),
    Weapon.CARBINE to Sockets(
        rake = 20.0,
        muzzle = at(0.53, 0.085),
        butt = at(-0.27, 0.055),
        support = under(0.28, 0.065),
        sight = SightLine(rear = at(-0.02, 0.15), front = at(0.36, 0.15)),
        feed = at(0.10, 0.03),
        bolt = at(-0.06, 0.105),
    ),
    Weapon.LMG to Sockets(
        rake = 15.0,
        muzzle = at(0.92, 0.09),
        butt = at(-0.32, 0.06),
        support = under(0.31, 0.05),
        sight = SightLine(rear = at(0.06, 0.17), front = at(0.84, 0.17)),
        feed = at(0.17, 0.12),
        bolt = at(0.10, 0.08, 0.05),
    ),
    Weapon.DMR to Sockets(
        rake = 22.0,
        muzzle = at(0.86, 0.09),
        butt = at(-0.34, 0.04),
        support = under(0.30, 0.07),
        sight = SightLine(rear = at(-0.05, 0.17), front = at(0.28, 0.17)),
        feed = at(0.12, 0.045),
        bolt = at(0.10, 0.095, 0.035),
    ),
    Weapon.SNIPER to Sockets(
        rake = 22.0,
        muzzle = at(0.86, 0.08),
        butt = at(-0.34, 0.05),
        support = under(0.285, 0.055),
        sight = SightLine(rear = at(-0.04, 0.15), front = at(0.32, 0.15)),
        // Rounds go in one by one through the open action.
        feed = at(0.13, 0.095, 0.01),
        bolt = at(0.03, 0.065, 0.06),
    ),
    // It is held as mounted under a rifle and borrows that rifle's stock and grip. The rifle's barrel is in the way of
    // a centred sight. Its own barrel slides forward to open.
    Weapon.UBGL to Sockets(
        rake = 15.0,
        muzzle = at(0.28, 0.05),
        support = under(0.17, 0.04),
        sight = SightLine(rear = at(0.02, 0.12, -0.05), front = at(0.16, 0.12, -0.05)),
        feed = at(0.07, 0.04),
        bolt = at(0.17, 0.02),
    ),
    // A tube open at both ends. It rests on the shoulder and is loaded from behind. The sight has to clear
    // his head, and how far out that is remains an estimate until there is a head with a helmet.
    Weapon.ROCKET to Sockets(
        rake = 5.0,
        muzzle = at(0.42, 0.12),
        butt = at(-0.17, 0.05),
        support = Frame(at(0.16, 0.01), turnX(-5.0)),
        sight = SightLine(rear = at(-0.02, 0.18, -0.11), front = at(0.12, 0.18, -0.11)),
        feed = at(-0.62, 0.12),
        bolt = at(0.03, 0.10, 0.06),
    ),
)

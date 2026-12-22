package app.sherdil.actors.hold

import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Weapon

/** Both ends of the line he looks along. On an optic they are the two ends of its axis. */
data class SightLine(val rear: Vec3, val front: Vec3)

/**
 * The places on one weapon that hands, eye, shoulder and effects use, for a right-handed soldier.
 * A null means that this weapon does not have the part. Metres in the frame of what the
 * right hand holds: +x is to his right, +y up and -z where the muzzle points.
 */
data class Sockets(
    /** Where the round leaves. A blade has its tip here. */
    val muzzle: Vec3,

    /**
     * Where the middle of the stock meets the shoulder pocket. The rocket's faces down onto the top of the shoulder.
     */
    val butt: Vec3? = null,

    /** The surface that the left palm presses on. */
    val support: Vec3? = null,
    val sight: SightLine? = null,

    /** The magazine well, the loading port, the feed cover or the breech. */
    val feed: Vec3? = null,

    /** What a hand pulls to work the action. */
    val bolt: Vec3? = null,
) {
    /** The middle of the closed right hand. Every weapon is measured from here. */
    val grip get() = Vec3.ZERO
}

private fun at(ahead: Double, up: Double, right: Double = 0.0) = Vec3(right, up, -ahead)

/** Proportions typical of each kind of weapon, until a finished mesh gives its own. */
val SOCKETS: Map<Weapon, Sockets> = mapOf(
    Weapon.KHUKRI to Sockets(muzzle = at(0.31, -0.03)),
    Weapon.PISTOL to Sockets(
        muzzle = at(0.15, 0.07),
        support = at(0.02, -0.01, -0.03),
        sight = SightLine(rear = at(-0.04, 0.085), front = at(0.14, 0.085)),
        feed = at(-0.01, -0.06),
        bolt = at(-0.03, 0.075),
    ),
    Weapon.SMG to Sockets(
        muzzle = at(0.33, 0.085),
        butt = at(-0.35, 0.06),
        support = at(0.21, 0.05),
        sight = SightLine(rear = at(-0.05, 0.13), front = at(0.30, 0.13)),
        // The box goes in from the left.
        feed = at(0.12, 0.085, -0.035),
        bolt = at(0.02, 0.09, 0.03),
    ),
    Weapon.SHOTGUN to Sockets(
        muzzle = at(0.68, 0.06),
        butt = at(-0.32, 0.0),
        support = at(0.36, 0.02),
        sight = SightLine(rear = at(0.02, 0.085), front = at(0.66, 0.085)),
        feed = at(0.13, 0.02),
        // The pump.
        bolt = at(0.36, 0.02),
    ),
    Weapon.INSAS to Sockets(
        muzzle = at(0.67, 0.09),
        butt = at(-0.28, 0.05),
        support = at(0.34, 0.055),
        sight = SightLine(rear = at(-0.03, 0.15), front = at(0.58, 0.15)),
        feed = at(0.12, 0.045),
        bolt = at(0.21, 0.10, -0.03),
    ),
    Weapon.AK to Sockets(
        muzzle = at(0.61, 0.09),
        butt = at(-0.27, 0.05),
        support = at(0.31, 0.055),
        sight = SightLine(rear = at(0.20, 0.145), front = at(0.55, 0.145)),
        feed = at(0.12, 0.045),
        bolt = at(0.09, 0.095, 0.035),
    ),
    Weapon.CARBINE to Sockets(
        muzzle = at(0.53, 0.085),
        butt = at(-0.27, 0.07),
        support = at(0.28, 0.05),
        sight = SightLine(rear = at(-0.02, 0.145), front = at(0.36, 0.145)),
        feed = at(0.10, 0.03),
        bolt = at(-0.06, 0.105),
    ),
    Weapon.LMG to Sockets(
        muzzle = at(0.92, 0.09),
        butt = at(-0.32, 0.06),
        support = at(0.33, 0.03),
        sight = SightLine(rear = at(0.06, 0.17), front = at(0.84, 0.17)),
        feed = at(0.17, 0.12),
        bolt = at(0.10, 0.08, 0.05),
    ),
    Weapon.DMR to Sockets(
        muzzle = at(0.86, 0.09),
        butt = at(-0.34, 0.04),
        support = at(0.35, 0.055),
        sight = SightLine(rear = at(-0.05, 0.17), front = at(0.28, 0.17)),
        feed = at(0.13, 0.045),
        bolt = at(0.10, 0.095, 0.035),
    ),
    Weapon.SNIPER to Sockets(
        muzzle = at(0.86, 0.08),
        butt = at(-0.34, 0.05),
        support = at(0.35, 0.04),
        sight = SightLine(rear = at(-0.04, 0.15), front = at(0.32, 0.15)),
        // Rounds go in one by one through the open action.
        feed = at(0.13, 0.095, 0.01),
        bolt = at(0.03, 0.065, 0.06),
    ),
    // It is held as mounted under a rifle and borrows that rifle's stock and grip. The rifle's barrel is in the way of
    // a centred sight. Its own barrel slides forward to open.
    Weapon.UBGL to Sockets(
        muzzle = at(0.28, 0.05),
        support = at(0.17, 0.02),
        sight = SightLine(rear = at(0.02, 0.12, -0.05), front = at(0.16, 0.12, -0.05)),
        feed = at(0.07, 0.04),
        bolt = at(0.17, 0.02),
    ),
    // A tube open at both ends. It rests on the shoulder and is loaded from behind. The sight has to clear
    // his head, and how far out that is remains an estimate until there is a head with a helmet.
    Weapon.ROCKET to Sockets(
        muzzle = at(0.42, 0.12),
        butt = at(-0.17, 0.05),
        support = at(0.16, 0.01),
        sight = SightLine(rear = at(-0.02, 0.18, -0.11), front = at(0.12, 0.18, -0.11)),
        feed = at(-0.62, 0.12),
        bolt = at(0.03, 0.10, 0.06),
    ),
)

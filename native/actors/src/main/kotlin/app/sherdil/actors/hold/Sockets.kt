package app.sherdil.actors.hold

import app.sherdil.rules.Weapon

/** Both ends of the line he looks along. On an optic they are the two ends of its axis. */
data class SightLine(val rear: Point, val front: Point)

/**
 * The places on one weapon that hands, eye, shoulder and effects use, for a right-handed soldier.
 * A null means that this weapon does not have the part. For the axes see Point.
 */
data class Sockets(
    /** Where the round leaves. A blade has its tip here. */
    val muzzle: Point,

    /** Where the middle of the stock meets the shoulder. */
    val butt: Point? = null,

    /** Where the left palm goes. */
    val support: Point? = null,
    val sight: SightLine? = null,

    /** The magazine well, the loading port, the feed cover or the breech. */
    val feed: Point? = null,

    /** What a hand pulls to work the action. */
    val bolt: Point? = null,

    /** Where the empty case comes out. */
    val ejection: Point? = null,
) {
    /** Every weapon is measured from the middle of the right palm. */
    val grip get() = ORIGIN
}

private val ORIGIN = Point(0.0, 0.0, 0.0)

private fun at(ahead: Double, up: Double, right: Double = 0.0) = Point(right, up, -ahead)

/** Proportions typical of each kind of weapon, until a finished mesh gives its own. */
val SOCKETS: Map<Weapon, Sockets> = mapOf(
    Weapon.KHUKRI to Sockets(muzzle = at(0.32, 0.03)),
    Weapon.PISTOL to Sockets(
        muzzle = at(0.15, 0.07),
        support = at(0.02, -0.01, -0.03),
        sight = SightLine(rear = at(-0.04, 0.085), front = at(0.14, 0.085)),
        feed = at(-0.01, -0.06),
        bolt = at(-0.03, 0.075),
        ejection = at(0.05, 0.08, 0.01),
    ),
    Weapon.SMG to Sockets(
        muzzle = at(0.33, 0.085),
        butt = at(-0.35, 0.06),
        support = at(0.21, 0.05),
        sight = SightLine(rear = at(-0.05, 0.13), front = at(0.30, 0.13)),
        // The box goes in from the left.
        feed = at(0.12, 0.085, -0.035),
        bolt = at(0.02, 0.09, 0.03),
        ejection = at(0.12, 0.085, 0.02),
    ),
    Weapon.SHOTGUN to Sockets(
        muzzle = at(0.68, 0.06),
        butt = at(-0.32, 0.0),
        support = at(0.36, 0.02),
        sight = SightLine(rear = at(0.02, 0.085), front = at(0.66, 0.085)),
        feed = at(0.13, 0.02),
        // The pump.
        bolt = at(0.36, 0.02),
        ejection = at(0.13, 0.06, 0.02),
    ),
    Weapon.INSAS to Sockets(
        muzzle = at(0.67, 0.09),
        butt = at(-0.28, 0.05),
        support = at(0.34, 0.055),
        sight = SightLine(rear = at(-0.03, 0.15), front = at(0.58, 0.15)),
        feed = at(0.12, 0.045),
        bolt = at(0.21, 0.10, -0.03),
        ejection = at(0.09, 0.095, 0.02),
    ),
    Weapon.AK to Sockets(
        muzzle = at(0.61, 0.09),
        butt = at(-0.27, 0.05),
        support = at(0.31, 0.055),
        sight = SightLine(rear = at(0.20, 0.145), front = at(0.55, 0.145)),
        feed = at(0.12, 0.045),
        bolt = at(0.09, 0.095, 0.035),
        ejection = at(0.08, 0.095, 0.02),
    ),
    Weapon.CARBINE to Sockets(
        muzzle = at(0.53, 0.085),
        butt = at(-0.27, 0.07),
        support = at(0.28, 0.05),
        sight = SightLine(rear = at(-0.02, 0.145), front = at(0.36, 0.145)),
        feed = at(0.10, 0.03),
        bolt = at(-0.06, 0.105),
        ejection = at(0.09, 0.085, 0.02),
    ),
    Weapon.LMG to Sockets(
        muzzle = at(0.92, 0.09),
        butt = at(-0.32, 0.06),
        support = at(0.33, 0.03),
        sight = SightLine(rear = at(0.06, 0.17), front = at(0.84, 0.17)),
        feed = at(0.17, 0.12),
        bolt = at(0.10, 0.08, 0.05),
        // Belt guns drop their cases.
        ejection = at(0.17, 0.03),
    ),
    Weapon.DMR to Sockets(
        muzzle = at(0.86, 0.09),
        butt = at(-0.34, 0.04),
        support = at(0.35, 0.055),
        sight = SightLine(rear = at(-0.05, 0.17), front = at(0.28, 0.17)),
        feed = at(0.13, 0.045),
        bolt = at(0.10, 0.095, 0.035),
        ejection = at(0.10, 0.095, 0.02),
    ),
    Weapon.SNIPER to Sockets(
        muzzle = at(0.86, 0.08),
        butt = at(-0.34, 0.05),
        support = at(0.35, 0.04),
        sight = SightLine(rear = at(-0.04, 0.15), front = at(0.32, 0.15)),
        // Rounds go in one by one through the open action, where the empty case comes out.
        feed = at(0.13, 0.095, 0.01),
        bolt = at(0.03, 0.065, 0.06),
        ejection = at(0.13, 0.09, 0.02),
    ),
    // Under a rifle it leans on that rifle's stock and has none of its own. The barrel slides forward to open.
    Weapon.UBGL to Sockets(
        muzzle = at(0.28, 0.05),
        support = at(0.17, 0.02),
        sight = SightLine(rear = at(0.02, 0.12), front = at(0.16, 0.12)),
        feed = at(0.07, 0.04),
        bolt = at(0.17, 0.02),
        ejection = at(0.07, 0.02),
    ),
    // A tube open at both ends. It rests on the shoulder and is loaded and emptied from behind.
    Weapon.ROCKET to Sockets(
        muzzle = at(0.42, 0.12),
        butt = at(-0.17, 0.05),
        support = at(0.16, 0.01),
        sight = SightLine(rear = at(-0.02, 0.18, -0.07), front = at(0.12, 0.18, -0.07)),
        feed = at(-0.62, 0.12),
        bolt = at(0.03, 0.10, 0.06),
        ejection = at(-0.62, 0.12),
    ),
)

package app.sherdil.game.bake

import app.sherdil.actors.hold.Sockets
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.lidEnds
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.colour
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.at
import app.sherdil.actors.rig.tools.block
import app.sherdil.rules.Weapon

private const val BLACK = 0x293134
private const val STEEL = 0x424D51
private const val EDGE = 0x656D6B
private const val STOCK = 0x585A49
private const val BLUE = 0x586369
private val origin = Frame(Vec3.ZERO)

/** Closed assembly in the grip frame. Only the bolt or cover is written with role 124. */
internal fun patrolActionGun(weapon: Weapon, action: MutableList<Item>): List<Item> {
    val sockets = SOCKETS.getValue(weapon)
    return when (weapon) {
        Weapon.SNIPER -> patrolSniper(sockets, action)
        Weapon.LMG -> patrolLmg(sockets, action)
        else -> error("No action mesh for " + weapon.id)
    }
}

private fun detail(at: Vec3, w: Double, h: Double, d: Double, tint: Int) =
    block(at, Vec3(w, h, d), colour(tint), Surface.METAL).at(origin)

private fun tube(a: Double, b: Double, y: Double, d: Double, tint: Int) =
    shell(tint, Ring(a, y, d, d), Ring(b, y, d, d), cut = .414)

private fun MutableList<Item>.butt(butt: Vec3, wide: Double, tint: Int) {
    val heel = -butt.z
    add(shell(BLACK, Ring(heel, butt.y, wide - .005, .101),
        Ring(heel + .015, butt.y, wide, .108)))
    add(shell(tint, Ring(heel + .014, butt.y, wide -.001, .104),
        Ring(heel + .078, butt.y + .022, wide, .087),
        Ring(-.091, .058, .043, .062), Ring(-.036, .065, .043, .061), cut = .55))
}

private fun patrolSniper(s: Sockets, action: MutableList<Item>): List<Item> = buildList {
    butt(checkNotNull(s.butt), .047, STOCK)
    val muzzle = s.muzzle
    val bore = muzzle.y
    val end = -muzzle.z
    val feed = checkNotNull(s.feed)
    val port = -feed.z
    val knob = checkNotNull(s.bolt)
    val (rear, front) = checkNotNull(s.sight)
    add(block(Vec3.ZERO, Vec3(.032, .102, .046), colour(BLACK), Surface.METAL).at(s.grip))
    add(detail(Vec3(0.0, .029, -.048), .016, .008, .066, BLACK))
    add(detail(Vec3(0.0, .040, -.077), .016, .030, .009, BLACK))

    // The lowered centre of the receiver leaves the loading port open between its shoulders.
    add(shell(STEEL, Ring(-.058, .073, .039, .059), Ring(-.027, .067, .050, .063),
        Ring(.174, .073, .052, .064), Ring(.210, bore, .043, .051)))
    add(tube(-.049, port - .058, .112, .034, BLUE))
    add(tube(port + .049, .228, .108, .032, BLUE))
    for (side in listOf(-1, 1)) {
        val x = side * .021
        add(detail(Vec3(x, .109, feed.z), .008, .017, .109, EDGE))
        add(detail(Vec3(x * 1.19, .090, -.070), .004, .008, .116, BLACK))
    }

    // The visible bolt rides above the recessed opening. The handle drops outside the stock.
    action += tube(-.019, port + .012, .117, .016, EDGE)
    action += detail(Vec3(.026, .114, knob.z), .043, .008, .010, STEEL)
    action += detail(Vec3(knob.x - .010, .090, knob.z), .011, .050, .010, STEEL)
    action += shell(BLACK, Ring(-knob.z - .009, knob.y, .010, .010),
        Ring(-knob.z - .005, knob.y, .018, .017),
        Ring(-knob.z + .007, knob.y, .018, .017),
        Ring(-knob.z + .012, knob.y, .011, .012)).mesh.at(Frame(Vec3(knob.x, 0.0, 0.0)))

    // Raised cheek pad, warm-to-grey chassis and a shaded, tapered objective.
    add(shell(BLACK, Ring(-.222, .079, .036, .023), Ring(-.199, .086, .038, .026),
        Ring(-.097, .084, .036, .023)))
    val hand = -checkNotNull(s.support).at.z
    add(shell(STOCK, Ring(.182, .073, .049, .049), Ring(.232, .075, .053, .052),
        Ring(hand + .075, .074, .044, .042), Ring(hand + .128, .078, .036, .035)))
    add(tube(.210, end - .064, bore, .021, BLUE))
    add(tube(end - .064, end - .012, bore, .028, BLACK))
    add(tube(end - .012, end, bore, .025, EDGE))
    add(detail(Vec3(0.0, .109, -.002), .023, .039, .023, STEEL))
    add(detail(Vec3(0.0, .112, -.191), .026, .045, .022, STEEL))
    val scope = rear.y
    add(shell(BLUE, Ring(-rear.z, scope, .041, .041), Ring(-rear.z + .032, scope, .042, .042),
        Ring(.071, scope, .028, .028), Ring(.196, scope, .028, .028),
        Ring(-front.z - .080, scope, .046, .046), Ring(-front.z, scope, .046, .046), cut = .43))
    add(tube(-front.z - .004, -front.z + .001, scope, .037, 0x3B565C))
    add(detail(Vec3(0.0, scope + .021, -.106), .024, .015, .019, BLACK))
}

private fun patrolLmg(s: Sockets, action: MutableList<Item>): List<Item> = buildList {
    butt(checkNotNull(s.butt), .052, STOCK)
    val bore = s.muzzle.y
    val end = -s.muzzle.z
    val feed = checkNotNull(s.feed)
    val (pivot, tail) = lidEnds(feed, 0.0)
    val hinge = -pivot.z
    val back = -tail.z
    val (rear, front) = checkNotNull(s.sight)

    add(block(Vec3.ZERO, Vec3(.034, .106, .046), colour(BLACK), Surface.METAL).at(s.grip))
    add(detail(Vec3(0.0, .025, -.052), .018, .006, .071, BLACK))
    add(detail(Vec3(0.0, .037, -.083), .018, .032, .010, BLACK))
    add(shell(STEEL, Ring(-.066, .072, .041, .067), Ring(-.031, .071, .059, .080),
        Ring(.228, .076, .061, .087), Ring(.284, .077, .051, .068)))
    // The feed tray and its raised guides remain attached when the lid opens.
    add(detail(Vec3(0.0, feed.y - .001, feed.z), .043, .009, .156, BLACK))
    for (side in listOf(-1, 1)) {
        add(detail(Vec3(side * .028, .127, feed.z), .009, .028, .159, STEEL))
        add(detail(Vec3(side * .027, .138, feed.z), .006, .008, .151, EDGE))
        add(detail(Vec3(side * .036, pivot.y, pivot.z), .008, .018, .018, BLUE))
    }
    action += shell(BLUE, Ring(back, tail.y + .005, .052, .022),
        Ring(back + .017, tail.y + .006, .066, .024),
        Ring(hinge - .020, pivot.y + .006, .066, .024),
        Ring(hinge, pivot.y + .003, .049, .018), cut = .53)
    // Folds on the outside of the cover also rise with it.
    for (side in listOf(-1, 1)) {
        action += detail(Vec3(side * .016, .167, feed.z), .005, .006, .109, EDGE)
    }

    // Long air jacket and a short, cooler steel break give the carried gun a clear silhouette.
    val hand = -checkNotNull(s.support).at.z
    add(shell(STOCK, Ring(.237, .076, .050, .050), Ring(.291, .074, .056, .051),
        Ring(hand + .099, .076, .046, .049), Ring(hand + .140, .083, .041, .042)))
    for (side in listOf(-1, 1)) for (i in 0..3) {
        add(detail(Vec3(side * (.027 - i * .0015), .085, -.295 - .020 * i),
            .003, .010, .009, BLACK))
    }
    add(tube(hand + .130, end - .071, bore, .023, BLUE))
    add(tube(end - .071, end - .033, bore, .037, BLACK))
    add(tube(end - .033, end, bore, .031, EDGE))

    // Keep the rear bridge outside the moving lid, with the paint at the existing eye line.
    add(shell(STEEL, Ring(-rear.z - .012, rear.y - .035, .030, .074),
        Ring(-rear.z + .012, rear.y - .035, .022, .074)))
    add(shell(STEEL, Ring(-front.z - .018, front.y - .039, .020, .081),
        Ring(-front.z + .011, front.y - .036, .014, .075)))
    add(detail(front + Vec3(0.0, -.002, 0.0), .005, .008, .009, 0xC5AD78))
}

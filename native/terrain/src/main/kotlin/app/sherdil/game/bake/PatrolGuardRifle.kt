package app.sherdil.game.bake

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.Sockets
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.colour
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.MeshBuilder
import app.sherdil.actors.rig.tools.at
import app.sherdil.actors.rig.tools.block
import app.sherdil.rules.Weapon

private const val INK = 0x292D32
private const val EDGE = 0x616565

private fun MutableList<Item>.accent(point: Vec3, width: Double, height: Double, depth: Double, rgb: Int) {
    add(block(point, Vec3(width, height, depth), colour(rgb), Surface.METAL).at(Frame(Vec3.ZERO)))
}

/** Preserve the two sight marks, the hand's rake and the effect anchor. */
private fun MutableList<Item>.fittings(s: Sockets, start: Double, grip: Int) {
    add(shell(grip, Ring(.0, .051, .028, .043), Ring(.0, -.03, .028, .038),
        Ring(.0, -.05, .030, .041), hanging = true, cut = .55).mesh.at(s.grip))
    val y = s.muzzle.y
    val end = -s.muzzle.z
    add(shell(INK, Ring(start, y, .023, .023), Ring(end - .066, y, .019, .019),
        Ring(end - .064, y, .027, .027), Ring(end - .040, y, .027, .027), Ring(end - .038, y, .021, .021),
        Ring(end - .022, y, .021, .021),
        Ring(end - .020, y, .029, .029), Ring(end, y, .029, .029), cut = .414))
    val (rear, front) = s.sight!!
    for (tip in listOf(rear, front)) {
        val height = tip.y - .006 - y
        accent(Vec3(.0, y + height / 2, tip.z), .015, height, .014, INK)
    }
    for (side in listOf(-1, 1)) accent(rear + Vec3(.008 * side, .0, .0), .006, .016, .01, EDGE)
    for (side in listOf(-1, 1)) {
        accent(front + Vec3(.009 * side, -.006, .0), .004, .029, .012, INK)
    }
    accent(front - Vec3.UP * .004, .005, .021, .006, 0xD2AF6D)
}

/** A broad chestnut silhouette and curved dark box distinguish the sentry at dusk. */
internal fun patrolGuardRifle(magazine: MutableList<Item>): List<Item> = buildList {
    val s = SOCKETS.getValue(Weapon.AK)
    val butt = s.butt!!
    val heel = -butt.z
    val y = butt.y
    val wood = 0x80472D
    add(shell(INK, Ring(heel, y, .039, .121), Ring(heel + .016, y, .042, .121)))
    add(shell(wood, Ring(heel + .015, y, .041, .113), Ring(-.202, .039, .042, .089),
        Ring(-.128, .054, .038, .057), Ring(-.044, .067, .031, .044), cut = .51))
    add(shell(0x434750, Ring(-.059, .070, .038, .055), Ring(-.028, .075, .042, .079),
        Ring(.164, .075, .042, .078), Ring(.210, .077, .039, .057)))
    add(shell(EDGE, Ring(-.044, .103, .027, .021), Ring(.011, .111, .032, .026),
        Ring(.183, .108, .030, .023), cut = .43))
    // Both sides of the receiver need to read when the guard rolls away.
    for (side in listOf(-1, 1)) {
        val x = .0214 * side
        accent(Vec3(x, .091, -.067), .0028, .017, .131, INK)
        accent(Vec3(x, .085, -.097), .003, .006, .067, EDGE)
        for (z in listOf(.016, -.134)) accent(Vec3(x, .061, z), .003, .009, .009, EDGE)
    }
    accent(Vec3(.0, .015, -.045), .011, .009, .061, INK)
    accent(Vec3(.0, .027, -.069), .011, .028, .010, INK)
    val feed = s.feed!!
    val lip = -feed.z
    val curve = arrayOf(Ring(lip, feed.y, .035, .067), Ring(lip, -.018, .035, .067),
        Ring(lip + .007, -.055, .034, .066), Ring(lip + .021, -.085, .033, .064),
        Ring(lip + .046, -.117, .033, .062))
    magazine.add(shell(0x363B40, *curve, hanging = true))
    // Trace fine raised edges along the existing curve without adding
    // hidden faces on the inside of the magazine.
    val ribs = MeshBuilder()
    for (side in listOf(-1, 1)) for (rib in listOf(-.012, .012)) {
        val normal = Vec3(side.toDouble(), .0, .0)
        val edges = curve.map { key ->
            val x = side * (key.width * .5 + .0008)
            val z = -key.ahead + rib
            fun corner(dz: Double) =
                ribs.vertex(Vec3(x, key.y, z + dz), normal, z + dz, key.y, colour(EDGE))
            corner(-.0025 * side) to corner(.0025 * side)
        }
        edges.zipWithNext().forEach { (a, b) ->
            ribs.triangle(Surface.METAL, a.first, a.second, b.second)
            ribs.triangle(Surface.METAL, a.first, b.second, b.first)
        }
    }
    magazine.add(ribs.build().at(Frame(Vec3.ZERO)))
    magazine.add(shell(INK, Ring(lip + .042, -.112, .038, .069),
        Ring(lip + .048, -.1205, .038, .067), hanging = true))
    val palm = s.support!!.at
    val fore = -palm.z + .079
    add(shell(wood, Ring(.195, palm.y, .04, .055), Ring(-palm.z, palm.y, .042, .047),
        Ring(fore, palm.y + .009, .037, .038), cut = .45))
    add(shell(0x70472D, Ring(.218, .105, .032, .029), Ring(fore, .104, .031, .027), cut = .45))
    add(shell(INK, Ring(fore - .011, .089, .041, .068), Ring(fore + .006, .09, .039, .061)))
    add(shell(0x464B53, Ring(fore, .108, .016, .018), Ring(.456, .106, .015, .018),
        Ring(.480, .09, .015, .018), cut = .46))
    for (i in 0..3) accent(Vec3(.0, .101, -.252 - .032 * i), .036, .011, .016, INK)
    add(shell(INK, Ring(.448, .098, .027, .036), Ring(.459, .098, .027, .036),
        Ring(.487, .090, .025, .025)))
    fittings(s, fore, 0x684531)
}

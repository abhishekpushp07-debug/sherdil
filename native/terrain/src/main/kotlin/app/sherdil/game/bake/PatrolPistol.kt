package app.sherdil.game.bake

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.colour
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.MeshBuilder
import app.sherdil.actors.rig.tools.at
import app.sherdil.actors.rig.tools.block
import app.sherdil.rules.Weapon
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val origin = Frame(Vec3.ZERO)
private const val FRAME = 0x333A3B
private const val STEEL = 0x525D64
private const val RECESS = 0x272F34
private const val EDGE = 0x7A8180

/** Grip-space sidearm. The only moving mesh is baked seated at the existing feed socket. */
internal fun patrolPistol(magazine: MutableList<Item>): List<Item> = buildList {
    val sockets = SOCKETS.getValue(Weapon.PISTOL)
    val muzzle = sockets.muzzle
    val feed = checkNotNull(sockets.feed)
    val (rear, front) = checkNotNull(sockets.sight)
    fun detail(at: Vec3, width: Double, height: Double, depth: Double, tint: Int) {
        add(block(at, Vec3(width, height, depth), colour(tint), Surface.METAL).at(origin))
    }

    // Chamfered slide with a dark upper panel and a separate frame below.
    add(shell(STEEL, Ring(-.050, .068, .023, .021), Ring(-.040, .068, .031, .026),
        Ring(.128, .068, .030, .026), Ring(.144, .068, .025, .022)))
    add(shell(FRAME, Ring(-.045, .049, .022, .017), Ring(-.035, .047, .030, .024),
        Ring(.109, .047, .023, .016)))
    detail(Vec3(.001, .0812, -.050), .019, .0008, .018, RECESS)
    add(pistolRim(muzzle))

    // Inset tones and shallow cuts break up the slide without widening its hand envelope.
    val slideMarks = MeshBuilder()
    for (side in listOf(-1, 1)) {
        val x = side * .01555
        fun mark(y: Double, z: Double, height: Double, depth: Double, tint: Int) {
            val high = y + height / 2
            val low = y - height / 2
            val front = z - side * depth / 2
            val rear = z + side * depth / 2
            slideMarks.face(tint, Vec3(x, low, front), Vec3(x, high, front),
                Vec3(x, high, rear), Vec3(x, low, rear))
        }
        for (z in listOf(.014, .020, .026, .032)) mark(.068, z, .0115, .002, RECESS)
        mark(.063, -.090, .0012, .046, EDGE)
    }
    add(slideMarks.build().at(origin))

    add(pistolGrip(feed))
    add(pistolGuard())
    detail(Vec3(0.0, .030, -.047), .005, .019, .006, RECESS)
    detail(Vec3(0.0, .023, -.051), .005, .006, .007, RECESS)

    for (side in listOf(-1, 1)) {
        detail(rear + Vec3(side * .009, -.003, 0.0), .005, .014, .010, RECESS)
        detail(rear + Vec3(side * .009, .0008, .0051), .0028, .0026, .0012, EDGE)
    }
    detail(front + Vec3(0.0, -.002, .002), .006, .005, .011, RECESS)
    detail(front + Vec3(0.0, -.0003, .0071), .0028, .0025, .0011, 0xD9C081)

    // The visible floor plate is part of the same model as the magazine shaft.
    // The shaft stays inside a straight channel during the existing vertical pull.
    val well = -feed.z
    magazine += shell(0x4B555A,
        Ring(well, feed.y + .092, .015, .019),
        Ring(well, feed.y - .003, .019, .022),
        Ring(well, feed.y - .004, .026, .041),
        Ring(well, feed.y - .012, .027, .042),
        Ring(well, feed.y - .015, .023, .038), hanging = true)
}

private fun MeshBuilder.face(tint: Int, vararg points: Vec3) {
    val normal = ((points[1] - points[0]) cross (points.last() - points[0])).unit()
    val color = colour(tint)
    val ids = points.map { vertex(it, normal, it.z, it.y, color) }
    for (i in 2 until ids.size) triangle(Surface.METAL, ids[0], ids[i - 1], ids[i])
}

private fun pistolRim(muzzle: Vec3): Item {
    fun ring(radius: Double, inset: Double) = List(12) {
        val angle = -2 * PI * it / 12
        muzzle + Vec3(radius * cos(angle), radius * sin(angle), inset)
    }
    val lip = ring(.008, 0.0)
    val outside = ring(.010, .006)
    val opening = ring(.0047, 0.0)
    val floor = ring(.0038, .005)
    val mesh = MeshBuilder()
    for (i in lip.indices) {
        val j = (i + 1) % lip.size
        mesh.face(STEEL, outside[i], outside[j], lip[j], lip[i])
        mesh.face(EDGE, lip[i], lip[j], opening[j], opening[i])
        mesh.face(RECESS, opening[i], opening[j], floor[j], floor[i])
        mesh.face(0x182126, floor[i], floor[j], muzzle + Vec3(0.0, 0.0, .005))
    }
    return mesh.build().at(origin)
}

private fun pistolGrip(feed: Vec3): Item {
    // Outer sweep follows the 12-degree grip rake, within the original palm envelope.
    // The inner ring stays straight so neither seated nor withdrawing geometry enters the shell.
    fun ring(y: Double, x: Double, front: Double, rear: Double, bevel: Double) = listOf(
        Vec3(x, y, front + bevel), Vec3(x - bevel, y, front),
        Vec3(-x + bevel, y, front), Vec3(-x, y, front + bevel),
        Vec3(-x, y, rear - bevel), Vec3(-x + bevel, y, rear),
        Vec3(x - bevel, y, rear), Vec3(x, y, rear - bevel),
    )
    val heel = feed.y + .001
    val upper = .040
    val base = ring(heel, .0146, -.015, .032, .004)
    val middle = ring(-.024, .0148, -.023, .029, .004)
    val top = ring(upper, .0144, -.032, .026, .004)
    val baseWell = ring(heel, .0116, feed.z - .014, feed.z + .014, .001)
    val topWell = ring(upper, .0116, feed.z - .014, feed.z + .014, .001)
    val mesh = MeshBuilder()
    for (i in base.indices) {
        val j = (i + 1) % base.size
        val grip = if (i == 3 || i == 7) 0x484742 else FRAME
        mesh.face(grip, base[i], base[j], middle[j], middle[i])
        mesh.face(grip, middle[i], middle[j], top[j], top[i])
        mesh.face(RECESS, topWell[i], topWell[j], baseWell[j], baseWell[i])
        mesh.face(FRAME, base[i], baseWell[i], baseWell[j], base[j])
        mesh.face(FRAME, top[i], top[j], topWell[j], topWell[i])
    }
    return mesh.build().at(origin)
}

/** A bevel-free loop keeps the negative space clear at a distance. */
private fun pistolGuard(): Item {
    val outer = listOf(.043 to -.025, .043 to -.094, .029 to -.105,
        .006 to -.093, .000 to -.065, .008 to -.032)
    val inner = listOf(.037 to -.034, .037 to -.090, .028 to -.097,
        .012 to -.088, .007 to -.066, .014 to -.038)
    fun points(x: Double, profile: List<Pair<Double, Double>>) = profile.map { (y, z) -> Vec3(x, y, z) }
    val left = points(-.009, outer)
    val right = points(.009, outer)
    val insideLeft = points(-.009, inner)
    val insideRight = points(.009, inner)
    val mesh = MeshBuilder()
    for (i in outer.indices) {
        val j = (i + 1) % outer.size
        mesh.face(FRAME, right[i], insideRight[i], insideRight[j], right[j])
        mesh.face(FRAME, left[j], insideLeft[j], insideLeft[i], left[i])
        mesh.face(FRAME, right[i], right[j], left[j], left[i])
        mesh.face(RECESS, insideRight[j], insideRight[i], insideLeft[i], insideLeft[j])
    }
    return mesh.build().at(origin)
}

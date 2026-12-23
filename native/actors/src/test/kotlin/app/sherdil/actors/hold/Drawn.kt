package app.sherdil.actors.hold

import app.sherdil.actors.hold.tools.AHEAD
import app.sherdil.actors.hold.tools.SkinFace
import app.sherdil.actors.hold.tools.SkinPoint
import app.sherdil.actors.hold.tools.facesOf
import app.sherdil.actors.hold.tools.heldGun
import app.sherdil.actors.hold.tools.stand
import app.sherdil.actors.rig.Digit
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Measure
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.array
import app.sherdil.actors.rig.hand
import app.sherdil.actors.rig.knuckle
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.Mesh
import app.sherdil.rules.Weapon

/** All that is drawn of a weapon as one set of triangles in the weapon's own frame, read from the finished matrices. */
class Drawn(items: List<Item>, gun: Frame) {
    val places: FloatArray
    val corners: IntArray

    init {
        val back = gun.inverse()
        val all = ArrayList<Float>()
        val faces = ArrayList<Int>()
        for (item in items) {
            val base = all.size / 3
            for (v in 0 until item.mesh.vertices) {
                val p = back * item.at(v)
                all += p.x.toFloat()
                all += p.y.toFloat()
                all += p.z.toFloat()
            }
            for (part in item.mesh.parts.values) for (i in part) faces += i + base
        }
        places = all.toFloatArray()
        corners = faces.toIntArray()
    }

    private fun Item.at(v: Int): Vec3 {
        val (x, y, z) = List(3) { mesh.places[v * 3 + it].toDouble() }
        fun row(a: Int) = palette[a] * x + palette[4 + a] * y + palette[8 + a] * z + palette[12 + a]
        return Vec3(row(0), row(1), row(2))
    }

    val points by lazy { List(places.size / 3) { Vec3(places[it * 3].toDouble(), places[it * 3 + 1].toDouble(), places[it * 3 + 2].toDouble()) } }

    /** Every corner to a tenth of a millimetre. */
    val keys by lazy { points.map { p -> listOf(p.x, p.y, p.z).map { Math.round(it * 1e4) } } }

    fun holds(p: Vec3) = Measure.winding(places, corners, p.array()) > 0.5

    /** Metres to the metal, and nothing inside it. */
    fun gap(p: Vec3) = if (holds(p)) 0.0 else Measure.distance(places, corners, p.array())

    private val faces by lazy {
        corners.toList().chunked(3).map { t -> SkinFace(t.map { SkinPoint(points[it], Vec3.UP) }) }.filter { it.area > 1e-10 }
    }

    /**
     * Metres to the metal, below 0 inside it. Inside, only a way that leads into the open counts: a stock hides the part of a receiver
     * that lies in it, and that part is no way out.
     */
    fun signed(p: Vec3): Double {
        if (!holds(p)) return Measure.distance(places, corners, p.array())
        val ways = faces.map { it.nearest(p).at }.map { it to (it - p).length }.sortedBy { it.second }
        return -(ways.firstOrNull { (at, far) -> far > 1e-6 && !holds(at + (at - p) * (0.0004 / far)) } ?: ways.last()).second
    }
}

fun Mesh.points() = List(vertices) { Vec3(places[it * 3].toDouble(), places[it * 3 + 1].toDouble(), places[it * 3 + 2].toDouble()) }

/**
 * How one glove lies on the drawn weapon, in millimetres: [palm] is the nearest piece of the palm, below 0 inside, and [near] the share of
 * the palm within a centimetre. [deep] is how far each digit goes in.
 */
class Grip(val weapon: Weapon, val side: Side, val palm: Double, val near: Double, val deep: Map<Digit, Double>) {
    override fun toString() = "%s %s: palm %.1f mm off with %.0f%% of it near, fingers in by ".format(weapon, side, palm, near * 100) + deep.entries.joinToString { "%s %.1f".format(it.key, it.value) }
}

/** Both gloves of the soldier at rest behind his sights, on the weapon as it is drawn. The khukri needs only one. */
fun grips(weapon: Weapon): List<Grip> {
    val held = hold(weapon, stand(), 0.0, 0.0, AHEAD)
    val back = held.gun.inverse()
    val metal = Drawn(heldGun(weapon, held.gun), held.gun)
    val man = solve(held.pose)
    return Side.entries.filter { it == Side.RIGHT || SOCKETS.getValue(weapon).support != null }.map { side ->
        val digits = Digit.entries.associateWith { digit -> facesOf(held.pose, (1..3).map { knuckle(side, digit, it) }.toSet()).flatMap { it.corners }.map { back * it.at }.distinct() }
        val out = man[hand(side)].turn * Vec3(-side.sign.toDouble(), 0.0, 0.0)
        val palm = facesOf(held.pose, setOf(hand(side))).filter { it.middle.out dot out > 0.5 }.map { metal.signed(back * it.middle.at) * 1000 to it.area }
        fun gap(p: Vec3) = metal.signed(p) * 1000
        Grip(weapon, side, palm.minOf { it.first }, palm.filter { it.first < 10 }.sumOf { it.second } / palm.sumOf { it.second }, digits.mapValues { (_, points) -> -points.minOf(::gap) })
    }
}

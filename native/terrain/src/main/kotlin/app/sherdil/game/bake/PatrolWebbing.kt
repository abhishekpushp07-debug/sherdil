package app.sherdil.game.bake

import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.colour
import app.sherdil.actors.rig.tools.Follows
import app.sherdil.actors.rig.tools.JACKET
import app.sherdil.actors.rig.tools.Mesh
import app.sherdil.actors.rig.tools.MeshBuilder
import app.sherdil.actors.rig.tools.skinAt
import app.sherdil.actors.rig.tools.slope

/** Raised webbing shares the jacket's bind surface and joint weights. Its lower ends run into the belt. */
internal fun patrolWebbing(): Mesh = MeshBuilder().apply {
    val dyedCotton = colour(0x6D6044)
    val edgeCotton = colour(0x423B2F)
    val shoulder = listOf(
        Station(.121, 1.016, .0, 1.0, .018),
        Station(.122, 1.202, .0, 1.0, .021),
        Station(.119, 1.326, .08, 1.0, .023),
        Station(.119, 1.389, .48, .87, .024),
        Station(.115, 1.392, 1.0, .0, .024),
        Station(.115, 1.380, .51, -.86, .022),
        Station(.120, 1.251, .0, -1.0, .021),
        Station(.122, 1.016, .0, -1.0, .018),
    )

    fun row(station: Station, across: Vec3): IntArray {
        val start = Vec3(station.x, station.y, .0)
        val out = Vec3(.0, station.up, station.back)
        return IntArray(4) { corner ->
            val width = if (corner < 2) -station.halfWidth else station.halfWidth
            val inner = corner == 0 || corner == 3
            val base = jacketSurface(start + across * width, out)
            val normal = JACKET.slope(base).unit()
            val point = base + normal * (if (inner) -.001 else .007)
            vertex(point, normal, width, base.y, if (inner) edgeCotton else dyedCotton, skinAt(base, Follows.JACKET))
        }
    }

    fun sew(first: IntArray, second: IntArray, reverse: Boolean, sides: IntRange = 0..2) {
        for (side in sides) {
            val a = first[side]
            val b = first[side + 1]
            val c = second[side + 1]
            val d = second[side]
            if (reverse) {
                triangle(Surface.WEBBING, a, c, b)
                triangle(Surface.WEBBING, a, d, c)
            } else {
                triangle(Surface.WEBBING, a, b, c)
                triangle(Surface.WEBBING, a, c, d)
            }
        }
    }

    for (side in listOf(-1, 1)) {
        val fitted = shoulder.map { row(it.copy(x = it.x * side), Vec3.RIGHT) }
        fitted.zipWithNext().forEach { (a, b) -> sew(a, b, false) }
    }
    // The low bridge ties the two shoulder straps together and sits inside their edges.
    val bridge = listOf(-.108, .0, .108).map { row(Station(it, 1.292, .0, 1.0, .016), Vec3.UP) }
    bridge.zipWithNext().forEach { (a, b) -> sew(a, b, true, 1..2) }
}.build()

private data class Station(val x: Double, val y: Double, val up: Double, val back: Double, val halfWidth: Double)

private fun jacketSurface(start: Vec3, out: Vec3): Vec3 {
    check(JACKET.at(start) < .0 && JACKET.at(start + out * .28) > .0)
    var inside = .0
    var outside = .28
    repeat(12) {
        val mid = (inside + outside) * .5
        if (JACKET.at(start + out * mid) < .0) inside = mid else outside = mid
    }
    return start + out * outside
}

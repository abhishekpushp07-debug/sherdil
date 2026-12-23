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

/** Sentry-only textile volumes fitted to the jacket in bind space. */
internal fun sentryCarrier(): Mesh = MeshBuilder().apply {
    val shell = colour(0x333934)
    val binding = colour(0x232a26)
    val web = colour(0x4d5145)
    val pouch = colour(0x40463c)
    val flap = colour(0x4b4d41)
    val buckle = colour(0x252b26)

    fun corner(at: Vec3, direction: Vec3, lift: Double, tone: Vec3): Int {
        val base = carrierSurface(at, direction)
        return vertex(base + direction * lift, direction, at.x, at.y, tone, skinAt(base, Follows.JACKET))
    }

    fun face(a: Int, b: Int, c: Int, flip: Boolean) {
        if (flip) triangle(Surface.CANVAS, a, c, b) else triangle(Surface.CANVAS, a, b, c)
    }

    // Each shallow volume follows the torso and closes with a broad cloth face.
    fun volume(outline: List<Pair<Double, Double>>, direction: Vec3, lift: Double, rise: Double,
        bevel: Double, tone: Vec3, rim: Vec3, fitted: Boolean = false) {
        val mx = outline.map { it.first }.average()
        val my = outline.map { it.second }.average()
        val flip = direction.z < .0
        val lower = outline.map { (x, y) -> corner(Vec3(x, y, .0), direction, lift, rim) }
        val upper = outline.map { (x, y) ->
            corner(Vec3(mx + (x - mx) * bevel, my + (y - my) * bevel, .0), direction, lift + rise, tone)
        }
        for (i in outline.indices) {
            val j = (i + 1) % outline.size
            face(lower[i], lower[j], upper[j], flip)
            face(lower[i], upper[j], upper[i], flip)
        }
        if (fitted) {
            // A broad plate needs centre vertices so the skinned surface
            // follows the convex jacket across both sides of the spine.
            val rows = outline.groupBy({ it.second }, { it.first }).toSortedMap()
            val contour = rows.map { (y, ends) ->
                val left = ends.min()
                val right = ends.max()
                IntArray(5) { i ->
                    val x = left + (right - left) * i / 4.0
                    corner(Vec3(mx + (x - mx) * bevel, my + (y - my) * bevel, .0),
                        direction, lift + rise, tone)
                }
            }
            contour.zipWithNext().forEach { (a, b) ->
                for (i in 0..3) {
                    face(a[i], a[i + 1], b[i + 1], flip)
                    face(a[i], b[i + 1], b[i], flip)
                }
            }
        } else {
            for (i in 1 until outline.lastIndex) face(upper[0], upper[i], upper[i + 1], flip)
        }
    }

    fun rectangle(x: Double, y: Double, width: Double, height: Double, cut: Double): List<Pair<Double, Double>> {
        val left = x - width / 2
        val right = x + width / 2
        val low = y - height / 2
        val high = y + height / 2
        return listOf(left + cut to low, right - cut to low, right to low + cut, right to high - cut,
            right - cut to high, left + cut to high, left to high - cut, left to low + cut)
    }

    val front = Vec3.FORWARD
    val back = -Vec3.FORWARD
    val plate = listOf(-.119 to 1.035, .119 to 1.035, .157 to 1.087, .157 to 1.211,
        .133 to 1.273, .117 to 1.338, -.117 to 1.338, -.133 to 1.273, -.157 to 1.211, -.157 to 1.087)
    volume(plate, front, -.004, .027, .95, shell, binding, fitted = true)
    volume(plate, back, -.004, .031, .94, shell, binding, fitted = true)

    // Three segmented sleeves and sewn-over lids keep separate seams at the base.
    for ((i, x) in listOf(-.092, .0, .092).withIndex()) {
        val y = 1.121 + if (i == 1) .004 else .0
        volume(rectangle(x, y, .080, .153, .009), front, .015, .045, .93, pouch, binding)
        volume(rectangle(x, y + .059, .083, .038, .006), front, .050, .013, .95, flap, binding)
        volume(rectangle(x, y + .016, .021, .051, .004), front, .054, .010, .91, web, buckle)
    }

    // The upper carrier stays flat for the weapon and shoulder pocket.
    volume(rectangle(.0, 1.257, .205, .035, .007), front, .018, .012, .97, web, binding)
    volume(rectangle(.0, 1.189, .192, .210, .014), back, .023, .037, .91, pouch, binding)
    volume(rectangle(-.058, 1.278, .069, .059, .008), back, .049, .016, .91, flap, binding)

    // Padded shoulder straps follow the collar arc, then disappear behind the plates.
    for (side in listOf(-1, 1)) {
        val stations = listOf(
            Triple(1.277, .0, -1.0), Triple(1.363, .29, -.92), Triple(1.408, .70, -.63),
            Triple(1.410, 1.0, .08), Triple(1.399, .61, .78), Triple(1.338, .14, .99),
            Triple(1.263, .0, 1.0),
        )
        val strap = stations.map { (y, up, z) ->
            val out = Vec3(.0, up, z).unit()
            intArrayOf(
                corner(Vec3(.104 * side - .022, y, .0), out, .007, binding),
                corner(Vec3(.104 * side - .020, y, .0), out, .023, web),
                corner(Vec3(.104 * side + .020, y, .0), out, .023, web),
                corner(Vec3(.104 * side + .022, y, .0), out, .007, binding),
            )
        }
        strap.zipWithNext().forEach { (a, b) ->
            for (edge in 0..2) {
                face(a[edge], b[edge], b[edge + 1], false)
                face(a[edge], b[edge + 1], a[edge + 1], false)
            }
        }
        // A broad side band and two cinches close the gap between the plates.
        for ((y, width) in listOf(1.108 to .047, 1.143 to .012, 1.176 to .012)) {
            val rows = listOf(-.71, -.37, .0, .37, .71).map { z ->
                val out = Vec3(side.toDouble(), .0, z).unit()
                intArrayOf(corner(Vec3(.0,y-width/2,.0),out,.014,binding),
                    corner(Vec3(.0,y+width/2,.0),out,.019,web))
            }
            rows.zipWithNext().forEach { (a, b) ->
                face(a[0], a[1], b[1], side < 0)
                face(a[0], b[1], b[0], side < 0)
            }
        }
    }
}.build()

private fun carrierSurface(start: Vec3, out: Vec3): Vec3 {
    var inside = .0
    var outside = .30
    repeat(12) {
        val mid = (inside + outside) * .5
        if (JACKET.at(start + out * mid) < .0) inside = mid else outside = mid
    }
    return start + out * outside
}

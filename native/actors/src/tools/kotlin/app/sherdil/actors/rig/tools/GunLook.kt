package app.sherdil.actors.rig.tools

import app.sherdil.actors.hold.tools.AHEAD
import app.sherdil.actors.hold.hold
import app.sherdil.actors.hold.tools.heldGun
import app.sherdil.actors.hold.tools.stand
import app.sherdil.actors.rig.*
import app.sherdil.rules.Weapon

private val PLACE = Frame(Vec3.ZERO, Quat.IDENTITY)

/** The middle of a mesh seen from the side, and the height of a picture twice as wide as high that holds it. */
private fun span(mesh: Mesh): Pair<Vec3, Double> {
    fun ends(axis: Int) = (axis until mesh.places.size step 3).let { all -> all.minOf { mesh.places[it] }.toDouble() to all.maxOf { mesh.places[it] }.toDouble() }
    val (low, high) = ends(1)
    val (front, back) = ends(2)
    return Vec3(0.0, (low + high) / 2, (front + back) / 2) to maxOf((back - front) * 0.52, (high - low) * 1.25)
}

/** Every weapon large, from its right, its left and above. */
fun guns() = sheet("guns", 3, Weapon.entries.flatMap { weapon ->
    val gun = GUNS.getValue(weapon)
    val (middle, height) = span(gun.whole)
    listOf(Triple("right", 90.0, 8.0), Triple("left, ahead", 310.0, 14.0), Triple("above", 90.0, 80.0)).map { (name, from, above) ->
        Cell("${weapon.id} $name", draw(listOf(gun.whole.at(PLACE)), Camera.around(middle, from, height, above, flat = true), 640, 310))
    }
})

/** Every weapon black at one scale, first [pixels] for the longest. Far meshes are what the size deserves. */
fun gunOutlines() = sheet("gun-outlines", 6, listOf(220, 60, 30).flatMap { pixels ->
    Weapon.entries.map { weapon ->
        val metres = 1.30 * 240 / pixels
        val gun = GUNS.getValue(weapon)
        val (middle, _) = span(gun.whole)
        val small = draw(listOf((if (pixels > 100) gun else FAR_GUNS.getValue(weapon)).whole.at(PLACE)), Camera.around(middle, 90.0, metres * 0.5, 0.0, flat = true), 240, 120, OUTLINE)
        Cell("${weapon.id} $pixels", small)
    }
})

/** The dressed man aiming each weapon, whole and close. */
fun armed() = sheet("armed", 6, Weapon.entries.flatMap { weapon ->
    val held = hold(weapon, stand(), crouch = 0.0, pitch = 0.0, bearing = AHEAD)
    val items = SOLDIER.posed(held.pose) + heldGun(weapon, held.gun)
    val hand = held.gun.at
    listOf(
        Cell("${weapon.id}", draw(items, Camera.around(Vec3(0.0, 0.92, -0.15), 60.0, 2.0), 330, 420)),
        Cell("his left", draw(items, Camera.around(hand + Vec3(-0.05, 0.0, -0.1), 300.0, 0.9), 330, 420)),
        Cell("his right", draw(items, Camera.around(hand, 80.0, 0.5), 330, 420)),
    )
})

/** What he puts into the guns that have no box. The reload pictures show them in his hand. */
fun looseRounds() = sheet("loose-rounds", 4, GUNS.filterValues { it.loose != null }.map { (weapon, model) ->
    val (middle, height) = span(model.loose!!)
    Cell(weapon.id, draw(listOf(model.loose.at(PLACE)), Camera.around(middle, 60.0, height * 2.2, 20.0, flat = true), 420, 330))
})

private val OUTLINE = Light(sunColour = Vec3.ZERO, sky = Vec3.ZERO, bounce = Vec3.ZERO, backdrop = Vec3(0.7, 0.7, 0.7), ground = Vec3(0.7, 0.7, 0.7))

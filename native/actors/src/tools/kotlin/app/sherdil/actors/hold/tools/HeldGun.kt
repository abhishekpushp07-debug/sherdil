package app.sherdil.actors.hold.tools

import app.sherdil.actors.hold.Handling
import app.sherdil.actors.hold.LID_END
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.lidHinge
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.colour
import app.sherdil.actors.rig.tools.FAR
import app.sherdil.actors.rig.tools.FAR_GUNS
import app.sherdil.actors.rig.tools.GUNS
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.at
import app.sherdil.actors.rig.tools.block
import app.sherdil.rules.Weapon

/**
 * The gun in his hands, seen from [away] metres. While he loads, the box or the loose round is where [hands] have it, the bolt as far
 * back as they pulled it and the feed cover as far open.
 */
fun heldGun(weapon: Weapon, gun: Frame, hands: Handling? = null, away: Double = 0.0): List<Item> {
    val models = if (away > FAR) FAR_GUNS else GUNS
    val model = models.getValue(weapon)
    // The grenade launcher hangs under a rifle, in the place of its box.
    val host = if (weapon == Weapon.UBGL) models.getValue(Weapon.INSAS).run { listOfNotNull(body, action) } else emptyList()
    if (hands == null) return (host + model.whole).map { it.at(gun) }
    val back = Frame(Vec3(0.0, 0.0, model.travel * hands.bolt), Quat.IDENTITY)
    return (host + model.body).map { it.at(gun) } + listOfNotNull(
        model.action?.at(gun * back),
        model.lid?.at(gun * cover(weapon, hands.lid)),
        hands.box?.let { (model.box ?: model.loose)?.at(gun * it.place) },
    )
}

private val STEEL = colour(0x3A3D40)

/** The feed cover on its hinge, [open] from 0 to 1. */
private fun cover(weapon: Weapon, open: Double) = lidHinge(SOCKETS.getValue(weapon).feed!!, open)

/** The name that the hold pictures and the film call it by, from the days when it drew blocks. */
fun blockGun(weapon: Weapon, gun: Frame, hands: Handling? = null, away: Double = 0.0) = heldGun(weapon, gun, hands, away)

/** The middle of the front end of the drawn barrel. */
fun tipOf(gun: Frame, blocks: List<Item>): Vec3 {
    val ahead = gun.turn * Vec3.FORWARD
    val corners = blocks.flatMap { it.corners() }
    val most = corners.maxOf { it dot ahead }
    val face = corners.filter { (it dot ahead) > most - 1e-4 }
    return face.reduce { a, b -> a + b } * (1.0 / face.size)
}

/** The feed cover: a plate over the belt, the short wall by which it hangs on its hinge, and the one it rests on at the back. */
fun lidBlocks(gun: Frame, open: Double): List<Item> {
    val hinge = gun * lidHinge(SOCKETS.getValue(Weapon.LMG).feed!!, open)
    return listOf(
        block(Vec3(0.0, LID_END.y + 0.006, LID_END.z / 2), Vec3(0.05, 0.012, LID_END.z), STEEL, Surface.METAL),
        block(Vec3(0.0, LID_END.y / 2 + 0.006, -0.004), Vec3(0.05, LID_END.y + 0.012, 0.008), STEEL, Surface.METAL),
        block(Vec3(0.0, LID_END.y / 2, LID_END.z - 0.004), Vec3(0.05, LID_END.y, 0.008), STEEL, Surface.METAL),
    ).map { it.at(hinge) }
}

/** The corners of a block where it is drawn. */
fun Item.corners() = (0 until mesh.vertices).map { i ->
    fun row(r: Int) = (0..2).sumOf { palette[it * 4 + r].toDouble() * mesh.places[i * 3 + it] } + palette[12 + r]
    Vec3(row(0), row(1), row(2))
}

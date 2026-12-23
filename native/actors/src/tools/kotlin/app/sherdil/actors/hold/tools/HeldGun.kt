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
import app.sherdil.actors.rig.tools.GUNS
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.at
import app.sherdil.actors.rig.tools.block
import app.sherdil.rules.Weapon

/** The gun in his hands. While he loads, the box is where [hands] have it and the bolt as far back as they pulled it. */
fun heldGun(weapon: Weapon, gun: Frame, hands: Handling? = null): List<Item> {
    val model = GUNS.getValue(weapon)
    // The grenade launcher hangs under a rifle, in the place of its box.
    val host = if (weapon == Weapon.UBGL) GUNS.getValue(Weapon.INSAS).run { listOfNotNull(body, action) } else emptyList()
    if (hands == null) return (host + model.whole).map { it.at(gun) }
    val back = Frame(Vec3(0.0, 0.0, model.travel * hands.bolt), Quat.IDENTITY)
    return (host + model.body).map { it.at(gun) } + listOfNotNull(model.action?.at(gun * back), hands.box?.let { model.box?.at(gun * it.place) }) +
        loose(weapon, gun, hands)
}

private val STEEL = colour(0x3A3D40)
private val BRASS = Vec3(0.30, 0.27, 0.12)
private val SHELL = Vec3(0.55, 0.06, 0.04)

/** TEMPORARY blocks for what the meshes lack: loose rounds, the end of a belt and the open feed cover. */
private fun loose(weapon: Weapon, gun: Frame, hands: Handling): List<Item> = buildList {
    fun bar(from: Vec3, to: Vec3, w: Double, h: Double, colour: Vec3) =
        add(block(Vec3.ZERO, Vec3(w, h, (to - from).length), colour, Surface.METAL).at(gun * Frame((from + to) * 0.5, Quat.aligning(Vec3.FORWARD, Vec3.UP, to - from, Vec3.UP))))
    if (weapon == Weapon.LMG && hands.lid > 0) addAll(lidBlocks(gun, hands.lid))
    val at = hands.box?.place ?: return@buildList
    fun round(half: Double, thick: Double, colour: Vec3) = bar(at * Vec3(0.0, 0.0, half), at * Vec3(0.0, 0.0, -half), thick, thick, colour)
    when (weapon) {
        Weapon.SHOTGUN -> round(0.035, 0.02, SHELL)
        Weapon.UBGL -> round(0.05, 0.04, BRASS)
        Weapon.SNIPER -> round(0.045, 0.014, BRASS)
        Weapon.LMG -> {
            bar(at * Vec3(0.02, 0.0, 0.0), at * Vec3(-0.06, 0.0, 0.0), 0.05, 0.015, BRASS)
            bar(at * Vec3(-0.06, 0.0, 0.0), at * Vec3(-0.08, -0.14, 0.0), 0.05, 0.015, BRASS)
        }
        else -> Unit
    }
}

/** The name that the hold pictures and the film call it by, from the days when it drew blocks. */
fun blockGun(weapon: Weapon, gun: Frame, hands: Handling? = null) = heldGun(weapon, gun, hands)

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

package app.sherdil.actors.hold.tools

import app.sherdil.actors.hold.BOLT_TRAVEL
import app.sherdil.actors.hold.Handling
import app.sherdil.actors.hold.LID_END
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.lidHinge
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.at
import app.sherdil.actors.rig.tools.block
import app.sherdil.actors.rig.colour
import app.sherdil.rules.Weapon

private val STEEL = colour(0x3A3D40)
private val WOOD = colour(0x6B4A2E)
/** A box fresh from the pouch, so that the two can be told apart. */
private val FRESH = Vec3(0.30, 0.27, 0.12)
private val SHELL = Vec3(0.55, 0.06, 0.04)
private val SHINY = Vec3(0.45, 0.46, 0.48)
private val MARK = colour(0xE0B020)

/** TEMPORARY. Blocks laid between the sockets, only to judge a hold until the real weapon meshes exist. */
fun blockGun(weapon: Weapon, gun: Frame, hands: Handling? = null): List<Item> {
    val sockets = SOCKETS.getValue(weapon)
    val bore = sockets.muzzle.y
    val pistol = weapon == Weapon.PISTOL
    fun on(ahead: Double, up: Double) = Vec3(0.0, up, -ahead)
    fun bar(from: Vec3, to: Vec3, w: Double, h: Double, colour: Vec3 = STEEL): Item {
        val turn = Quat.aligning(Vec3.FORWARD, Vec3.UP, to - from, Vec3.UP)
        val surface = if (colour == WOOD) Surface.WOOD else Surface.METAL
        return block(Vec3.ZERO, Vec3(w, h, (to - from).length), colour, surface).at(gun * Frame((from + to) * 0.5, turn))
    }
    return buildList {
        add(block(Vec3.ZERO, Vec3(0.028, 0.10, 0.04), WOOD, Surface.WOOD).at(gun * sockets.grip))
        if (weapon == Weapon.KHUKRI) {
            add(bar(on(0.05, 0.0), on(0.17, 0.01), 0.006, 0.04))
            add(bar(on(0.16, 0.01), sockets.muzzle, 0.006, 0.05))
            return@buildList
        }
        val support = sockets.support!!.at
        if (weapon == Weapon.ROCKET) {
            add(bar(sockets.feed!!, sockets.muzzle, 0.10, 0.10))
            add(block(support, Vec3(0.028, 0.10, 0.04), WOOD, Surface.WOOD).at(gun))
        } else if (pistol) add(bar(on(-0.05, bore), sockets.muzzle, 0.028, 0.032))
        else {
            val front = if (weapon == Weapon.LMG) 0.22 else 0.18
            add(bar(on(-0.05, bore - 0.01), on(front, bore - 0.01), 0.04, 0.06))
            add(bar(on(front, support.y), on(-support.z + 0.09, support.y), 0.042, 0.045, WOOD))
            add(bar(on(front, bore), sockets.muzzle, 0.018, 0.018))
            if (hands == null) sockets.feed?.takeIf { weapon != Weapon.SHOTGUN && weapon != Weapon.SNIPER && weapon != Weapon.LMG && weapon != Weapon.ROCKET }?.let { add(bar(it, it + Vec3(0.0, -0.16, -0.03), 0.026, 0.06)) }
        }
        if (hands != null) parts(weapon, gun, hands)
        sockets.butt?.takeIf { weapon != Weapon.ROCKET }?.let {
            add(bar(on(-0.05, bore - 0.015), it + Vec3(0.0, 0.0, -0.02), 0.035, 0.05, WOOD))
            add(block(it + Vec3(0.0, 0.0, -0.01), Vec3(0.042, 0.125, 0.02), STEEL).at(gun))
        }
        val (rear, tip) = sockets.sight!!
        fun post(end: Vec3) = add(block(Vec3(end.x, (bore + end.y - 0.006) / 2, end.z), Vec3(0.004, end.y - 0.006 - bore, 0.004), STEEL).at(gun))
        post(tip)
        add(block(tip, Vec3(0.006, 0.012, 0.006), MARK).at(gun))
        post(rear)
        // A square ring, so that the front sight shows through the rear one.
        for (side in listOf(-1, 1)) {
            add(block(rear + Vec3(side * 0.007, 0.0, 0.0), Vec3(0.002, 0.016, 0.004), MARK).at(gun))
            add(block(rear + Vec3(0.0, side * 0.007, 0.0), Vec3(0.012, 0.002, 0.004), MARK).at(gun))
        }
    }
}

/** The middle of the front face of the drawn barrel. */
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

/** The parts that his hands move. */
private fun MutableList<Item>.parts(weapon: Weapon, gun: Frame, hands: Handling) {
    val feed = SOCKETS.getValue(weapon).feed!!
    fun bar(from: Vec3, to: Vec3, w: Double, h: Double, colour: Vec3) =
        add(block(Vec3.ZERO, Vec3(w, h, (to - from).length), colour, Surface.METAL).at(gun * Frame((from + to) * 0.5, Quat.aligning(Vec3.FORWARD, Vec3.UP, to - from, Vec3.UP))))
    if (weapon == Weapon.LMG) addAll(lidBlocks(gun, hands.lid))
    if (weapon == Weapon.SNIPER) {
        val knob = SOCKETS.getValue(weapon).bolt!! + Vec3(0.0, 0.0, BOLT_TRAVEL * hands.bolt)
        bar(Vec3(0.0, knob.y + 0.015, knob.z), knob, 0.01, 0.01, SHINY)
        bar(Vec3(0.0, knob.y + 0.015, knob.z + 0.04), Vec3(0.0, knob.y + 0.015, knob.z - 0.09), 0.018, 0.018, SHINY)
    }
    val box = hands.box ?: return
    val colour = if (box.fresh) FRESH else STEEL
    val at = box.place
    when (weapon) {
        Weapon.SHOTGUN -> bar(at * Vec3(0.0, 0.0, 0.035), at * Vec3(0.0, 0.0, -0.035), 0.02, 0.02, SHELL)
        Weapon.UBGL -> bar(at * Vec3(0.0, 0.0, 0.05), at * Vec3(0.0, 0.0, -0.05), 0.04, 0.04, FRESH)
        Weapon.SNIPER -> bar(at * Vec3(0.0, 0.0, 0.045), at * Vec3(0.0, 0.0, -0.045), 0.014, 0.014, FRESH)
        // The end of the belt, and what hangs from it on his side.
        Weapon.LMG -> {
            bar(at * Vec3(0.02, 0.0, 0.0), at * Vec3(-0.06, 0.0, 0.0), 0.05, 0.015, colour)
            bar(at * Vec3(-0.06, 0.0, 0.0), at * Vec3(-0.08, -0.14, 0.0), 0.05, 0.015, colour)
        }
        else -> {
            // A rifle's box hangs from its lips. A pistol's stands up inside the grip, and only its foot is out.
            val pistol = weapon == Weapon.PISTOL
            val lips = if (pistol) Vec3(0.0, 0.095, -0.02) else Vec3.ZERO
            val foot = if (weapon == Weapon.SMG) Vec3(-0.16, 0.0, 0.0) else if (pistol) Vec3(0.0, -0.015, 0.003) else Vec3(0.0, -0.16, -0.03)
            bar(at * lips, at * foot, if (pistol) 0.02 else 0.026, if (pistol) 0.03 else 0.06, colour)
        }
    }
}

/** The corners of a block where it is drawn. */
fun Item.corners() = (0 until mesh.vertices).map { i ->
    fun row(r: Int) = (0..2).sumOf { palette[it * 4 + r].toDouble() * mesh.places[i * 3 + it] } + palette[12 + r]
    Vec3(row(0), row(1), row(2))
}

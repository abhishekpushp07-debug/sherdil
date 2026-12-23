package app.sherdil.actors.hold.tools

import app.sherdil.actors.hold.Handling
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.at
import app.sherdil.actors.rig.tools.block
import app.sherdil.actors.rig.tools.colour
import app.sherdil.rules.Weapon

private val STEEL = colour(0x3A3D40)
private val WOOD = colour(0x6B4A2E)
/** A box fresh from the pouch, so that the two can be told apart. */
private val FRESH = Vec3(0.30, 0.27, 0.12)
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
            add(bar(on(-0.05, bore - 0.01), on(0.18, bore - 0.01), 0.04, 0.06))
            add(bar(on(0.18, support.y), on(-support.z + 0.09, support.y), 0.042, 0.045, WOOD))
            add(bar(on(0.18, bore), sockets.muzzle, 0.018, 0.018))
            if (hands == null) sockets.feed?.takeIf { weapon != Weapon.SHOTGUN && weapon != Weapon.ROCKET }?.let { add(bar(it, it + Vec3(0.0, -0.16, -0.03), 0.026, 0.06)) }
        }
        hands?.box?.let { box ->
            // A rifle's box hangs from its lips. A pistol's stands up inside the grip, and only its foot is out.
            val lips = if (pistol) Vec3(0.0, 0.095, -0.02) else Vec3.ZERO
            val foot = if (weapon == Weapon.SMG) Vec3(-0.16, 0.0, 0.0) else if (pistol) Vec3(0.0, -0.015, 0.003) else Vec3(0.0, -0.16, -0.03)
            add(bar(box.place * lips, box.place * foot, if (pistol) 0.02 else 0.026, if (pistol) 0.03 else 0.06, if (box.fresh) FRESH else STEEL))
        }
        sockets.butt?.takeIf { weapon != Weapon.ROCKET }?.let {
            add(bar(on(-0.05, bore - 0.015), it + Vec3(0.0, 0.0, -0.02), 0.035, 0.05, WOOD))
            add(block(it + Vec3(0.0, 0.0, -0.01), Vec3(0.042, 0.125, 0.02), STEEL).at(gun))
        }
        val (rear, front) = sockets.sight!!
        fun post(end: Vec3) = add(block(Vec3(end.x, (bore + end.y - 0.006) / 2, end.z), Vec3(0.004, end.y - 0.006 - bore, 0.004), STEEL).at(gun))
        post(front)
        add(block(front, Vec3(0.006, 0.012, 0.006), MARK).at(gun))
        post(rear)
        // A square ring, so that the front sight shows through the rear one.
        for (side in listOf(-1, 1)) {
            add(block(rear + Vec3(side * 0.007, 0.0, 0.0), Vec3(0.002, 0.016, 0.004), MARK).at(gun))
            add(block(rear + Vec3(0.0, side * 0.007, 0.0), Vec3(0.012, 0.002, 0.004), MARK).at(gun))
        }
    }
}

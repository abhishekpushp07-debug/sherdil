package app.sherdil.actors.foe

import app.sherdil.actors.hold.Hold
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.hips
import app.sherdil.actors.hold.hold
import app.sherdil.actors.hold.smooth
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.mix
import app.sherdil.actors.rig.reachHand
import app.sherdil.actors.rig.slerp
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.turnY
import app.sherdil.rules.Weapon

/** A lowered pistol is held in both hands before his belly, seen from his chest and the way he aims, with the muzzle down. */
private val BELLY = Vec3(0.04, -0.24, -0.30)
private const val MUZZLE_DOWN = 45.0

/** The common hold, but a pistol comes up slowly here too. Raised goes from 0 to 1. */
internal fun low(weapon: Weapon, legs: Pose, crouch: Double, pitch: Double, bearing: Double, raised: Double): Hold {
    val held = hold(weapon, legs, crouch, pitch, bearing, raised)
    if (weapon != Weapon.PISTOL || raised >= 1.0) return held
    val sockets = SOCKETS.getValue(weapon)
    val pose = held.pose
    val facing = turnY(-(legs.hips + bearing))
    val rest = Frame(pose.frame(Bone.CHEST).at + facing * BELLY, facing * turnX(-MUZZLE_DOWN))
    val up = smooth(raised)
    val gun = Frame(mix(rest.at, held.gun.at, up), slerp(rest.turn, held.gun.turn, up))
    val right = pose.reachHand(Side.RIGHT, gun * sockets.grip, facing * Vec3(0.6, -1.0, 0.0))
    val left = pose.reachHand(Side.LEFT, gun * sockets.support!!, facing * Vec3(-0.6, -1.0, 0.0))
    return Hold(pose, gun, right, left)
}

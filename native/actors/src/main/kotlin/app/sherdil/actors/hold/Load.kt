package app.sherdil.actors.hold

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Digit
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.knuckle
import app.sherdil.actors.rig.reachHand
import app.sherdil.actors.rig.slerp
import app.sherdil.rules.Weapon

/** Where his palm is when it takes a box from the pouch, on the chest bone: before the left side of his belly. */
val POUCH_ON_CHEST = Vec3(-0.11, -0.10, -0.185)

/** The pouch as Recent.hands wants it, seen from the gun. It rides the chest, so it follows every lean and crouch. */
val Hold.pouch get() = gun.inverse() * (pose.frame(Bone.CHEST) * POUCH_ON_CHEST)

/** The same man with both hands where the work on the gun has them. */
fun Hold.with(weapon: Weapon, hands: Handling): Hold {
    val sockets = SOCKETS.getValue(weapon)
    if (hands.grasp == 0.0 && hands.right == sockets.grip.at) return this
    val pose = pose.copy()
    val aim = gun.turn
    // The elbow comes down and out, so the arm stays clear of his ribs.
    val left = if (hands.grasp == 0.0) left else pose.reachHand(Side.LEFT, gun * hands.left, aim * Vec3(-0.6, -1.0, 0.1))
    val right = if (hands.right == sockets.grip.at) right else pose.reachHand(Side.RIGHT, gun * Frame(hands.right, sockets.grip.turn), aim * Vec3(1.0, -0.6, 0.2))
    // The fingers go over from the gun to the box.
    val held = this.pose
    for ((digit, bends) in CLUTCH) {
        pose.curl(Side.LEFT, digit, bends[0], bends[1], bends[2])
        for (number in 1..3) knuckle(Side.LEFT, digit, number).let { pose[it] = slerp(held[it], pose[it], hands.grasp) }
    }
    return Hold(pose, gun, right, left)
}

/** The left hand round a box that is as thick as three fingers. */
private val CLUTCH = mapOf(
    Digit.THUMB to listOf(20.0, 15.0, 10.0),
    Digit.INDEX to listOf(45.0, 60.0, 30.0),
    Digit.MIDDLE to listOf(48.0, 62.0, 30.0),
    Digit.RING to listOf(50.0, 64.0, 30.0),
    Digit.LITTLE to listOf(52.0, 64.0, 30.0),
)

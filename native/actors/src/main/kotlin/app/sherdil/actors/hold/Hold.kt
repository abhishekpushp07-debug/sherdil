package app.sherdil.actors.hold

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Digit
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.bend
import app.sherdil.actors.rig.clamp
import app.sherdil.actors.rig.reachHand
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.turnY
import app.sherdil.actors.rig.turnZ
import app.sherdil.rules.Weapon

/** A man and the gun he holds, both in model space. */
class Hold(val pose: Pose, val gun: Frame)

/** His right eye, which looks along the sights. The rig's socket lies between the two. */
val AIMING_EYE = Socket.EYES.local * Vec3(0.032, 0.0, 0.0)

/**
 * Where the middle of a butt presses, on the chest bone. It is 6 cm inward and 8 cm up from the rig's shoulder pocket,
 * so the lower half of the butt lies in the pocket and the sights come within reach of his eye.
 */
val BUTT_REST = Socket.SHOULDER_POCKET.local.at + Vec3(-0.06, 0.08, 0.03)

/** The chest stands this far to the right of the aim, in degrees. That brings the left hand to the fore-end. */
private const val BLADE = 30.0

/** The rifle leans toward his cheek, in degrees, and so meets the tilted head halfway. */
private const val CANT = 8.0

/** How the back shares a turn or a bend: as much as each joint can give. */
private val BACK = listOf(Bone.WAIST to 12 / 45.0, Bone.SPINE to 15 / 45.0, Bone.CHEST to 18 / 45.0)

/**
 * Raises a gun with a stock. Crouch goes from 0 for standing to 1. Pitch is up and bearing is clockwise from the way the model faces, both in degrees.
 * The legs may come from any walk: only the back, the head and the arms change.
 *
 * The aim turns the back, the shoulder carries the gun, the eye goes to the sights and both hands go to the gun.
 */
fun shoulder(weapon: Weapon, legs: Pose, crouch: Double, pitch: Double, bearing: Double): Hold {
    val sockets = SOCKETS.getValue(weapon)
    val pose = legs.copy()
    val facing = turnY(-bearing)
    val hips = -Math.toDegrees(legs[Bone.PELVIS].twistAbout(Vec3.UP).toRotationVector().y)
    val lean = 8 + 6 * crouch - pitch / 2
    for ((bone, share) in BACK) {
        // He leans the way he aims, whichever way his hips face.
        val toward = pose.frame(bone.parent!!).turn.inverse() * facing * Vec3.FORWARD
        pose.bend(bone, flex = -share * lean * toward.z, aside = share * lean * toward.x, twist = share * (bearing + BLADE - hips))
        pose.clamp(bone)
    }
    val level = facing * turnX(pitch)
    val aim = level * turnZ(CANT)
    val gun = Frame(pose.frame(Bone.CHEST) * BUTT_REST - aim * sockets.butt!!, aim)
    pose.lookAlong(Frame(gun * sockets.sight!!.rear, level))
    pose.reachHand(Side.RIGHT, gun * sockets.grip, facing * Vec3(1.0, -0.6, 0.2))
    pose.reachHand(Side.LEFT, gun * sockets.support!!, facing * Vec3(-0.25, -1.0, 0.1))
    pose.closeHands()
    return Hold(pose, gun)
}

/** The right hand closes on the grip with its first finger at the trigger. The left one makes a cradle for the fore-end. */
private fun Pose.closeHands() {
    curl(Side.RIGHT, Digit.THUMB, 35.0)
    curl(Side.RIGHT, Digit.INDEX, 30.0, 45.0, 45.0)
    for (digit in listOf(Digit.MIDDLE, Digit.RING, Digit.LITTLE)) curl(Side.RIGHT, digit, 65.0, 75.0, 45.0)
    curl(Side.LEFT, Digit.THUMB, 5.0)
    curl(Side.LEFT, Digit.INDEX, 5.0, 60.0, 40.0)
    curl(Side.LEFT, Digit.MIDDLE, 22.0, 60.0, 40.0)
    curl(Side.LEFT, Digit.RING, 38.0, 60.0, 40.0)
    curl(Side.LEFT, Digit.LITTLE, 50.0, 55.0, 40.0)
}

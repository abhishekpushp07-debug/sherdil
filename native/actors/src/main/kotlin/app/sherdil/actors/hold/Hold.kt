package app.sherdil.actors.hold

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Digit
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.bend
import app.sherdil.actors.rig.clamp
import app.sherdil.actors.rig.knuckle
import app.sherdil.actors.rig.reachHand
import app.sherdil.actors.rig.slerp
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.turnY
import app.sherdil.actors.rig.turnZ
import app.sherdil.rules.Weapon

/** A man and the gun he holds, both in model space. */
class Hold(val pose: Pose, val gun: Frame)

/** His right eye, which looks along the sights. The rig's socket lies between the two. */
val AIMING_EYE = Socket.EYES.local * Vec3(0.032, 0.0, 0.0)

/**
 * Where the middle of a butt presses, on the chest bone. The rig's shoulder pocket rides the chest and does not rise
 * with the lifted shoulder, so the butt rests 4 cm above it and 3 cm nearer the breastbone.
 */
val BUTT_REST = Socket.SHOULDER_POCKET.local.at + Vec3(-0.03, 0.04, 0.03)

/** The chest stands this far to the right of the aim, in degrees. That brings the left hand to the fore-end. */
private const val BLADE = 35.0

/** The rifle leans toward his cheek, in degrees, and so meets the tilted head halfway. */
private const val CANT = 8.0

/** He leans into the gun this far, and more in a crouch, in degrees. It brings his head over the stock. */
private const val LEAN = 14.0

/** How far below the aim the barrel hangs before he raises it, and the lowest it goes for that. In degrees. */
private const val LOWERED = 35.0
private const val LOWEST = -60.0

/** How far his back turns either way, in degrees. */
private const val BACK_TURNS = 45.0

/**
 * Where he can aim from, in degrees clockwise from the way his hips face. Past either end the back cannot follow and a
 * hand comes off the gun, so the legs have to turn first. For a stock the best place is about 35 to the left of the hips.
 */
fun aimFromHips(weapon: Weapon) = (if (weapon == Weapon.PISTOL) PISTOL_BLADE else BLADE).let { -BACK_TURNS - it..BACK_TURNS - it }

/** How the back shares a turn or a bend: as much as each joint can give. */
private val BACK = listOf(Bone.WAIST to 12 / BACK_TURNS, Bone.SPINE to 15 / BACK_TURNS, Bone.CHEST to 18 / BACK_TURNS)

/**
 * Raises a gun with a stock. Crouch goes from 0 for standing to 1. Pitch is up and bearing is clockwise from the way the model faces, both in degrees.
 * The legs may come from any walk: only the back, the head and the arms change.
 *
 * Raised goes from 0, with the stock in the shoulder and the barrel down, to 1 with his eye on the sights.
 *
 * The aim turns the back, the shoulder carries the gun, the eye goes to the sights and both hands go to the gun.
 */
fun shoulder(weapon: Weapon, legs: Pose, crouch: Double, pitch: Double, bearing: Double, raised: Double = 1.0): Hold {
    val sockets = SOCKETS.getValue(weapon)
    val facing = turnY(-bearing)
    val pose = legs.turned(crouch, pitch, bearing, BLADE, LEAN)
    // He starts gently and comes to rest on the sights.
    val up = smooth(raised)
    val barrel = (pitch - LOWERED * (1 - up)).coerceAtLeast(minOf(pitch, LOWEST))
    val level = facing * turnX(barrel)
    val aim = level * turnZ(CANT)
    val chest = pose.frame(Bone.CHEST)
    val gun = Frame(chest * BUTT_REST - aim * sockets.butt!!, aim)
    pose.lookAlong(chest, Frame(gun * sockets.sight!!.rear, level))
    if (up < 1.0) {
        // Until the sights are up he looks over them, and his head comes down to them on the way.
        val (neck, head) = pose[Bone.NECK] to pose[Bone.HEAD]
        pose.face(facing * turnX(pitch))
        pose[Bone.NECK] = slerp(pose[Bone.NECK], neck, up)
        pose[Bone.HEAD] = slerp(pose[Bone.HEAD], head, up)
    }
    pose.reachHand(Side.RIGHT, gun * sockets.grip, facing * Vec3(1.0, -0.6, 0.2))
    pose.reachHand(Side.LEFT, gun * sockets.support!!, facing * Vec3(-0.25, -1.0, 0.1))
    pose.closeRight()
    pose.cradle()
    pose.layThumb(Side.LEFT, aim * Vec3(-0.05, 0.0, -1.0))
    return Hold(pose, gun)
}

/** With a pistol the chest nearly faces the target. */
private const val PISTOL_BLADE = 8.0

/** How far ahead of his eye the rear sight of a pistol is, in metres. Both elbows keep a small bend. */
private const val PISTOL_REACH = 0.42

/** Raises the pistol in both hands. The head stays upright and the gun comes to the eye. */
fun pistol(legs: Pose, crouch: Double, pitch: Double, bearing: Double): Hold {
    val sockets = SOCKETS.getValue(Weapon.PISTOL)
    val facing = turnY(-bearing)
    val aim = facing * turnX(pitch)
    val pose = legs.turned(crouch, pitch, bearing, PISTOL_BLADE, lean = 8.0)
    pose.face(aim)
    val eye = pose.frame(Bone.HEAD) * AIMING_EYE
    val gun = Frame(eye + aim * (Vec3.FORWARD * PISTOL_REACH - sockets.sight!!.rear), aim)
    pose.reachHand(Side.RIGHT, gun * sockets.grip, facing * Vec3(0.6, -1.0, 0.0))
    pose.reachHand(Side.LEFT, gun * sockets.support!!, facing * Vec3(-0.6, -1.0, 0.0))
    pose.closeRight()
    pose.cover()
    // The right thumb goes round the back of the grip and then ahead. The left one lies along the frame below it.
    pose.layThumb(Side.RIGHT, aim * Vec3(-1.0, 0.0, -0.3), aim * Vec3(-0.1, -0.4, -1.0))
    pose.layThumb(Side.LEFT, aim * Vec3(-0.15, -0.4, -1.0), aim * Vec3(0.0, 0.0, -1.0))
    return Hold(pose, gun)
}

/** The legs as they are, with the back turned and leaning toward the aim. The chest ends [blade] degrees to the right of it. */
private fun Pose.turned(crouch: Double, pitch: Double, bearing: Double, blade: Double, lean: Double): Pose {
    val pose = copy()
    val hips = -Math.toDegrees(this[Bone.PELVIS].twistAbout(Vec3.UP).toRotationVector().y)
    val bend = lean + 6 * crouch - pitch / 2
    for ((bone, share) in BACK) {
        // He leans the way he aims, whichever way his hips face.
        val toward = pose.frame(bone.parent!!).turn.inverse() * turnY(-bearing) * Vec3.FORWARD
        pose.bend(bone, flex = -share * bend * toward.z, aside = share * bend * toward.x, twist = share * (bearing + blade - hips))
        pose.clamp(bone)
    }
    return pose
}

/** Turns the face along the aim. The neck does half of it. */
private fun Pose.face(aim: Quat) {
    val rest = frame(Bone.CHEST).turn.inverse() * aim
    this[Bone.NECK] = slerp(Quat.IDENTITY, rest, 0.5)
    clamp(Bone.NECK)
    this[Bone.HEAD] = frame(Bone.NECK).turn.inverse() * aim
    clamp(Bone.HEAD)
}

/** The right hand closes on the grip, with its first finger at the trigger. */
private fun Pose.closeRight() {
    curl(Side.RIGHT, Digit.THUMB, 35.0)
    curl(Side.RIGHT, Digit.INDEX, 30.0, 45.0, 45.0)
    for (digit in listOf(Digit.MIDDLE, Digit.RING, Digit.LITTLE)) curl(Side.RIGHT, digit, 65.0, 75.0, 45.0)
}

/** The left hand makes a cradle for the fore-end. */
private fun Pose.cradle() {
    curl(Side.LEFT, Digit.INDEX, 5.0, 60.0, 40.0)
    curl(Side.LEFT, Digit.MIDDLE, 22.0, 60.0, 40.0)
    curl(Side.LEFT, Digit.RING, 38.0, 60.0, 40.0)
    curl(Side.LEFT, Digit.LITTLE, 50.0, 55.0, 40.0)
}

/** The left hand closes over the right one, and its thumb points ahead under the slide. */
private fun Pose.cover() {
    for (digit in listOf(Digit.INDEX, Digit.MIDDLE, Digit.RING, Digit.LITTLE)) curl(Side.LEFT, digit, 55.0, 60.0, 35.0)
}

/** Points the root of a thumb one way and the rest of it another, as far as the joints turn. */
private fun Pose.layThumb(side: Side, root: Vec3, rest: Vec3 = root) {
    for (number in 1..3) {
        val bone = knuckle(side, Digit.THUMB, number)
        val straight = if (number < 3) knuckle(side, Digit.THUMB, number + 1).offset else bone.offset
        val way = if (number == 1) root else rest
        this[bone] = Quat.aligning(straight, Vec3.UP, frame(bone.parent!!).turn.inverse() * way, Vec3.UP)
        clamp(bone)
    }
}

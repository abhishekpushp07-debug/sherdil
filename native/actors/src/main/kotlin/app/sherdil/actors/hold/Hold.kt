package app.sherdil.actors.hold

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Digit
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Miss
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.bend
import app.sherdil.actors.rig.clamp
import app.sherdil.actors.rig.knuckle
import app.sherdil.actors.rig.mix
import app.sherdil.actors.rig.reachHand
import app.sherdil.actors.rig.slerp
import app.sherdil.actors.rig.smooth
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.turnY
import app.sherdil.actors.rig.turnZ
import app.sherdil.rules.Weapon
import kotlin.math.acos

/** A man and the weapon he holds, both in model space, and how far each hand is from its place on it. */
class Hold(val pose: Pose, val gun: Frame, val right: Miss, val left: Miss) {
    /** The worse of the two palms, in metres. More than a millimetre means that the aim is out of his reach. */
    val palmGap get() = maxOf(right.metres, left.metres)
}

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

/** With the gun down he leans only this far. Bolt upright his left hand would not reach the fore-end of a long rifle. */
private const val EASY = 8.0

/** A shot pushes his shoulder and his back out of that lean, by this many degrees for each metre that the gun goes back. */
private const val GIVES = 280.0

/** Where his elbows go, seen along the aim, behind a gun with a stock. */
internal val RIGHT_ELBOW = Vec3(1.0, -0.6, 0.2)
internal val LEFT_ELBOW = Vec3(-0.25, -1.0, 0.1)

/** The launcher's tube lies on top of his shoulder, near enough to his cheek for the sight beside it. */
private val TUBE_REST = Vec3(0.145, 0.17, -0.03)
private const val TUBE_BLADE = 28.0
private const val KHUKRI_BLADE = 15.0

/** The grenade launcher hangs under this rifle, whose stock he shoulders. */
internal val HOST = SOCKETS.getValue(Weapon.INSAS)

/** How far below the aim the barrel hangs before he raises it, and the lowest it goes for that. In degrees. */
private const val LOWERED = 35.0
private const val LOWEST = -60.0

/** Turned to the left past the second bearing the barrel hangs less, down to nothing at the first, or it would leave his left hand. */
private const val ACROSS = -100.0
private const val ASIDE = -45.0

/** How far his back turns either way, in degrees. */
private const val BACK_TURNS = 45.0

/** The bearings a man can aim at from his hips, in degrees clockwise, and the one that suits his stance best. */
data class AimRange(val least: Double, val most: Double, val best: Double) {
    operator fun contains(bearing: Double) = bearing in least..most
}

/**
 * Both hands keep their places inside these for every pitch up to 45, on hips tilted by up to 5 degrees. Outside, a hand
 * comes off the gun, so the legs have to turn first. To the left the back stops, to the right the support arm is too short.
 */
val AIM_RANGES: Map<Weapon, AimRange> = Weapon.entries.associateWith { weapon ->
    when (weapon) {
        Weapon.PISTOL -> AimRange(-50.0, 35.0, -PISTOL_BLADE)
        Weapon.KHUKRI -> AimRange(-60.0, 30.0, -KHUKRI_BLADE)
        Weapon.ROCKET -> AimRange(-73.0, 15.0, -TUBE_BLADE)
        Weapon.SMG, Weapon.CARBINE, Weapon.UBGL -> AimRange(-80.0, 25.0, -BLADE)
        Weapon.AK -> AimRange(-80.0, 20.0, -BLADE)
        else -> AimRange(-80.0, 10.0, -BLADE)
    }
}

/** How the back shares a turn or a bend: as much as each joint can give. */
internal val BACK = listOf(Bone.WAIST to 12 / BACK_TURNS, Bone.SPINE to 15 / BACK_TURNS, Bone.CHEST to 18 / BACK_TURNS)

/**
 * Raises a gun with a stock. Crouch goes from 0 for standing to 1. Pitch is up and bearing is clockwise from the way his
 * hips face, both in degrees. AIM_RANGES has the bearings he can reach.
 * The legs may come from any walk: only the back, the head and the arms change.
 *
 * Raised goes from 0, with the stock in the shoulder and the barrel down, to 1 with his eye on the sights. At 0 he looks
 * where the legs' pose looks, so its glances show.
 *
 * Dip goes from 0 to 1, where the gun has sunk a little to be loaded and his head has left the stock.
 *
 * The aim turns the back, the shoulder carries the gun, the eye goes to the sights and both hands go to the gun.
 */
fun shoulder(weapon: Weapon, legs: Pose, crouch: Double, pitch: Double, bearing: Double, raised: Double = 1.0, dip: Double = 0.0, kick: Kick = Kick.NONE, front: Front = Front.OPEN, flinch: Flinch = Flinch.NONE): Hold {
    val tube = weapon == Weapon.ROCKET
    val pose = legs.turned(pitch, bearing, if (tube) TUBE_BLADE else BLADE, LEAN + 6 * crouch, kick.back * GIVES, smooth(raised), front.ducked)
    pose.flinch(flinch)
    return pose.mount(weapon, bearing, legs.frame(Bone.HEAD).turn, pitch, lowest = (pitch - LOWERED * smooth(ACROSS, ASIDE, bearing)).coerceAtLeast(minOf(pitch, LOWEST)), if (tube) TUBE_REST else BUTT_REST, SOCKETS.getValue(weapon).support!!, raised * (1 - smooth(front.ducked)), dip, kick, front)
}

/**
 * Puts the butt at [rest] on a chest that is already where it belongs, the eye on the sights and both hands on the gun.
 * [gaze] is the way his head is turned and [lowest] how far up the barrel points, both before he raises it.
 */
internal fun Pose.mount(weapon: Weapon, bearing: Double, gaze: Quat, pitch: Double, lowest: Double, rest: Vec3, support: Frame, raised: Double, dip: Double, kick: Kick, front: Front = Front.OPEN): Hold {
    val sockets = SOCKETS.getValue(weapon)
    val tube = weapon == Weapon.ROCKET
    val pose = this
    val facing = facing(bearing)
    // He starts gently and comes to rest on the sights.
    val up = smooth(raised * (1 - SINKS * dip))
    val barrel = mix(lowest, pitch, up)
    val chest = pose.frame(Bone.CHEST)
    fun lean(level: Quat) = level * turnZ(if (tube) 0.0 else CANT)
    fun gunAt(aim: Quat) = Frame(chest * rest - aim * (sockets.butt ?: HOST.butt!!), aim)
    val aim = lean(facing * turnX(barrel + kick.up))
    val gun = front.fit(weapon, gunAt(aim), pose.close(weapon, bearing, front.ducked), facing)
    // His head goes to where the sights come to rest, not after a gun that is still low.
    val rested = facing * turnX(pitch)
    // Until the sights are up he looks over them, and his head comes down to them on the way.
    val down = smooth(raised * (1 - dip))
    if (down < 1.0) pose.face(slerp(gaze, rested, smooth(raised)))
    // The solver is most of the cost of a hold, and a man at rest has no use for it.
    if (down > 0) {
        val (neck, head) = pose[Bone.NECK] to pose[Bone.HEAD]
        pose.lookAlong(chest, Frame(gunAt(lean(rested)) * sockets.sight!!.rear, rested))
        pose[Bone.NECK] = slerp(neck, pose[Bone.NECK], down)
        pose[Bone.HEAD] = slerp(head, pose[Bone.HEAD], down)
    }
    val right = pose.reachHand(Side.RIGHT, gun * sockets.grip, facing * RIGHT_ELBOW)
    val left = pose.reachHand(Side.LEFT, gun * support, facing * LEFT_ELBOW)
    pose.closeRight()
    pose.cradle()
    pose.layThumb(Side.LEFT, aim * Vec3(-0.05, 0.0, -1.0))
    return Hold(pose, gun, right, left)
}

/** With a pistol the chest nearly faces the target. */
private const val PISTOL_BLADE = 8.0

/** How far ahead of his eye the rear sight of a pistol is, in metres. Both elbows keep a small bend. */
private const val PISTOL_REACH = 0.42

/** To be loaded, a pistol comes this much nearer, this much lower and this far up at the muzzle. In metres and degrees. */
private val PISTOL_IN = Vec3(0.02, -0.18, 0.19)
internal const val PISTOL_UP = 25.0

/**
 * Raises the pistol in both hands. The head stays upright and the gun comes to the eye. Dip goes from 0 to 1, where he
 * holds it before his chest to load it.
 */
fun pistol(legs: Pose, crouch: Double, pitch: Double, bearing: Double, dip: Double = 0.0, kick: Kick = Kick.NONE, front: Front = Front.OPEN, flinch: Flinch = Flinch.NONE): Hold {
    val sockets = SOCKETS.getValue(Weapon.PISTOL)
    val facing = legs.facing(bearing)
    val aim = facing * turnX(pitch)
    val pose = legs.turned(pitch, bearing, PISTOL_BLADE, lean = 8.0 + 6 * crouch, gives = kick.back * GIVES / 2, ducked = front.ducked)
    pose.flinch(flinch)
    // Ducked he looks where the walk has him look.
    pose.face(slerp(aim, legs.frame(Bone.HEAD).turn, smooth(front.ducked)))
    val eye = pose.frame(Bone.HEAD) * AIMING_EYE
    fun gunAt(dip: Double) = Frame(eye + aim * (Vec3.FORWARD * PISTOL_REACH - sockets.sight!!.rear) + aim * (PISTOL_IN * dip + Vec3(0.0, 0.0, kick.back / 2)), aim * turnX(PISTOL_UP * dip + kick.up))
    val gun = front.fit(Weapon.PISTOL, gunAt(dip), pose.close(Weapon.PISTOL, bearing, front.ducked), facing, loading = gunAt(1.0))
    val right = pose.reachHand(Side.RIGHT, gun * sockets.grip, facing * Vec3(0.6, -1.0, 0.0))
    val left = pose.reachHand(Side.LEFT, gun * sockets.support!!, facing * Vec3(-0.6, -1.0, 0.0))
    pose.closeRight()
    pose.cover()
    // The right thumb goes round the back of the grip and then ahead. The left one lies along the frame below it.
    pose.layThumb(Side.RIGHT, aim * Vec3(-1.0, 0.0, -0.3), aim * Vec3(-0.1, -0.4, -1.0))
    pose.layThumb(Side.LEFT, aim * Vec3(-0.15, -0.4, -1.0), aim * Vec3(0.0, 0.0, -1.0))
    return Hold(pose, gun, right, left)
}

/** Raises the khukri: the blade ready before his right side and the free hand open in front of his chest. */
fun blade(legs: Pose, crouch: Double, pitch: Double, bearing: Double, front: Front = Front.OPEN, flinch: Flinch = Flinch.NONE): Hold {
    val facing = legs.facing(bearing)
    // The arm raises a blade a third as far as he looks, and the wrist stays easy.
    val aim = facing * turnX(pitch)
    val pose = legs.turned(pitch, bearing, KHUKRI_BLADE, lean = 10.0 + 6 * crouch, gives = 0.0, ducked = front.ducked)
    pose.flinch(flinch)
    pose.face(slerp(aim, legs.frame(Bone.HEAD).turn, smooth(front.ducked)))
    val chest = pose.frame(Bone.CHEST).at
    val out = Frame(chest + facing * Vec3(0.24, -0.06, -0.36), facing * turnX(30 + pitch / 3))
    val khukri = front.fit(Weapon.KHUKRI, out, pose.close(Weapon.KHUKRI, bearing, front.ducked), facing)
    val free = pose.freeHand(Frame(chest + facing * Vec3(-0.12, 0.04, -0.34), facing * turnX(50.0)), bearing, front.ducked)
    val right = pose.reachHand(Side.RIGHT, khukri * SOCKETS.getValue(Weapon.KHUKRI).grip, facing * Vec3(0.6, -1.0, 0.2))
    val left = pose.reachHand(Side.LEFT, free, facing * Vec3(-0.6, -1.0, 0.0))
    pose.closeRight()
    pose.curl(Side.RIGHT, Digit.INDEX, 65.0, 75.0, 45.0)
    return Hold(pose, khukri, right, left)
}

/** How far a gun with a stock sinks to be loaded, as a share of the way down. His head comes up off it and he watches the enemy meanwhile. */
private const val SINKS = 0.4

/**
 * Raises whatever the rules put in his hand. The pistol and the khukri come up at once. Dip is how far the gun has come
 * down to be loaded, from 0 to 1. A flinch bends his back, and the gun keeps its aim.
 */
fun hold(weapon: Weapon, legs: Pose, crouch: Double, pitch: Double, bearing: Double, raised: Double = 1.0, dip: Double = 0.0, kick: Kick = Kick.NONE, front: Front = Front.OPEN, flinch: Flinch = Flinch.NONE) =
    flinching(flinch, front.ducked, weapon, legs.facing(bearing)) {
        when (weapon) {
            Weapon.PISTOL -> pistol(legs, crouch, pitch, bearing, dip, kick, front, it)
            Weapon.KHUKRI -> blade(legs, crouch, pitch, bearing, front, it)
            else -> shoulder(weapon, legs, crouch, pitch, bearing, raised, dip, kick, front, it)
        }
    }

/** How far these legs have the hips turned, in degrees clockwise from the way the model faces. */
val Pose.hips get() = -Math.toDegrees(this[Bone.PELVIS].twistAbout(Vec3.UP).toRotationVector().y)

internal fun Pose.facing(bearing: Double) = turnY(-(hips + bearing))

/**
 * The legs as they are, with the back turned toward the aim. The chest ends [blade] degrees to the right of it.
 *
 * To aim he leans forward by [lean], whatever the walk did with his back. With the gun down, and always when he ducks, he
 * keeps the bow of the legs' pose, so loading a gun never lifts his head over the cover. A shot takes [gives] degrees.
 */
private fun Pose.turned(pitch: Double, aside: Double, blade: Double, lean: Double, gives: Double, up: Double = 1.0, ducked: Double = 0.0): Pose {
    val pose = copy()
    val open = 1 - smooth(ducked)
    val aims = up * open
    // Ducked he keeps the back that the legs give him, or a twist would bring his helmet over the edge.
    val bearing = aside * open
    // Every bend is an axis with the degrees round it, and he leans the way he aims, whichever way his hips face.
    val ahead = Vec3.UP cross facing(bearing) * Vec3.FORWARD
    // The bow turns with him from his hips to the aim, or it would take his left shoulder away from the gun.
    val bow = turnY(-bearing) * Quat.arc(this[Bone.PELVIS] * Vec3.UP, frame(Bone.CHEST).turn * Vec3.UP).toRotationVector() * Math.toDegrees(1.0)
    val more = mix((EASY - (bow dot ahead)).coerceAtLeast(0.0), lean, aims) - pitch / 2 - gives
    for ((bone, share) in BACK) {
        // The walk bows all joints of the back alike.
        val round = pose.frame(bone.parent!!).turn.inverse() * (bow * ((1 - aims) / BACK.size) + ahead * (share * more))
        pose.bend(bone, flex = -round.x, aside = -round.z, twist = share * (bearing + blade * open))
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

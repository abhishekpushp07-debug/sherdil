package app.sherdil.actors.hold

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.bend
import app.sherdil.actors.rig.clamp
import app.sherdil.actors.rig.turnX
import app.sherdil.rules.Weapon
import kotlin.math.abs
import kotlin.math.asin

/**
 * How far he arches his back when he aims along the lie of the ground, and all that his back can give, in degrees. He
 * arches more when he aims above it, for the sake of his neck, and also when he aims below it, to keep the box clear.
 */
private const val ARCH = 28.0
private const val MOST_ARCH = 36.0

/** The butt sits higher on the shoulder than when he stands, because his head comes over the gun from behind. */
private val PRONE_REST = Vec3(0.115, 0.14, -0.095)

/** His left shoulder is this much ahead of the right one, in degrees. */
private const val PRONE_BLADE = 8.0

/** He lies nearly square behind the gun, so the support hand comes back by this much, but not onto the box or the belt. In metres. */
private const val SUPPORT_BACK = 0.12
private const val OFF_THE_BOX = 0.08
private const val OFF_THE_BELT = 0.062

/** How far below the aim the barrel is before he raises it, and how far it stays above the lie of the ground. In degrees. */
private const val PRONE_LOWERED = 5.0
private const val OVER_GROUND = 2.0

/**
 * Holds a gun with a stock while he lies on his belly. The hips and legs lie along the ground, whatever its slope, and
 * only the back, the head and the arms make up the angle between the ground and the aim. Pitch is as for [shoulder].
 */
fun prone(weapon: Weapon, legs: Pose, pitch: Double, raised: Double = 1.0, dip: Double = 0.0, kick: Kick = Kick.NONE): Hold {
    val slope = Math.toDegrees(asin((legs[Bone.PELVIS] * Vec3.UP).y.coerceIn(-1.0, 1.0)))
    val arch = (ARCH + abs(pitch - slope)).coerceAtMost(MOST_ARCH)
    val pose = legs.copy()
    // His back is bent as far as it goes, so a shot pushes the whole man.
    pose.pelvis = pose.pelvis - legs[Bone.PELVIS] * Vec3.UP * kick.back
    for ((bone, share) in BACK) {
        pose.bend(bone, flex = -share * arch, twist = share * PRONE_BLADE)
        pose.clamp(bone)
    }
    val lowest = (pitch - PRONE_LOWERED).coerceAtLeast(slope + OVER_GROUND).coerceAtMost(pitch)
    return pose.mount(weapon, legs.facing(0.0), gaze = legs.facing(0.0) * turnX(pitch), sights = 1.0, pitch, lowest, PRONE_REST, proneSupport(weapon), raised, dip, kick)
}

/** Where the left palm goes on the fore-end when he lies down. */
fun proneSupport(weapon: Weapon): Frame {
    val sockets = SOCKETS.getValue(weapon)
    val standing = sockets.support!!
    val room = when (weapon) {
        Weapon.SHOTGUN, Weapon.SNIPER -> SUPPORT_BACK
        else -> sockets.feed!!.z - standing.at.z - if (weapon == Weapon.LMG) OFF_THE_BELT else OFF_THE_BOX
    }
    return Frame(standing.at + Vec3(0.0, 0.0, room.coerceIn(0.0, SUPPORT_BACK)), standing.turn)
}

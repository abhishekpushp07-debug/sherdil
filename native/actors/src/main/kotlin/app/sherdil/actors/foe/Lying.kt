package app.sherdil.actors.foe

import app.sherdil.actors.hold.Hold
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.hold
import app.sherdil.actors.hold.prone
import app.sherdil.actors.hold.smooth
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.mix
import app.sherdil.actors.rig.reachHand
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.turnY
import app.sherdil.rules.Weapon
import kotlin.math.asin

/** Everything with a stock is held as the soldier holds it when he lies down. */
private val Weapon.stocked get() = this != Weapon.PISTOL && this != Weapon.KHUKRI && this != Weapon.ROCKET

/** While he only watches, a lowered gun points so far to his left, in degrees, and lies so much lower, in metres. */
private const val ASLANT = 32.0
private const val LOWER = 0.03

/** No muzzle and no hand comes nearer to the ground than this, in metres. */
private const val CLEAR = 0.07

/** A pistol lies so far before his eyes when he aims, and so much nearer and lower before that. */
private val SIGHTED = Vec3(0.02, -0.03, -0.41)
private val WATCHED = Vec3(0.02, -0.15, -0.36)

/** Where a blade and the free hand are before a man who lies on his belly, seen from his chest. */
private val BLADE = Vec3(0.20, -0.10, -0.38)
private val FREE = Vec3(-0.16, -0.12, -0.36)

/** So far one full hit turns the shoulders of a lying man, as a share of what it does to one who stands. */
internal const val LYING_TURNS = 0.45

/** Where a tube rests, seen from the chest of a man who stands. */
private val TUBE by lazy { hold(Weapon.ROCKET, Pose(), 0.0, 0.0, 0.0).let { it.gun.at - it.pose.frame(Bone.CHEST).at } }

/** From 0 for a man on his feet or his knees to 1 for one who lies on his belly. It shows in how far his hips lie along the ground. */
internal val Pose.flat get() = smooth(((0.60 - (this[Bone.PELVIS] * Vec3.UP).y) / 0.35).coerceIn(0.0, 1.0))

/**
 * A man on his belly with whatever he holds. His elbows carry him, so only his back, his head and his arms move.
 * [facing] is the way the gun goes and [pitch] how far up. The ground is where his hips lie.
 */
internal fun lying(weapon: Weapon, legs: Pose, facing: Quat, pitch: Double, now: Carrying): Hold {
    val up = smooth(now.up)
    val held = if (weapon.stocked) prone(weapon, legs, pitch, now.up) else prone(Weapon.AK, legs, pitch, raised = 0.0)
    val pose = held.pose
    val sockets = SOCKETS.getValue(weapon)
    val support = if (weapon.stocked) held.gun.inverse() * held.pose.palm(Side.LEFT) else sockets.support
    // What hits him goes to his shoulders. There is nothing under him that could give way.
    val moved = pose.twist(now.twist * LYING_TURNS)
    val aim = facing * turnX(pitch)
    val chest = pose.frame(Bone.CHEST).at
    val gun = when {
        weapon.stocked -> {
            // Low, it lies across to his left on the same right hand.
            val grip = moved * held.gun.at - Vec3.UP * (LOWER * (1 - up))
            Frame(grip, held.gun.turn.aslant(facing, ASLANT * (1 - up)))
        }
        weapon == Weapon.PISTOL -> Frame(pose.frame(Bone.HEAD) * Socket.EYES.local.at + aim * mix(WATCHED, SIGHTED, up), aim.aslant(facing, ASLANT * (1 - up)))
        weapon == Weapon.KHUKRI -> Frame(chest + facing * BLADE, facing * turnY(50.0) * turnX(8.0))
        else -> Frame(chest + facing * TUBE, aim)
    }.above(legs, sockets.muzzle).let { if (support != null) it.nearer(pose, support, ARM) else it }
    val right = pose.reachHand(Side.RIGHT, gun * sockets.grip, facing * Vec3(1.0, -0.6, 0.2))
    val left = pose.reachHand(Side.LEFT, if (support != null) gun * support else Frame(chest + facing * FREE, facing * turnX(20.0)), facing * Vec3(-0.45, -1.0, 0.1))
    pose.grip(weapon)
    return Hold(pose, gun, right, left)
}

internal fun Pose.palm(side: Side) = frame(if (side == Side.LEFT) Bone.HAND_L else Bone.HAND_R) * (if (side == Side.LEFT) Socket.PALM_L else Socket.PALM_R).local

/** Turned to his left about the way up of the man, not of the gun. */
private fun Quat.aslant(facing: Quat, degrees: Double) = facing * turnY(degrees) * facing.inverse() * this

/** The same gun with its far end above the ground, which lies as his hips do. */
private fun Frame.above(legs: Pose, muzzle: Vec3): Frame {
    val slope = asin((legs[Bone.PELVIS] * Vec3.UP).y.coerceIn(-1.0, 1.0))
    val ahead = legs[Bone.PELVIS] * Vec3.UP
    fun over(p: Vec3) = (p - legs.pelvis - Bone.PELVIS.rest).let { it.y - StrictMath.tan(slope) * (it dot Vec3(ahead.x, 0.0, ahead.z).unit()) } + HIPS
    val short = CLEAR - minOf(over(this * muzzle), over(at))
    return if (short > 0) Frame(at + Vec3.UP * short, turn) else this
}

/** The middle of his hips is so far above the ground he lies on, in metres. */
private const val HIPS = 0.125

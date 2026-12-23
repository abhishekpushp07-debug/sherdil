package app.sherdil.actors.foe

import app.sherdil.actors.rig.AT_EASE
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.bend
import app.sherdil.actors.rig.forearm
import app.sherdil.actors.rig.hand
import app.sherdil.actors.rig.shin
import app.sherdil.actors.rig.smooth
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.turnZ
import app.sherdil.actors.rig.upperArm
import app.sherdil.rules.Weapon

/** Behind his heels, where a stiff man turns over. */
private val EDGE = Vec3(0.0, 0.0, 0.125)

/** A man as stiff as a board tips over backwards in one second and then lies. No fall to look at, but every measure except the order has to pass it. */
fun plank(frames: Int = 73, dt: Double = 1 / 60.0, at: Placement = Placement(), change: (Int, FoeMoment) -> FoeMoment = { _, moment -> moment }): List<FoeMoment> =
    List(frames) { change(it, tipped(smooth(0.0, 1.0, it * dt), at)) }

/** [share] goes from standing to lying on his back, his rifle already on the ground beside him. */
fun tipped(share: Double, at: Placement = Placement()): FoeMoment {
    val pose = AT_EASE.copy()
    for (side in Side.entries) {
        pose.bend(upperArm(side), flex = -9.0, aside = 12.0)
        pose.bend(forearm(side), flex = 4.0)
        pose.bend(hand(side))
    }
    // His seat is thicker than his heels, so he comes to lie a little higher than he turns.
    val tip = Frame(EDGE + Vec3(0.0, 0.024 * share, 0.0)) * Frame(Vec3.ZERO, turnX(90.0 * share)) * Frame(-EDGE)
    val hips = tip * Frame(Bone.PELVIS.rest)
    pose.pelvis = hips.at - Bone.PELVIS.rest
    pose[Bone.PELVIS] = hips.turn
    return FoeMoment(pose, at, Carried(Weapon.AK, at.frame * Frame(Vec3(0.75, 0.025, 0.6), turnZ(90.0))))
}

/** A man who folds in the right order when each part starts at its second. Only his joints move as in a fall, and his feet hang loose. */
fun folding(knees: Double = 0.0, hips: Double = 0.0, trunk: Double = 0.2, hands: Double = 0.7): List<FoeMoment> = List(90) { f ->
    fun part(from: Double) = smooth(0.0, 0.6, f / 60.0 - from)
    val pose = AT_EASE.copy()
    pose.pelvis = Vec3(0.0, -0.8 * part(hips), 0.0)
    pose[Bone.PELVIS] = turnX(-80 * part(trunk))
    for (side in Side.entries) {
        pose.bend(shin(side), flex = 5 + 90 * part(knees))
        pose.bend(upperArm(side), aside = 10.0 + 60 * part(hands))
    }
    FoeMoment(pose, Placement(), null)
}

/** The same moment with one thing wrong. */
fun FoeMoment.with(gun: Carried? = this.gun, turn: Pair<Bone, Quat>? = null, by: Vec3 = Vec3.ZERO) =
    FoeMoment(pose.copy().also { if (turn != null) it[turn.first] = it[turn.first] * turn.second }, placement.copy(feet = placement.feet + by), gun)

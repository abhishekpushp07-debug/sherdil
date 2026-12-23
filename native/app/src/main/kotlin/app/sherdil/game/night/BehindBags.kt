package app.sherdil.game.night

import app.sherdil.actors.hold.*
import app.sherdil.actors.rig.*
import app.sherdil.actors.rig.Bone.*
import app.sherdil.rules.*

// The curled fingers sit in the gun's grip throughout the tuck. Keep their
// shape so waiting behind cover doesn't require a second pair of arm solves.
private val fingers = Bone.entries.filter { it.digit != null }
private val closed = hold(Weapon.INSAS, Pose(), 1.0, .0, .0).pose

/** The hips still belong to the walker. Transfer weight over the knees,
 * lead with the near shoulder and carry the rifle along the sandbags. */
internal inline fun behindBags(legs: Pose, shelter: Shelter, heading: Double, ready: () -> Hold): Hold {
    val hip = legs.pelvis.y + PELVIS.rest.y
    val dip = smooth(.845, .50, hip)
    val ducked = shelter.guard == Guard.DUCKED
    val yaw = if (ducked) smooth(1.02, .73, hip) else smooth(.84, .54, hip)
    if (yaw <= .0) return ready()
    val raised = if (dip < 1.0) ready() else null
    val p = raised?.pose ?: legs.copy().apply {
        for (bone in fingers) this[bone] = closed[bone]
    }
    val wall = Quat.about(Vec3.UP, heading - shelter.heading)
    val sockets = SOCKETS.getValue(Weapon.INSAS)
    val axis = wall.inverse() * p[PELVIS] * Vec3.FORWARD
    val correction = Math.toDegrees(kotlin.math.atan2(axis.x, -axis.z)) / 3
    // Keep the helmet below the last course until the rules open the peek.
    val rising = !ducked && shelter.ticks == 0
    val coil = smooth(.40, .51, hip) * smooth(if (rising) .65 else .54, .51, hip)
    val bend = turnX(-15.8 - 6.75 * coil) * turnZ(4.0) * turnY(3.0 + correction)
    p.followTuck(WAIST, bend, dip)
    p.followTuck(SPINE, bend, dip)
    p.followTuck(CHEST, bend, dip)
    p.followTuck(NECK, turnX(21.0) * turnY(-10.0), dip)
    p.followTuck(HEAD, turnX(12.0) * turnY(-10.0), dip)
    val level = hip + .211 + .204 * (1.0 - dip) - .123 * coil
    val here = wall * Vec3(.09, level, -.414)
    val sweep = wall * turnY(87.0) * turnX(12.0 - 19.0 * dip) * turnZ(13.0)
    val gun = if (raised == null) Frame(here, sweep) else
        Frame(mix(raised.gun.at, here, yaw), slerp(raised.gun.turn, sweep, yaw))
    val right = p.reachHand(Side.RIGHT, gun * sockets.grip, wall * Vec3(1.0, -.7, .25))
    val left = p.reachHand(Side.LEFT, gun * sockets.support!!, wall * Vec3(-.5, -1.0, .3))
    return Hold(p, gun, right, left)
}

private fun Pose.followTuck(bone: Bone, turn: Quat, amount: Double) {
    this[bone] = slerp(this[bone], turn, amount)
    clamp(bone)
}

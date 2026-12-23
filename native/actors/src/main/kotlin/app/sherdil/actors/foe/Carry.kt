package app.sherdil.actors.foe

import app.sherdil.actors.hold.Hold
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.hold
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Digit
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.clamp
import app.sherdil.actors.rig.knuckle
import app.sherdil.actors.rig.mix
import app.sherdil.actors.rig.reachHand
import app.sherdil.actors.rig.slerp
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.turnY
import app.sherdil.actors.rig.turnZ
import app.sherdil.rules.Rng
import app.sherdil.rules.Weapon

/** Spreads the ids of one run far apart, so neighbours do not draw alike. */
private const val SPREAD = 0x9e3779b1L

/** The bones that a hold sets apart from the arms and the fingers. */
private val TRUNK = listOf(Bone.WAIST, Bone.SPINE, Bone.CHEST, Bone.NECK, Bone.HEAD)
private val FINGERS = Side.entries.flatMap { side -> Digit.entries.flatMap { digit -> (1..3).map { knuckle(side, digit, it) } } }

/** A gun with a stock that he can carry before his body. The tube stays on his shoulder and the blade in his hand. */
private val Weapon.carried get() = this != Weapon.ROCKET && this != Weapon.KHUKRI && this != Weapon.UBGL

private val Weapon.shouldered get() = carried && this != Weapon.PISTOL

/** From the shoulder to the palm of an arm that is nearly straight, in metres. */
private const val ARM = 0.595

/** How closed hands lie on each gun, which is the same wherever he holds it. */
private val GRIPS: Map<Weapon, Array<Quat>> by lazy {
    Weapon.entries.filter { it.carried }.associateWith { weapon ->
        val held = hold(weapon, Pose(), 0.0, 0.0, 0.0).pose
        Array(FINGERS.size) { held[FINGERS[it]] }
    }
}

/** How one man carries his gun while he only watches. It depends on who he is and on nothing else. */
internal class Carry(id: Long, seed: Long) {
    private val rng = Rng(seed + id * SPREAD)

    /** Some men carry the muzzle up. */
    private val high = rng.next() < 0.2

    /** Where the right hand is, seen from his chest and the way he faces, and where the muzzle points, in degrees. */
    private val hand = if (high) Vec3(rng.between(0.06, 0.09), rng.between(-0.30, -0.26), rng.between(-0.32, -0.28))
        else Vec3(rng.between(0.05, 0.10), rng.between(-0.37, -0.28), rng.between(-0.25, -0.18))
    private val left = if (high) rng.between(20.0, 38.0) else rng.between(48.0, 68.0)
    private val down = if (high) rng.between(-48.0, -32.0) else rng.between(6.0, 24.0)

    /** He tips the gun over toward himself, so that his left hand comes under it without a bent wrist. */
    private val roll = -50.0

    /** His right elbow hangs against his side. When it comes out, the player sees from the front that he means to shoot. */
    private val elbow = Vec3(rng.between(0.05, 0.25), -0.5, 1.0)
    private val stoop = rng.between(-4.0, 3.0)
    private val slant = rng.between(-3.0, 3.0)

    /**
     * Carries the gun on these legs with the trunk that the walk gave him. The common hold takes over by [up], from 0 to 1.
     * On his belly nobody carries a gun like this, so there [upright] is 0 and the hold does it all.
     */
    fun draw(weapon: Weapon, legs: Pose, facing: Quat, now: Carrying, hold: (Double) -> Hold): Hold {
        val upright = if (weapon.carried) now.upright else 0.0
        val share = 1 - upright * (1 - now.up)
        val held = if (share > 0.0) hold(1 - (1 - now.up) * (1 - upright)) else null
        if (held != null && share >= 1.0) {
            if (weapon.shouldered) held.pose.reachHand(Side.RIGHT, held.gun * SOCKETS.getValue(weapon).grip, facing * WING * upright + facing * TUCKED * (1 - upright))
            return held
        }
        val lead = 1 - upright * (1 - now.lead)
        val pose = legs.copy()
        val chest = turnX(-(stoop + 1.2 * now.breath)) * turnZ(slant)
        pose[Bone.CHEST] = pose[Bone.CHEST] * chest
        pose[Bone.NECK] = chest.inverse() * pose[Bone.NECK]
        pose.clamp(Bone.CHEST)
        pose.clamp(Bone.NECK)
        if (now.alert > 0.0) {
            // He keeps his eyes on the place he knows of.
            val away = slerp(Quat.IDENTITY, facing * pose.frame(Bone.HEAD).turn.inverse(), now.alert)
            pose.turnHead(away)
        }
        val pistol = weapon == Weapon.PISTOL
        val at = pose.frame(Bone.CHEST).at + facing * (if (pistol) BELLY else hand) + Vec3.UP * (0.006 * now.breath)
        val turn = facing * turnY(if (pistol) left / 8 else left) * turnX(-(if (pistol) 40 + down / 4 else down) - now.dip) * turnZ(if (pistol) 0.0 else roll)
        val sockets = SOCKETS.getValue(weapon)
        val support = sockets.support!!
        // A long gun comes so near that his left arm stays a little bent.
        val short = pose.frame(Bone.UPPER_ARM_L).at - (at + turn * support.at)
        var gun = Frame(at + short * (1 - ARM / short.length).coerceAtLeast(0.0), turn)
        if (held != null) {
            for (bone in TRUNK) pose[bone] = slerp(pose[bone], held.pose[bone], lead)
            gun = Frame(mix(gun.at, held.gun.at, share), slerp(gun.turn, held.gun.turn, share))
        }
        val right = pose.reachHand(Side.RIGHT, gun * sockets.grip, facing * (if (pistol) DOWN else mix(elbow, WING, lead)))
        val left = pose.reachHand(Side.LEFT, gun * support, facing * (if (pistol) Vec3(-DOWN.x, DOWN.y, DOWN.z) else Vec3(-0.25, -1.0, 0.1)))
        val grip = GRIPS.getValue(weapon)
        for (i in FINGERS.indices) pose[FINGERS[i]] = grip[i]
        return Hold(pose, gun, right, left)
    }

    private companion object {
        /** The right hand with a pistol, before his belly. */
        val BELLY = Vec3(0.04, -0.24, -0.30)

        /** Where the right elbow points when he aims a long gun: out to the side, which the player sees from the front. Prone it is as the hold has it. */
        val WING = Vec3(1.0, -0.1, 0.2)
        val TUCKED = Vec3(1.0, -0.6, 0.2)

        /** The right elbow of a man who aims a pistol, as the hold has it. */
        val DOWN = Vec3(0.6, -1.0, 0.0)
    }
}

/** What changes from moment to moment. [up] brings the gun from 0 to 1, and [lead] his trunk, head and elbow a little sooner, so that a warning shows at once. */
internal class Carrying(val up: Double, val lead: Double, val upright: Double, val breath: Double, val alert: Double, val dip: Double)

/** Turns the face by this much in the model. The neck does half of it. */
internal fun Pose.turnHead(turn: Quat) {
    val half = slerp(Quat.IDENTITY, turn, 0.5)
    for (bone in listOf(Bone.NECK, Bone.HEAD)) {
        val parent = frame(bone.parent!!).turn
        this[bone] = parent.inverse() * half * parent * this[bone]
        clamp(bone)
    }
}

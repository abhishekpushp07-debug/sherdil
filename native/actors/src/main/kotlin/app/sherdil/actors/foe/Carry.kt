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
import app.sherdil.actors.rig.upperArm
import app.sherdil.rules.Rng
import app.sherdil.rules.Weapon
import kotlin.math.abs
import kotlin.math.atan2

/** Spreads the ids of one run far apart, so neighbours do not draw alike. */
private const val SPREAD = 0x9e3779b1L

private val BACK = listOf(Bone.WAIST, Bone.SPINE, Bone.CHEST)

/** The bones that a hold sets apart from the arms and the fingers. */
private val TRUNK = listOf(Bone.WAIST, Bone.SPINE, Bone.CHEST, Bone.NECK, Bone.HEAD)
private val FINGERS = Side.entries.flatMap { side -> Digit.entries.flatMap { digit -> (1..3).map { knuckle(side, digit, it) } } }

/** A gun with a stock that he can carry before his body. The tube stays on his shoulder and the blade in his hand. */
private val Weapon.carried get() = this != Weapon.ROCKET && this != Weapon.KHUKRI && this != Weapon.UBGL

private val Weapon.shouldered get() = carried && this != Weapon.PISTOL

/** From the shoulder to the palm of an arm that is nearly straight, in metres. */
internal const val ARM = 0.595

/** The right hand comes no farther from its shoulder than this. Low and across his body the wrist cannot bend enough for more. In metres. */
private const val ACROSS = 0.505

/** This gun, moved straight toward one shoulder until that arm reaches its [place] with [most] metres. */
internal fun Frame.nearer(pose: Pose, place: Frame, most: Double, side: Side = Side.LEFT): Frame {
    val short = pose.frame(upperArm(side)).at - this * place.at
    return Frame(at + short * (1 - most / short.length).coerceAtLeast(0.0), turn)
}

/** How closed hands lie on each gun, which is the same wherever he holds it. */
private val GRIPS: Map<Weapon, Array<Quat>> by lazy {
    Weapon.entries.associateWith { weapon ->
        val held = hold(weapon, Pose(), 0.0, 0.0, 0.0).pose
        Array(FINGERS.size) { held[FINGERS[it]] }
    }
}

/** Closes both hands on what he holds. */
internal fun Pose.grip(weapon: Weapon) {
    val grip = GRIPS.getValue(weapon)
    for (i in FINGERS.indices) this[FINGERS[i]] = grip[i]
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
     * The same from his feet down to his belly. [flat] is how far he lies, from 0 to 1, and [pitch] how far up he aims.
     * On the way down he keeps both hands on the gun.
     */
    fun draw(weapon: Weapon, legs: Pose, facing: Quat, now: Carrying, flat: Double, pitch: Double, hold: (Double) -> Hold): Hold {
        if (flat <= 0.0) return draw(weapon, legs, facing, now, hold)
        val low = lying(weapon, legs, facing, pitch, now)
        if (flat >= 1.0) return low
        val high = draw(weapon, legs, facing, now, hold)
        val pose = high.pose.copy()
        for (bone in TRUNK) pose[bone] = slerp(pose[bone], low.pose[bone], flat)
        fun between(a: Frame, b: Frame) = Frame(mix(a.at, b.at, flat), slerp(a.turn, b.turn, flat))
        val gun = between(high.gun, low.gun)
        val hands = Side.entries.map { side ->
            // Each hand keeps its place on the gun.
            val place = between(high.gun.inverse() * high.pose.palm(side), low.gun.inverse() * low.pose.palm(side))
            pose.reachHand(side, gun * place, facing * Vec3(if (side == Side.RIGHT) 1.0 else -0.4, -0.8, 0.2))
        }
        pose.grip(weapon)
        return Hold(pose, gun, hands[Side.RIGHT.ordinal], hands[Side.LEFT.ordinal])
    }

    /**
     * Carries the gun on these legs with the trunk that the walk gave him. The common hold takes over by [up], from 0 to 1.
     * What hits him goes to the shoulders first, then with them to the gun, and the muzzle drops in his hands.
     */
    fun draw(weapon: Weapon, legs: Pose, facing: Quat, now: Carrying, hold: (Double) -> Hold): Hold {
        if (!weapon.carried) {
            // A blade or a tube goes with the shoulders and needs no hand moved.
            val held = hold(now.up)
            return Hold(held.pose, held.pose.twist(now.twist) * held.gun, held.right, held.left)
        }
        val share = now.up
        val held = if (share > 0.0) hold(1.0) else null
        if (held != null && share >= 1.0 && now.dip == 0.0 && now.twist == 0.0) {
            if (weapon.shouldered) held.pose.reachHand(Side.RIGHT, held.gun * SOCKETS.getValue(weapon).grip, facing * WING)
            return held
        }
        val lead = now.lead
        val pose = legs.copy()
        val chest = turnX(-(stoop + 1.2 * now.breath)) * turnZ(slant)
        pose[Bone.CHEST] = pose[Bone.CHEST] * chest
        pose[Bone.NECK] = chest.inverse() * pose[Bone.NECK]
        pose.clamp(Bone.CHEST)
        pose.clamp(Bone.NECK)
        if (now.alert > 0.0) {
            // He keeps his eyes on the place he knows of.
            val away = slerp(Quat.IDENTITY, now.look * pose.frame(Bone.HEAD).turn.inverse(), now.alert)
            pose.turnHead(away)
        }
        val pistol = weapon == Weapon.PISTOL
        // Behind cover he holds it upright before his chest, with no room for the barrel ahead of him.
        val at = pose.frame(Bone.CHEST).at + facing * mix(if (pistol) BELLY else hand, if (pistol) BREAST else CLOSE, now.tuck) + Vec3.UP * (0.006 * now.breath)
        val way = if (pistol) turnY(left / 8) * turnX(-40 - down / 4) else turnY(left) * turnX(-down) * turnZ(roll)
        val turn = facing * if (now.tuck > 0.0) slerp(way, if (pistol) UP_CLOSE else UPRIGHT, now.tuck) else way
        val sockets = SOCKETS.getValue(weapon)
        val support = sockets.support!!
        // A long gun comes so near that his left arm stays a little bent.
        var gun = Frame(at, turn).nearer(pose, support, ARM).nearer(pose, sockets.grip, ACROSS, Side.RIGHT)
        if (held != null) {
            // A round from ahead takes his cheek off the stock.
            for (bone in TRUNK) pose[bone] = slerp(pose[bone], held.pose[bone], if (bone == Bone.NECK || bone == Bone.HEAD) lead * (1 - now.off) else lead)
            gun = Frame(mix(gun.at, held.gun.at, share), slerp(gun.turn, held.gun.turn, share))
        }
        if (now.dip != 0.0 || now.twist != 0.0) {
            // The butt goes with his shoulder. The muzzle goes with it and drops only while no round has to leave on the line.
            // A gun that is low already drops less, or it would go into his leg.
            val most = maxOf(ARM, (pose.frame(Bone.UPPER_ARM_L).at - gun * support.at).length)
            val across = maxOf(ACROSS, (pose.frame(Bone.UPPER_ARM_R).at - gun * sockets.grip.at).length)
            val moved = pose.twist(now.twist) * gun
            val swung = slerp(gun.turn, moved.turn, now.free)
            val butt = moved * (sockets.butt ?: Vec3.ZERO)
            val drop = Quat.ofRotationVector((swung * Vec3.FORWARD cross Vec3.UP).unit() * Math.toRadians(-now.dip * now.free * mix(0.4, 1.0, share)))
            val turn = drop * swung
            gun = Frame(butt - turn * (sockets.butt ?: Vec3.ZERO), turn).nearer(pose, support, most).nearer(pose, sockets.grip, across, Side.RIGHT)
        }
        val right = pose.reachHand(Side.RIGHT, gun * sockets.grip, facing * (if (pistol) DOWN else mix(elbow, WING, lead)))
        val left = pose.reachHand(Side.LEFT, gun * support, facing * (if (pistol) Vec3(-DOWN.x, DOWN.y, DOWN.z) else Vec3(-0.25, -1.0, 0.1)))
        pose.grip(weapon)
        return Hold(pose, gun, right, left)
    }

    private companion object {
        /** The right hand with a pistol, before his belly. */
        val BELLY = Vec3(0.04, -0.24, -0.30)

        /** The same behind cover, nearer and with the muzzle up. */
        val BREAST = Vec3(0.05, -0.16, -0.26)
        val UP_CLOSE = turnY(8.0) * turnX(60.0)

        /** A long gun behind cover. */
        val CLOSE = Vec3(0.08, -0.27, -0.22)
        val UPRIGHT = turnY(20.0) * turnX(72.0) * turnZ(-50.0)

        /** Where the right elbow points when he aims a long gun: out to the side, which the player sees from the front.*/
        val WING = Vec3(1.0, -0.1, 0.2)

        /** The right elbow of a man who aims a pistol, as the hold has it. */
        val DOWN = Vec3(0.6, -1.0, 0.0)
    }
}

/** What changes from moment to moment. [up] brings the gun from 0 to 1, and [lead] his trunk, head and elbow a little sooner, so that a warning shows at once. */
internal class Carrying(val look: Quat, val up: Double, val lead: Double, val breath: Double, val alert: Double, val dip: Double, val twist: Double, val free: Double, val off: Double, val tuck: Double)

/** Bends his trunk and his head no farther than their joints go. */
internal fun Pose.wholeTrunk() { for (bone in TRUNK) clamp(bone) }

/** How far his chest is turned over his hips, in degrees clockwise. */
internal val Pose.chestTurned: Double get() {
    val turn = this[Bone.WAIST] * this[Bone.SPINE] * this[Bone.CHEST]
    return -Math.toDegrees(2 * atan2(if (turn.w < 0) -turn.y else turn.y, abs(turn.w)))
}

/** Turns the shoulders about his own spine, over still hips, by so many degrees to his left, and gives the motion that whatever goes with his chest makes. */
internal fun Pose.twist(degrees: Double): Frame {
    if (degrees == 0.0) return Frame(Vec3.ZERO, Quat.IDENTITY)
    val was = frame(Bone.CHEST)
    val part = Quat.ofRotationVector(was.turn * Vec3.UP * Math.toRadians(degrees / BACK.size))
    for (bone in BACK) {
        val parent = frame(bone.parent!!).turn
        this[bone] = parent.inverse() * part * parent * this[bone]
        clamp(bone)
    }
    val now = frame(Bone.CHEST)
    val turn = now.turn * was.turn.inverse()
    return Frame(now.at - turn * was.at, turn)
}

/** Turns the face by this much in the model. The neck does half of it. */
internal fun Pose.turnHead(turn: Quat) {
    val half = slerp(Quat.IDENTITY, turn, 0.5)
    for (bone in listOf(Bone.NECK, Bone.HEAD)) {
        val parent = frame(bone.parent!!).turn
        this[bone] = parent.inverse() * half * parent * this[bone]
        clamp(bone)
    }
}

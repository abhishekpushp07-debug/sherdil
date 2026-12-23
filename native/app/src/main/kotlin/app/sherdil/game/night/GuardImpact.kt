package app.sherdil.game.night

import app.sherdil.actors.rig.*
import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.Vec2
import app.sherdil.rules.WeaponClass
import kotlin.math.abs

internal enum class StrikeZone(val bone: Bone, val radius: Double) {
    HEAD(Bone.HEAD, .102), CHEST(Bone.CHEST, .125), WAIST(Bone.WAIST, .116),
    LEFT_ARM(Bone.UPPER_ARM_L, .072), RIGHT_ARM(Bone.UPPER_ARM_R, .072),
    LEFT_LEG(Bone.THIGH_L, .078), RIGHT_LEG(Bone.THIGH_R, .078)
}

internal enum class FallStyle { BACK, FORWARD, LEFT, RIGHT, STUMBLE, BUCKLE }

internal data class GuardSample(val pose: Pose, val place: Placement, val gun: Frame?)

/** The simulation reports head or body and a horizontal bearing. Localise the
 * remaining body contact on the animated figure, without consuming a game roll. */
internal class GuardImpact(
    val hit: Event.Hit, val tick: Long, snapshot: GuardSample, velocity: Vec2,
) {
    private val toLocal = snapshot.place.frame.turn.inverse()
    private val incoming = Vec3(hit.at.x-hit.from.x, .0, hit.at.y-hit.from.y)
    private val ray = if (incoming.length > .0001) incoming.unit() else snapshot.place.frame.turn * -Vec3.FORWARD
    private val direction = toLocal * ray
    private val stride = toLocal * Vec3(velocity.x, .0, velocity.y)
    private val power = when {
        hit.cause == Cause.BLAST -> 1.35
        hit.weapon?.type == WeaponClass.SHOTGUN -> 1.20
        hit.weapon?.type == WeaponClass.SNIPER -> 1.16
        hit.weapon?.type == WeaponClass.PISTOL -> .76
        else -> 1.0
    }
    // Stable spread within a confirmed body hit. Select which side is facing
    // the round for a glancing contact. A confirmed head hit always wins.
    private val sample = Math.floorMod(tick * 73L + hit.target * 41L + (hit.gun ?: 0L) * 31L, 101L)
    private val right = if (abs(direction.x) > .43) direction.x < .0 else sample % 2L == 0L
    private val aim = when {
        hit.head -> StrikeZone.HEAD
        hit.cause != Cause.BULLET -> StrikeZone.WAIST
        sample < 16 -> if (right) StrikeZone.RIGHT_LEG else StrikeZone.LEFT_LEG
        sample < 40 -> if (right) StrikeZone.RIGHT_ARM else StrikeZone.LEFT_ARM
        sample < 58 -> StrikeZone.WAIST
        else -> StrikeZone.CHEST
    }
    val zone: StrikeZone
    val point: Vec3
    private val attachment: Bone
    private val offsetInBone: Vec3
    init {
        val base = snapshot.pose.frame(aim.bone)
        val offset = when {
            aim == StrikeZone.LEFT_LEG || aim == StrikeZone.RIGHT_LEG -> Vec3(.0,-.192,.0)
            aim == StrikeZone.LEFT_ARM || aim == StrikeZone.RIGHT_ARM -> Vec3(.0,-.062,.0)
            // Keep the belt below the overlapping lower cap of the chest.
            aim == StrikeZone.WAIST -> Vec3(.0,-.015,.0)
            hit.head -> Vec3(.0,.082,-.019)
            else -> Vec3(.0,.047,.0)
        }
        val anchor = base * offset
        val column = snapshot.place.frame.inverse() *
            Vec3(hit.at.x, snapshot.place.feet.y, hit.at.y)
        val contact = if (hit.cause == Cause.BULLET)
            animatedGuardContact(snapshot.pose, hit.head, column, anchor, direction) else null
        zone = contact?.zone ?: aim
        val surface = contact?.point ?: (anchor - direction * zone.radius)
        point = snapshot.place.frame * surface
        attachment = contact?.bone ?: aim.bone
        offsetInBone = snapshot.pose.frame(attachment).inverse() * surface
    }

    // A wrist turning after release must not leave its wound at the shoulder.
    fun onBody(sample: GuardSample): Vec3 =
        sample.place.frame * (sample.pose.frame(attachment) * offsetInBone)

    private val leg = zone == StrikeZone.LEFT_LEG || zone == StrikeZone.RIGHT_LEG
    private val shoulder = zone == StrikeZone.LEFT_ARM || zone == StrikeZone.RIGHT_ARM
    private val rightSide = when (zone) {
        StrikeZone.LEFT_LEG, StrikeZone.LEFT_ARM -> false
        StrikeZone.RIGHT_LEG, StrikeZone.RIGHT_ARM -> true
        else -> right
    }
    private val asymmetry = (if (rightSide) 1.0 else -1.0) * when {
        leg -> .83
        shoulder -> .51
        else -> .14
    }
    val side = (direction.x * .83 + stride.x * .24 + asymmetry).coerceIn(-1.0, 1.0)
    val forward = direction.z + stride.z * .47 < .0

    fun style(last: FallStyle?): FallStyle {
        val lateral = if (side < .0) FallStyle.LEFT else FallStyle.RIGHT
        val axial = if (forward) FallStyle.FORWARD else FallStyle.BACK
        val pick = when {
            leg || zone == StrikeZone.WAIST -> FallStyle.BUCKLE
            stride.length > 1.45 -> FallStyle.STUMBLE
            hit.weapon?.type == WeaponClass.SHOTGUN && abs(direction.z) > .72 -> axial
            shoulder || abs(direction.x) > .57 -> lateral
            else -> axial
        }
        if (pick != last) return pick
        return if (pick == axial) lateral else axial
    }

    fun duration(style: FallStyle) = ((if (hit.head) 26 else when (style) {
        FallStyle.STUMBLE -> 37
        FallStyle.BUCKLE -> 28
        else -> 32
    }) / (.78 + .22 * power)).toInt()

    /** Impulse decays before the body settles. A living guard retains the
     * original leg solve and brings the weapon back with the chest. */
    fun recoil(pose: Pose, age: Int): Pose {
        if (age !in 1..10) return pose
        val push = power * smooth(.0, 2.0, age.toDouble()) * (1.0-smooth(2.0, 11.0, age.toDouble()))
        val twist = (direction.z * asymmetry - direction.x * .32) * push
        val out = pose.copy()
        fun tilt(b: Bone, a: Double) {
            out[b] = turnZ(-direction.x * a * push) * turnX(direction.z * a * push) * out[b]
        }
        tilt(Bone.WAIST, if (leg) 2.0 else 4.0)
        tilt(Bone.CHEST, if (shoulder) 10.0 else 6.0)
        out[Bone.CHEST] = turnY(-18.0 * twist) * out[Bone.CHEST]
        tilt(Bone.NECK, if (hit.head) 14.0 else 3.0)
        if (leg || shoulder) out[zone.bone] = turnX(push * (if (leg) 9.0 else -13.0)) * out[zone.bone]
        out.clamp(Bone.NECK)
        out.clamp(Bone.WAIST)
        out.clamp(Bone.CHEST)
        if (leg || shoulder) out.clamp(zone.bone)
        return out
    }

    fun placement(base: Placement, style: FallStyle, t: Double): Placement {
        val travel = smooth(.0,.67,t)
        val spin = smooth(.1,.84,t)
        val drift = stride * (minOf(.16,.45 / stride.length.coerceAtLeast(.1)) * travel)
        val axis = when (style) {
            FallStyle.LEFT -> -1.0
            FallStyle.RIGHT -> 1.0
            FallStyle.BUCKLE -> side * .34
            else -> side * .59
        }
        val slide = when (style) {
            FallStyle.STUMBLE -> direction * (.23 * travel)
            FallStyle.BUCKLE -> direction * (.024 * travel)
            else -> direction * (.094 * power * travel)
        }
        val feet = base.feet + base.frame.turn * (drift + slide + Vec3(axis * .19 * spin,.0,.0))
        val lift = snowHeight(feet.z) - snowHeight(base.feet.z)
        val radians = axis * (if (forward) .96 else -.96) * spin
        return Placement(feet + Vec3.UP*lift, base.heading + radians)
    }
}

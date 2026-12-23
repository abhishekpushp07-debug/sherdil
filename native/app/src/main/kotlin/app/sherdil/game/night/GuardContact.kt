package app.sherdil.game.night

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Vec3
import kotlin.math.abs
import kotlin.math.sqrt

/** First forward surface crossing of a visual capsule. [unit] is a unit direction. */
internal fun capsuleEntry(origin: Vec3, unit: Vec3, a: Vec3, b: Vec3, radius: Double): Double? {
    var nearest = Double.POSITIVE_INFINITY
    fun accept(distance: Double) {
        if (distance >= .0 && distance < nearest) nearest = distance
    }

    fun sphere(center: Vec3, cap: (Double) -> Boolean) {
        val delta = origin - center
        val along = delta dot unit
        val discriminant = along * along - (delta dot delta) + radius * radius
        if (discriminant < .0) return
        val root = sqrt(discriminant)
        val enter = -along - root
        val leave = -along + root
        if (cap(enter)) accept(enter)
        if (cap(leave)) accept(leave)
    }

    val axis = b - a
    val lengthSquared = axis dot axis
    if (lengthSquared < 1e-12) {
        sphere(a) { true }
        return nearest.takeIf { it.isFinite() }
    }

    val delta = origin - a
    val slope = (axis dot unit) / lengthSquared
    val height = (axis dot delta) / lengthSquared
    sphere(a) { height + slope * it <= .0 }
    sphere(b) { height + slope * it >= 1.0 }
    val crossDirection = unit - axis * slope
    val crossOrigin = delta - axis * height
    val quadratic = crossDirection dot crossDirection
    if (quadratic > 1e-12) {
        val linear = crossOrigin dot crossDirection
        val constant = (crossOrigin dot crossOrigin) - radius * radius
        val discriminant = linear * linear - quadratic * constant
        if (discriminant >= .0) {
            val root = sqrt(discriminant)
            val enter = (-linear - root) / quadratic
            val leave = (-linear + root) / quadratic
            if (height + slope * enter in .0..1.0) accept(enter)
            if (height + slope * leave in .0..1.0) accept(leave)
        }
    }
    return nearest.takeIf { it.isFinite() }
}

internal data class ContactSpot(val zone: StrikeZone, val point: Vec3, val bone: Bone)

/** Screen effects only. The caller supplies the authoritative damage class. */
internal fun animatedGuardContact(
    pose: Pose, head: Boolean, column: Vec3, anchor: Vec3, unit: Vec3,
): ContactSpot? {
    fun nearest(center: Vec3): ContactSpot? {
        val start = center - unit * 2.0
        var entry = Double.POSITIVE_INFINITY
        var front: StrikeZone? = null
        var attachment = Bone.CHEST
        fun test(zone: StrikeZone, a: Vec3, b: Vec3, radius: Double, bone: Bone = zone.bone) {
            val hit = capsuleEntry(start, unit, a, b, radius) ?: return
            if (hit < entry) {
                entry = hit
                front = zone
                attachment = bone
            }
        }
        fun center(bone: Bone) = pose.frame(bone).at
        if (head) {
            val frame = pose.frame(Bone.HEAD)
            test(StrikeZone.HEAD, frame * Vec3(.0,.047,-.008), frame * Vec3(.0,.102,.008), .082)
        } else {
            val pelvis = pose.frame(Bone.PELVIS)
            val chest = pose.frame(Bone.CHEST)
            val spine = center(Bone.SPINE)
            test(StrikeZone.WAIST, pelvis * Vec3(.0,.036,.0), spine, .116)
            test(StrikeZone.CHEST, spine, chest * Vec3(.0,.084,.0), .137)
            fun limb(zone: StrikeZone, middle: Bone, end: Bone, radius: Double, taper: Double) {
                val hinge = center(middle)
                test(zone, center(zone.bone), hinge, radius)
                test(zone, hinge, center(end), taper, middle)
            }
            limb(StrikeZone.LEFT_ARM, Bone.FOREARM_L, Bone.HAND_L, .066, .051)
            limb(StrikeZone.RIGHT_ARM, Bone.FOREARM_R, Bone.HAND_R, .066, .051)
            limb(StrikeZone.LEFT_LEG, Bone.SHIN_L, Bone.FOOT_L, .078, .056)
            limb(StrikeZone.RIGHT_LEG, Bone.SHIN_R, Bone.FOOT_R, .078, .056)
        }
        return front?.let { ContactSpot(it, start + unit * entry, attachment) }
    }

    // The simulation has no shot height. Cast through the existing animation
    // anchor first, then try the map hit column at that same height.
    val local = nearest(anchor)
    if (local != null) return local
    val lateral = anchor - column - unit * ((anchor - column) dot unit)
    return if (abs(lateral.x) + abs(lateral.z) > .001)
        nearest(Vec3(column.x, anchor.y, column.z)) else null
}

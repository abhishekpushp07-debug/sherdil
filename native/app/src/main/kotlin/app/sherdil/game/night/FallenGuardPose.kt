package app.sherdil.game.night

import app.sherdil.actors.rig.*
import kotlin.math.acos
import kotlin.math.atan
import kotlin.math.cos

/** One second at 30 Hz. Inputs belong to the last live sample, never a newly advanced walker. */
internal fun fallenGuardPose(
    start: Pose, place: Placement, progress: Double, side: Double = 1.0,
    forward: Boolean = false, zone: StrikeZone? = null,
): Pose {
    val elapsed = progress.coerceIn(.0, 1.0)
    if (elapsed == .0) return start.copy()
    // A crouching guard starts with his knees already bent. Skip the upright
    // lead-in while retaining the same settle time and the exact first pose.
    val bentStart = smooth(.11, .35, -start.pelvis.y)
    val t = elapsed + (1.0 - elapsed) * bentStart * (if (forward) .41 else .30)
    val hit = side.coerceIn(-1.0, 1.0)
    val buckle = smooth(.025, .55, t)
    val slide = smooth(.43, .94, t)
    val drop = smooth(.28, .79, t)
    val settle = smooth(.78, .88, t) - smooth(.88, 1.0, t)
    val pitch = if (forward) -31.0 * buckle - 59.0 * drop + 3.0 * settle else 21.0 * buckle + 69.0 * drop - 3.0 * settle
    val yaw = turnY(14.0 * hit * drop)
    val travel = if (forward) -.40 * buckle - .28 * slide else .34 * buckle + .09 * slide
    val seat = yaw * Vec3(.055 * hit * buckle, .0, travel)
    val world = place.frame.turn
    val z = place.feet.z + (world * seat).z
    val grade = (snowHeight(z - .77) - snowHeight(z + .77)) / 1.54
    val slope = world.inverse() * Quat.about(Vec3.RIGHT, atan(grade)) * world
    val target = AT_EASE.copy()
    target.pelvis = seat.copy(y = start.pelvis.y)
    target[Bone.PELVIS] = slope * yaw * turnX(pitch)
    val brace = smooth(.03, .34, t) * (1.0 - smooth(.43, .77, t))
    target.bend(Bone.WAIST, flex = 12.0 * brace, aside = 6.0 * hit * brace)
    if (forward) target.bend(Bone.SPINE, flex = 3.9 * drop)
    target.bend(Bone.CHEST, flex = 9.0 * brace, twist = 12.0 * hit * brace)
    target.bend(Bone.NECK, flex = 15.0 * brace + 6.0 * settle, twist = (if (forward) 30.0 else 19.0) * hit * drop)
    target.bend(Bone.HEAD, flex = 6.0 * brace, twist = (if (forward) 27.0 else 8.0) * hit * drop)
    for (limb in Side.entries) {
        val lead = hit * limb.sign
        if (forward) {
            // Turn onto the knees, reach forward and fold both elbows out.
            val kneel = smooth(.0, .49, t)
            val spill = smooth(.40, .83, t)
            val thighPitch = mix(13.0 + 2.0 * kneel, -82.5 - 1.6 * lead, spill)
            val shinPitch = mix(-12.0 - 100.0 * kneel, -108.5 + 1.6 * lead, spill)
            target[thigh(limb)] = turnX(-pitch) * turnY(limb.sign * (6.0 + 6.0 * spill)) * turnX(thighPitch)
            target[shin(limb)] = turnX(shinPitch - thighPitch)
            target[foot(limb)] = turnX(39.0 * smooth(.0, .23, t))
            target[toe(limb)] = turnX(21.0 * kneel)
            val open = smooth(.16 + .04 * lead, .70 + .05 * lead, t)
            target[upperArm(limb)] = turnZ(limb.sign * mix(21.0, 80.0 + 16.0 * lead, open)) *
                turnX(mix(51.0, 13.0, open)) * turnY(-limb.sign * 89.0 * open)
            target.bend(forearm(limb), flex = 57.0 + 25.0 * open - 10.0 * lead, twist = 13.0 * open)
            target.bend(hand(limb), flex = -7.0, aside = 5.0 * open)
            continue
        }
        // First fold both knees. As the seat takes the weight, let one boot slide
        // away and derive the lower-leg angle that leaves its heel on the snow.
        val thighPitch = mix(12.0 + 122.0 * buckle, 106.0 + 9.0 * lead, slide)
        val bent = -8.0 - 42.0 * smooth(.0, .31, t) + 80.0 * smooth(.31, .61, t)
        val reach = (.019 - .014 * lead - .455 * cos(Math.toRadians(thighPitch))) / .415
        val shinPitch = mix(bent, Math.toDegrees(acos(reach.coerceIn(.0, 1.0))), smooth(.46, .67, t))
        target[thigh(limb)] = turnX(-pitch) * turnY(-limb.sign * (5.0 + 11.0 * drop)) * turnX(thighPitch)
        target[shin(limb)] = turnX(shinPitch - thighPitch)
        target[foot(limb)] = turnX((-shinPitch).coerceIn(-10.0, 39.0) + 12.0 * slide)
        val loose = smooth(.19 + lead * .04, .75 + lead * .04, t)
        target.bend(upperArm(limb), flex = mix(33.0, -14.0, loose),
            aside = mix(16.0, 34.0 + 13.0 * lead, loose), twist = -24.0 * loose)
        target.bend(forearm(limb), flex = mix(47.0, 19.0 - 6.0 * lead, loose), twist = 26.0 * loose)
        target.bend(hand(limb), flex = 7.0, aside = -6.0 * loose)
    }
    target.releaseArms(t, hit, forward, 1.0 - .85 * bentStart)
    // The hit leg loses support first, even if the bearing forces the torso
    // the other way. Let the floor solve below see the articulated boots.
    val failing = when (zone) {
        StrikeZone.LEFT_LEG -> Side.LEFT
        StrikeZone.RIGHT_LEG -> Side.RIGHT
        else -> null
    }
    if (failing != null) {
        val fold = smooth(.03, .22, elapsed) * (1.0 - smooth(.26, .48, elapsed))
        fun flex(bone: Bone, degrees: Double) {
            target[bone] = target[bone] * turnX(degrees * fold)
            target.clamp(bone)
        }
        flex(thigh(failing), 11.0)
        flex(shin(failing), -24.0)
        flex(foot(failing), 13.0)
    }
    // The buckling leg no longer bears weight. Its heel swings behind the
    // knee until the seat or knee pads take the load. Keep a crouched boot low.
    val looseLeg = failing ?: if (hit < .0) Side.LEFT else Side.RIGHT
    val release = (1.0 - bentStart) * smooth(.07, .29, elapsed) *
        (1.0 - smooth(.325, .54, elapsed)) * (.52 + .48 * kotlin.math.abs(hit))
    if (release > .0) {
        val shin = shin(looseLeg)
        val foot = foot(looseLeg)
        target[shin] = turnX(-(if (forward) 32.0 else 24.0) * release) * target[shin]
        target[foot] = turnX(11.0 * release) * target[foot]
        target.clamp(shin)
        target.clamp(foot)
    }
    val take = smooth(.0, .29, elapsed)
    val body = if (take == 1.0) target else start.blend(target, take)
    // Find the first point of contact using the floor at each joint, not at the root.
    val solved = solve(body, place)
    val platform = place.feet.y - snowHeight(place.feet.z)
    var gap = Double.POSITIVE_INFINITY
    fun rest(p: Vec3, radius: Double = .0) {
        gap = minOf(gap, p.y - platform - snowHeight(p.z) - radius)
    }
    rest(solved[Bone.PELVIS].at, .145)
    rest(solved[Bone.CHEST].at, .130)
    rest(solved[Socket.HEAD].at, .130)
    for (limb in Side.entries) {
        rest(solved[heel(limb)].at, .007 * drop)
        rest(solved[toeTip(limb)].at, if (forward) .022 * buckle else .007 * buckle)
        rest(solved[foot(limb)].at, .085)
        rest(solved[shin(limb)].at, .085)
        rest(solved[upperArm(limb)].at, .078)
        rest(solved[forearm(limb)].at, .056)
        rest(solved[hand(limb)].at, if (forward) .033 else .043)
        rest(solved[palm(limb)].at, if (forward) .028 else .048)
    }
    body.pelvis -= Vec3.UP * (gap * smooth(.0, .12, elapsed))
    return body
}

/** As the shoulder falls away, the trailing arm carries on outwards. Estimate
 * its drop from release on the one-second fall clock, then hand the end of
 * the arc back to the grounded pose. No Verlet history on a replay or pause. */
private fun Pose.releaseArms(t: Double, hit: Double, forward: Boolean, support: Double) {
    val trail = if (hit < .0) Side.RIGHT else Side.LEFT
    val lead = if (trail == Side.LEFT) Side.RIGHT else Side.LEFT
    val open = smooth(.04, .41, t)
    val fall = smooth(.41, .736, t)
    val spread = support * open * (1.0 - fall) * (.65 + .35 * kotlin.math.abs(hit))
    if (spread <= .0) return
    val tuck = spread * (if (forward) 1.0 else .76)
    this[Bone.NECK] = this[Bone.NECK] * turnZ(-7.0 * hit * tuck) * turnX(-10.0 * tuck)
    this[Bone.HEAD] = this[Bone.HEAD] * turnY(13.0 * hit * tuck) * turnX(-6.0 * tuck)
    this[Bone.CHEST] = this[Bone.CHEST] * turnZ(-10.0 * hit * tuck)
    val arm = turnZ(trail.sign * mix(48.0, 91.0, open)) *
        turnX(mix(24.0, -7.0, open)) * turnY(-trail.sign * 18.0)
    val seconds = (t - .30).coerceIn(.0, .31)
    val down = frame(Bone.CHEST).turn.inverse() * -Vec3.UP
    val axis = arm * -Vec3.UP
    val direction = (axis * ARM_REACH + down * (4.905 * seconds * seconds)).unit()
    val carried = Quat.arc(axis, direction) * arm
    val girdle = this[clavicle(trail)] * this[upperArm(trail)]
    this[clavicle(trail)] = turnZ(trail.sign * 14.0 * spread)
    this[upperArm(trail)] = this[clavicle(trail)].inverse() * slerp(girdle, carried, spread)
    clamp(upperArm(trail))
    val elbow = forearm(trail)
    val straighten = support * smooth(.15, .36, t) * (1.0 - smooth(.42, .76, t))
    this[elbow] = turnX(-(if (forward) 51.0 else 31.0) * straighten) * this[elbow]
    clamp(elbow)
    this[forearm(lead)] = turnX(14.0 * spread) * this[forearm(lead)]
    val lag = support * smooth(.20, .43, t) * (1.0 - smooth(.47, .73, t))
    this[hand(trail)] = turnX(-17.0 * lag) * this[hand(trail)]
    clamp(hand(trail))
}

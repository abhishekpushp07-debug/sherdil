package app.sherdil.game.night

import app.sherdil.actors.rig.*
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import kotlin.math.abs
import kotlin.math.sign

private fun easeStep(t: Double): Double = t.coerceIn(0.0, 1.0).let { it * it * (3.0 - 2.0 * it) }

/** The twelve signal treads rise 25 cm for each 10 cm west. [place] already includes raised.
 * Phase comes entirely from position, so backing down or resuming a save retraces the steps. */
internal fun signalClimbPose(base: Pose, place: Placement, body: Soldier): Pose {
    val rise = body.raised
    if (rise < 0.0 || rise >= 3.0 || body.hp <= 0.0 || body.stance != Stance.STAND ||
        abs(body.pos.y - 98.05) > .201) return base
    // Lift the lead boot on the last approach stride. Waiting for the body to
    // rise leaves the walking toe underneath the first two boards. A passing
    // soldier or one resting on the level ground keeps the normal gait.
    val approach = body.pos.x - 88.2
    val exiting = rise == .0 && body.velocity.x > abs(body.velocity.y) && body.heading > .0
    if (rise == 0.0) {
        if (exiting) {
            if (approach !in .0..1.20) return base
        } else if (approach !in .0.. .66 || body.velocity.x >= -abs(body.velocity.y)) return base
    } else if (abs(approach + .4 * rise) > .051) return base

    val step = rise / .25
    val low = step.toInt()
    val progress = step - low
    // Clear the steel nosing vertically before bringing the swinging boot forward.
    val swing = easeStep((progress - .21) / .79)
    val carry = if (low % 2 == 0) Side.LEFT else Side.RIGHT
    val pose = base.copy()
    val model = place.frame.inverse()
    val yaw = (place.frame.turn * base[Bone.PELVIS]).twistAbout(Vec3.UP)
    val forward = yaw * Vec3.FORWARD
    val uphill = easeStep(.5 - forward.x)
    val onFlight = easeStep((step - .40) / .60)
    val across = onFlight * easeStep((abs(forward.z) - .25) / .30)
    val ground = snowHeight(body.pos.y)
    for (side in Side.entries) {
        val standing = side == carry
        // The leading boot takes the first tread before its partner comes
        // forward. Moving them in unison drags the rear sole along the snow.
        val weight = when {
            rise > .0 -> easeStep((12.0 - step) / .66)
            exiting && standing -> easeStep((.37 - approach) / .37)
            exiting -> easeStep((.54 - approach) / .35)
            standing -> easeStep((.66 - approach) / .425)
            else -> easeStep((.46 - approach) / .40)
        }
        val span = minOf(2, 12 - low)
        val tread = if (standing) low + 1.0 else low + span * swing
        val lift = if (standing) 0.0 else 4 * progress * (1 - progress)
        // Give the trailing toe room behind the first board, and clear the
        // roof before swinging forward into the longer walking stride.
        val clearance = if (low == 11) .195 else .11
        val retreat = if (low == 0) .092 else .052
        val level = if (standing) .25 * tread else .25 * (low + span * easeStep(progress)) + clearance * lift
        var track = (yaw * Vec3.RIGHT) * (side.sign * .118)
        if (across > .0) {
            // During a turn the inside boot has to swing around its partner
            // while the contact stays on the narrow board. Keep that arc
            // inside the rail if the soldier climbed off centre.
            val inside = track.x < .0
            val around = if (inside) (.26 * (track.z / .020).coerceIn(-1.0, 1.0) - track.z) * lift else .0
            val offset = body.pos.y - 98.05
            val toward = (if (inside) track.z else -track.z) * sign(offset)
            // Hold the outside foot clear until the hips turn away from the rail.
            val release = if (!inside && offset * forward.z < .0) smooth(-.030, -.005, toward)
                else smooth(.010, .025, toward)
            val rail = (offset - offset.coerceIn(-.03, .03)) * release
            val inward = rail * (if (inside) lift else 1.0 - lift)
            // Shift weight from toe to heel as the hips turn across the tread.
            // The outside sole pivots first. Fade this shift as the foot lifts.
            val pivot = if (inside) .13 else -.32
            val roll = (1 - lift) * easeStep(1 - abs(forward.x - pivot) / .40)
            val ahead = if (inside) .040 * roll else .0
            val lateral = side.sign * roll * (if (inside) .090 else -.060)
            val treadOffset = mix(track.x, track.x.coerceIn(.025, .05) + ahead, across)
            track = Vec3(treadOffset, .0, track.z + across * (around - inward + lateral))
        }
        // Going up he pushes off the toe with the heel clear. Going down the heel catches
        // the narrow tread first. Follow the hips, even when the rifle points sideways.
        val contact = Vec3(88.25 - .10 * tread + mix(.025, .012, uphill) + retreat * lift,
            ground + level, body.pos.y) + track
        val anchor = mix(heel(side).rest.at, toeTip(side).rest.at, uphill) - foot(side).rest.copy(y = 0.0)
        // Keep the ball almost level while it still overlaps the 18 cm
        // tread. Roll the heel into the final step down to snow.
        val pitch = -mix(12.0, 1.5, onFlight) * (1 - uphill) * easeStep((level - rise) / .22) * easeStep(step)
        val turn = yaw * turnX(pitch)
        var sole = model * Frame(contact - turn * anchor, turn)
        var heelUp = uphill * (27.0 + 9.0 * lift)
        if (weight < 1.0 || exiting) {
            // Blend the sole before solving the knee. Blending joint angles
            // after planting bows the supporting foot through the surface.
            val toes = base.frame(toe(side))
            val ball = toe(side).offset + Vec3.UP * foot(side).rest.y
            val walkHeel = Math.toDegrees(base[toe(side)].toRotationVector().x)
            val height = when {
                rise > .0 -> 3.0 - rise
                exiting -> {
                    val toeHeight = (toes * toeTip(side).local.at).y
                    val roll = .004 + .024 * easeStep((walkHeel - 10.0) / 22.0)
                    maxOf(.0, roll - toeHeight) * easeStep((1.20 - approach) / .22)
                }
                standing -> .0
                else -> {
                    val toeHeight = (toes * toeTip(side).local.at).y
                    minOf(.0, .012 - toeHeight) * easeStep((.66 - approach) / .20)
                }
            }
            val walk = toes.at - toes.turn * ball + Vec3.UP * height
            val target = mix(walk, sole.at, weight)
            val arc = if (rise > .0) Vec3.ZERO else if (exiting) {
                // Walker can be midway through either stride. Hold the rear
                // heel east of the board until the walking foot passes it.
                val clear = maxOf(.0, 88.354 - (place.frame * target).x)
                val ahead = if (standing) clear * easeStep(approach / .14) else clear
                val liftOff = if (standing) .075 else .025 * easeStep(((place.frame * walk).x - 88.40) / .25)
                model.turn * Vec3(ahead, liftOff * 4 * weight * (1 - weight), .0)
            } else {
                val swingBy = if (standing) Vec3(.13, .13, .0) else Vec3(.04, .065, .0)
                model.turn * swingBy * (4 * weight * (1 - weight))
            }
            sole = Frame(target + arc, slerp(toes.turn, sole.turn, weight))
            heelUp = mix(walkHeel, heelUp, weight)
        }
        pose.plantFoot(side, sole, heelUp)
    }
    return pose
}

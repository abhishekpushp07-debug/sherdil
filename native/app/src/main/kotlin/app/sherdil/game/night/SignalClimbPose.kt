package app.sherdil.game.night

import app.sherdil.actors.rig.*
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import kotlin.math.abs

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
    if (rise == 0.0) {
        if (approach !in .0.. .42 || body.velocity.x >= -abs(body.velocity.y)) return base
    } else if (abs(approach + .4 * rise) > .051) return base

    val step = rise / .25
    val low = step.toInt()
    val progress = step - low
    // Clear the steel nosing vertically before bringing the swinging boot forward.
    val swing = easeStep((progress - .21) / .79)
    val carry = if (low % 2 == 0) Side.LEFT else Side.RIGHT
    val weight = if (rise == 0.0) easeStep((.42 - approach) / .36)
                 else easeStep((12.0 - step) / .72)
    val pose = base.copy()
    val model = place.frame.inverse()
    val yaw = (place.frame.turn * base[Bone.PELVIS]).twistAbout(Vec3.UP)
    val forward = yaw * Vec3.FORWARD
    val uphill = easeStep(.5 - forward.x)
    val ground = snowHeight(body.pos.y)
    for (side in Side.entries) {
        val standing = side == carry
        val span = minOf(2, 12 - low)
        val tread = if (standing) low + 1.0 else low + span * swing
        val lift = if (standing) 0.0 else 4 * progress * (1 - progress)
        val level = if (standing) .25 * tread else .25 * (low + span * easeStep(progress)) + .11 * lift
        val track = (yaw * Vec3.RIGHT) * (side.sign * .118)
        // Going up he pushes off the toe with the heel clear. Going down the heel catches
        // the narrow tread first. Follow the hips, even when the rifle points sideways.
        val contact = Vec3(88.25 - .10 * tread + mix(.025, .012, uphill) + .052 * lift,
            ground + level, body.pos.y) + track
        val anchor = mix(heel(side).rest.at, toeTip(side).rest.at, uphill) - foot(side).rest.copy(y = 0.0)
        val pitch = -12.0 * (1 - uphill) * easeStep((level - rise) / .22)
        val turn = yaw * turnX(pitch)
        val sole = model * Frame(contact - turn * anchor, turn)
        pose.plantFoot(side, sole, heelUp = uphill * (27.0 + 9.0 * lift))
        if (weight < 1.0) {
            for (bone in listOf(thigh(side), shin(side), foot(side), toe(side))) {
                pose[bone] = slerp(base[bone], pose[bone], weight)
            }
        }
    }
    return pose
}

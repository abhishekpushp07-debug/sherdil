package app.sherdil.game.night

import app.sherdil.actors.rig.BIND
import app.sherdil.actors.rig.JOINT_FLOATS
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.joint
import app.sherdil.actors.rig.solve
import app.sherdil.rules.*
import kotlin.math.abs

private val soles = arrayOf(Socket.HEEL_L, Socket.HEEL_R, Socket.TOE_L, Socket.TOE_R)
private val soleBind = solve(BIND)
private const val SOLE_CLEARANCE = .014

/** The rules report the centre and height of the step. If the rig was
 * unavailable or airborne, offset by half a boot stance at that same event. */
internal fun bootContact(body: Body, step: Event.Step, tick: Long): Vec3 {
    val speed = body.velocity.length
    val gait = (body as? Soldier)?.gait ?: Gait.RUN
    val stride = Steps.length(body.stance, gait)
    val ticks = (TICKS_PER_SECOND * stride / speed.coerceAtLeast(.1)).toLong().coerceAtLeast(1)
    val side = if ((tick / ticks + step.who) and 1L == 0L) 1 else -1
    val facing = forward(body.heading)
    val offset = side * Socket.HEEL_R.rest.at.x
    val x = step.at.x - facing.y * offset
    val z = step.at.y + facing.x * offset
    return Vec3(x, snowHeight(z) + step.raised + SOLE_CLEARANCE, z)
}

/** A rules stride need not occur on a visual heel strike. Pick the heel or
 * toe actually bearing weight, and reject another shelf or a stale step. */
internal fun PatrolPose.bootContact(world: World, step: Event.Step): Vec3? {
    val palette = matrices(world)
    var best = .055
    var contact: Vec3? = null
    for (sole in soles) {
        val point = soleBind[sole].at
        val b = sole.bone.joint * JOINT_FLOATS
        fun axis(i: Int) = palette[b+i]*point.x + palette[b+i+4]*point.y +
            palette[b+i+8]*point.z + palette[b+i+12]
        val x = axis(0)
        val z = axis(2)
        val dx = x - step.at.x
        val dz = z - step.at.y
        if (dx * dx + dz * dz > .65 * .65) continue
        val support = snowHeight(z) + step.raised
        val gap = abs(axis(1) - support)
        if (gap < best) {
            best = gap
            contact = Vec3(x, support + SOLE_CLEARANCE, z)
        }
    }
    return contact
}

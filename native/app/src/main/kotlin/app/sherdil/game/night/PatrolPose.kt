package app.sherdil.game.night

import app.sherdil.actors.foe.FoeBody
import app.sherdil.actors.hold.*
import app.sherdil.actors.rig.*
import app.sherdil.actors.walk.Walker
import app.sherdil.rules.DT
import app.sherdil.rules.Stance
import app.sherdil.rules.World
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.ceil

/** An occupant owns its pose history. Never carry it across a checkpoint restore. */
internal class PatrolPose(private val id: Long, private val player: Boolean) {
    private val walker = if (player) Walker(id) else null
    private val recent = if (player) Recent(id) else null
    private val sentry = if (player) null else FoeBody(id)
    private val solved = Solved()
    private val skin = FloatArray(PALETTE_FLOATS)
    private val bones = ByteBuffer.allocateDirect(64 * (JOINTS + 1))
        .order(ByteOrder.nativeOrder()).asFloatBuffer()
    private var packed = false
    private var weaponFrame: Frame? = null

    fun observe(world: World) {
        packed = false
        walker?.observe(world)
        recent?.observe(world)
        sentry?.observe(world)
    }

    /** The flash and the renderer share one solve, even when a frame covers several ticks. */
    fun muzzle(world: World): Vec3? {
        val weapon = if (player) world.soldier.gun?.weapon else world.foe(id)?.kind?.weapon
        if (weapon == null) return null
        if (!packed) matrices(world)
        return weaponFrame?.times(SOCKETS.getValue(weapon).muzzle)
    }

    fun matrices(world: World): FloatBuffer {
        if (packed) {
            bones.rewind()
            return bones
        }
        if (!player) {
            val moment = checkNotNull(sentry!!.sample(1.0))
            val feet = moment.placement.feet
            val shift = Vec3.UP * (snowHeight(feet.z) - feet.y)
            val gun = moment.gun?.frame
            return pack(moment.pose, moment.placement.copy(feet = feet + shift), gun?.copy(at = gun.at + shift))
        }
        val body = world.soldier
        check(id == body.id)
        val moment = walker!!.sample(1.0)
        val feet = moment.placement.feet
        val place = moment.placement.copy(feet = feet.copy(y = snowHeight(feet.z) + body.raised))
        val weapon = body.gun?.weapon ?: return pack(moment.pose, place, null)
        val history = recent!!
        val aim = history.aim()
        val heading = aim?.heading ?: Math.toDegrees(body.heading)
        val raised = when (upperPose(body, history.sinceShot, history.sinceHurt)) {
            UpperPose.IDLE, UpperPose.ROLLING, UpperPose.CLIMBING, UpperPose.DOWN -> 0.0
            UpperPose.SETTLING -> (1 - body.aim.settle / ceil(weapon.settle / DT).coerceAtLeast(1.0)).coerceIn(0.0, 1.0)
            else -> 1.0
        }
        val stance = if (body.stance == Stance.STAND) 0.0 else 1.0
        val hold = hold(weapon, moment.pose, stance, pitch = aim?.pitch ?: 0.0,
            bearing = Math.IEEEremainder(heading - Math.toDegrees(place.heading) - moment.pose.hips, 360.0),
            raised = raised, dip = history.dip())
        val hands = history.hands(hold.pouch)
        val man = if (hands == null) hold else hold.with(weapon, hands)
        return pack(man.pose, place, place.frame * man.gun)
    }

    private fun pack(pose: Pose, place: Placement, gun: Frame?): FloatBuffer {
        palette(solve(pose, place, solved), skin)
        bones.clear()
        bones.put(skin)
        // The last rigid joint is in hand space already. Collapse a missing rifle to a point.
        column(gun?.turn?.times(Vec3.RIGHT) ?: Vec3.ZERO)
        column(gun?.turn?.times(Vec3.UP) ?: Vec3.ZERO)
        column(gun?.turn?.times(-Vec3.FORWARD) ?: Vec3.ZERO)
        column(gun?.at ?: place.feet, 1f)
        bones.flip()
        weaponFrame = gun
        packed = true
        return bones
    }

    private fun column(v: Vec3, w: Float = 0f) {
        bones.put(v.x.toFloat()).put(v.y.toFloat()).put(v.z.toFloat()).put(w)
    }
}

package app.sherdil.game.night

import app.sherdil.actors.foe.FoeBody
import app.sherdil.actors.hold.*
import app.sherdil.actors.rig.*
import app.sherdil.actors.walk.Walker
import app.sherdil.rules.DT
import app.sherdil.rules.Stance
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.moment
import app.sherdil.rules.resumeAt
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
    private var gait: World? = null

    // Walker plants heels and toes separately, before it solves the knees and hips.
    // Give only that read-only observer the visible incline. Reuse its small view of
    // the current bodies and resume from the source clock, never step this world.
    private fun onSnow(world: World): World {
        val guard = if (player) null else world.foe(id)
        var view = gait
        if (view == null || view.soldier !== world.soldier || view.foes.firstOrNull() !== guard) {
            val ground = world.terrain
            val snow = object : Terrain {
                override fun height(at: Vec2) = snowHeight(at.y)
                override fun surface(at: Vec2) = ground.surface(at)
            }
            view = World(world.seed, world.size, world.soldier, world.nextId, listOfNotNull(guard), terrain = snow)
            gait = view
        }
        view.resumeAt(world.moment)
        return view
    }

    fun observe(world: World) {
        packed = false
        val snow = onSnow(world)
        walker?.observe(snow)
        recent?.observe(world)
        sentry?.observe(snow)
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
            val gun = moment.gun?.frame
            val roof = world.foe(id)?.raised ?: 0.0
            if (roof == 0.0) return pack(moment.pose, moment.placement, gun)
            val shift = Vec3.UP * roof
            return pack(moment.pose, moment.placement.copy(feet = moment.placement.feet + shift), gun?.copy(at = gun.at + shift))
        }
        val body = world.soldier
        check(id == body.id)
        val moment = walker!!.sample(1.0)
        val place = if (body.raised == 0.0) moment.placement else
            moment.placement.copy(feet = moment.placement.feet + Vec3.UP * body.raised)
        val pose = signalClimbPose(moment.pose, place, body)
        val weapon = body.gun?.weapon ?: return pack(pose, place, null)
        val history = recent!!
        val aim = history.aim()
        val heading = aim?.heading ?: Math.toDegrees(body.heading)
        val raised = when (upperPose(body, history.sinceShot, history.sinceHurt)) {
            UpperPose.IDLE, UpperPose.ROLLING, UpperPose.CLIMBING, UpperPose.DOWN -> 0.0
            UpperPose.SETTLING -> (1 - body.aim.settle / ceil(weapon.settle / DT).coerceAtLeast(1.0)).coerceIn(0.0, 1.0)
            else -> 1.0
        }
        val stance = if (body.stance == Stance.STAND) 0.0 else 1.0
        val hold = hold(weapon, pose, stance, pitch = aim?.pitch ?: 0.0,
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

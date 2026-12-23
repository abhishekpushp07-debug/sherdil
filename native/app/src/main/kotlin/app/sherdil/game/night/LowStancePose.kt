package app.sherdil.game.night

import app.sherdil.actors.rig.*
import app.sherdil.rules.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.atan

/** Per-player render-only progress. The mission owns the stance and its clock. */
internal class LowStancePose {
    private var source: World? = null
    private var tick = -1L
    private var progress = .0
    private var travel = .0
    private var moving = .0
    var slope = Quat.IDENTITY
        private set
    val prone get() = smooth(.0, 1.0, progress)
    val crawl get() = sin(PI * travel / .40) * moving

    fun observe(world: World) {
        val man = world.soldier
        if (world === source && world.tick == tick) return
        val next = man.change?.to ?: man.stance
        val down = next == Stance.PRONE
        val left = (man.change?.ticksLeft ?: 0).toDouble() / PRONE_TICKS
        if (world !== source || world.tick != tick + 1) {
            progress = when {
                down -> 1.0 - left
                man.stance == Stance.PRONE -> left
                else -> .0
            }
            travel = .0
            moving = .0
        } else {
            val change = man.change
            val target = if (down) 1.0 else .0
            // Reversals finish smoothly, even when the rules cancel the change immediately.
            progress = if (change != null && (down || man.stance == Stance.PRONE)) {
                progress + (target - progress) / (change.ticksLeft + 1)
            } else (progress + (if (down) 1.0 else -1.0) / PRONE_TICKS).coerceIn(.0, 1.0)
            if (abs(progress) < 1e-8) progress = .0
            if (abs(1 - progress) < 1e-8) progress = 1.0
            if (progress > .0) {
                val speed = man.velocity.length
                travel += speed * DT
                moving = (moving + (if (speed > .01) .18 else -.18)).coerceIn(.0, 1.0)
            } else {
                travel = .0
                moving = .0
            }
        }
        source = world
        tick = world.tick
    }

    fun apply(
        base: Pose, body: Soldier, heading: Double = body.heading,
        floor: Double = snowHeight(body.pos.y),
    ): Pose {
        slope = Quat.IDENTITY
        if (body.hp <= .0 || body.action is Action.Roll || body.action is Action.Climb) return base
        val down = prone
        if (down == .0) {
            if (body.stance != Stance.CROUCH || body.change != null || body.guard != Guard.OPEN) return base
            return crouch(base)
        }
        val yaw = base[Bone.PELVIS].twistAbout(Vec3.UP)
        val high = smooth(.0, .52, progress)
        val slide = smooth(.42, 1.0, progress)
        val pitch = mix(-32.0, -66.0, slide)
        val world = Quat.about(Vec3.UP, -heading)
        val z = body.pos.y
        val ground = snowHeight(z)
        val near = snowHeight(z - .50)
        val far = snowHeight(z + .50)
        val grade = near - far
        val rise = maxOf(.0, (near + far - 2 * ground) * .34)
        slope = world.inverse() * Quat.about(Vec3.RIGHT, atan(grade)) * world
        fun height(v: Vec3) = v.y + ground - snowHeight(z + (world * v).z)
        val crest = abs(snowHeight(z - 1.2) + snowHeight(z + 1.2) - 2 * ground) > .0001
        val target = base.copy()
        val seat = Vec3(.0, .0, .12)
        target.pelvis = seat + Vec3.UP * (mix(.55, .16 + rise, slide) - Bone.PELVIS.rest.y - height(seat))
        target[Bone.PELVIS] = slope * yaw * turnX(pitch)
        for (side in Side.entries) {
            val draw = maxOf(.0, side.sign * crawl) * slide
            val thighAngle = mix(8.0, -82.5, slide)
            val shinAngle = -107.0 - 11.0 * draw
            val splay = turnY(side.sign * (10.0 + 18.0 * draw))
            target[thigh(side)] = turnX(-pitch) * splay * turnX(thighAngle)
            target[shin(side)] = turnX(shinAngle - thighAngle)
            target[foot(side)] = turnX(38.0)
            target[toe(side)] = turnX(18.0)
            if (crest && slide > .0) {
                val knee = target.frame(shin(side)).at
                val adjust = Math.toDegrees((height(knee) - .092) / .410) * slide
                target[thigh(side)] = target[thigh(side)] * turnX(adjust)
                target.clamp(thigh(side))
                target[shin(side)] = turnX(shinAngle - thighAngle - adjust)
                val tip = target.frame(toe(side)) * toeTip(side).local.at
                val roll = Math.toDegrees((height(tip) - .025 - .089 * draw) / .37)
                target[shin(side)] = target[shin(side)] * turnX(roll * slide)
                target.clamp(shin(side))
            }
        }
        val result = if (high == 1.0) target else base.blend(target, high)
        var gap = Double.POSITIVE_INFINITY
        for (side in Side.entries) {
            val heelY = height(result.frame(foot(side)) * heel(side).local.at)
            val toeY = height(result.frame(toe(side)) * toeTip(side).local.at)
            val kneeY = height(result.frame(shin(side)).at)
            gap = minOf(gap, minOf(heelY, toeY - .025 * high, kneeY - .092))
        }
        // Walker lowers the root before a downhill step. A crawling soldier
        // already rests on the sampled snow, so blend out that extra dip.
        result.pelvis -= Vec3.UP * (gap + (floor - ground) * high)
        return if (body.stance == Stance.CROUCH || body.change?.to == Stance.CROUCH) crouch(result) else result
    }

    private fun crouch(base: Pose): Pose {
        val limit = .613 - Bone.PELVIS.rest.y
        if (base.pelvis.y <= limit) return base
        val low = base.copy()
        low.pelvis = base.pelvis.copy(y = limit)
        for (side in Side.entries) {
            val boot = base.frame(foot(side))
            low.reachAnkle(side, boot.at)
            low[foot(side)] = low.frame(shin(side)).turn.inverse() * boot.turn
            low.clamp(foot(side))
        }
        return low
    }
}

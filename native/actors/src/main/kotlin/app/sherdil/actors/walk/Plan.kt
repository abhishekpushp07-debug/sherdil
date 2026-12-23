package app.sherdil.actors.walk

import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.DT
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

internal fun right(heading: Double) = Vec2(StrictMath.cos(heading), StrictMath.sin(heading))
internal infix fun Vec2.dot(o: Vec2) = x * o.x + y * o.y

/**
 * One boot. [at] is the ground under the ankle when the sole is flat, and the heel and the ball have their own ground heights.
 * The boot turns about whatever touches the ground, so a planted boot can roll without sliding.
 */
internal data class Foot(
    val at: Vec2,
    val yaw: Double,
    val heelY: Double,
    val ballY: Double,
    /** Above 0 the toe is up and the heel carries. Below 0 the heel is up and the ball or the toe carries. */
    val pitch: Double = 0.0,
    val lift: Double = 0.0,
    val planted: Boolean = true,
    /** The share of the last tick that had passed when this boot landed or let go. */
    val since: Double = 0.0,
    /** How fast it moves, turns, rolls and rises, in one tick. */
    val speed: Vec2 = Vec2(0.0, 0.0),
    val spin: Double = 0.0,
    val roll: Double = 0.0,
    val climb: Double = 0.0,
) {
    /** How far the ground lifts his toes above his heel, in radians. */
    val slope get() = StrictMath.asin(((ballY - heelY) / SOLE).coerceIn(-0.9, 0.9))
}

/** A boot flat on the ground, with heel and ball each at the height of the terrain under it. */
internal fun print(terrain: Terrain, at: Vec2, yaw: Double): Foot {
    val ahead = forward(yaw)
    val heel = at + ahead * -HEEL_BACK
    val low = terrain.height(heel)
    if (terrain.level) return Foot(at, yaw, low, low)
    var high = low
    // The boot keeps its length, so on a slope the ball is a little nearer from above.
    repeat(3) {
        val rise = (high - low).coerceIn(-0.9 * SOLE, 0.9 * SOLE)
        high = terrain.height(heel + ahead * sqrt(SOLE * SOLE - rise * rise))
    }
    return Foot(at, yaw, low, high)
}

/** Everything the limbs need to know about one moment. All angles are in radians and never jump by a full turn. */
internal data class Plan(
    val root: Vec2,
    val ground: Double,
    /** The hips lag behind the root by [drift], move over the foot that carries by [sway] to the right, and stand at [height] above sea level. */
    val drift: Vec2,
    val sway: Double,
    val height: Double,
    val hips: Double,
    val chest: Double,
    val head: Double,
    /** How far the trunk leans from upright, as a vector on the map. */
    val lean: Vec2,
    /** How much of the lean is a bow over bent knees, in radians. It brings the arms forward. */
    val bow: Double,
    val breath: Double,
    /** How far the arms swing with the opposite legs, and how bent the elbows are. */
    val arms: Double,
    val elbow: Double,
    val left: Foot,
    val right: Foot,
    /** How much further his back bends than the lean, in radians. His pelvis takes no part in it, so his legs do not notice. */
    val stoop: Double = 0.0,
) {
    fun foot(side: Side) = if (side == Side.LEFT) left else right
}

/** A smooth curve through finished ticks. It arrives at each one with the speed it had since the one before. */
private fun curve(before: Double, from: Double, to: Double, t: Double) = bend(from, to, from - before, to - from, t)

internal fun bend(from: Double, to: Double, leaving: Double, arriving: Double, t: Double): Double {
    val u = 1 - t
    return u * u * (1 + 2 * t) * from + t * t * (3 - 2 * t) * to + u * u * t * leaving - t * t * u * arriving
}

internal fun blend(before: Plan, from: Plan, to: Plan, t: Double): Plan {
    if (t <= 0.0) return from
    if (t >= 1.0) return to
    // Inline, because each call would make three objects for its numbers otherwise.
    val way = Ticks(before, from, to, t)
    return Plan(
        way.spot { it.root }, way.mix { it.ground }, way.spot { it.drift }, way.mix { it.sway }, way.mix { it.height }, way.mix { it.hips }, way.mix { it.chest }, way.mix { it.head },
        way.spot { it.lean }, way.mix { it.bow }, way.mix { it.breath }, way.mix { it.arms }, way.mix { it.elbow },
        blend(from.left, to.left, t), blend(from.right, to.right, t), way.mix { it.stoop },
    )
}

private class Ticks(val before: Plan, val from: Plan, val to: Plan, val t: Double) {
    inline fun mix(of: (Plan) -> Double) = curve(of(before), of(from), of(to), t)
    inline fun spot(of: (Plan) -> Vec2): Vec2 {
        val a = of(before)
        val b = of(from)
        val c = of(to)
        return Vec2(curve(a.x, b.x, c.x, t), curve(a.y, b.y, c.y, t))
    }
}

private fun blend(from: Foot, to: Foot, t: Double): Foot {
    val down = if (from.planted) to.planted || t <= to.since else to.planted && t >= to.since
    if (down) {
        // A boot on the ground rolls one way only, or its contact would flicker.
        val way = to.pitch - from.pitch
        fun held(roll: Double) = roll.coerceIn(min(0.0, 3 * way), max(0.0, 3 * way))
        return (if (to.planted) to else from).copy(pitch = bend(from.pitch, to.pitch, held(from.roll), held(to.roll), t))
    }
    val pitch = bend(from.pitch, to.pitch, from.roll, to.roll, t)
    // A boot is at rest when it leaves the ground and again when it meets it, wherever in the tick that happens.
    val start = if (from.planted) to.since else 0.0
    val end = if (to.planted) to.since else 1.0
    val part = end - start
    val share = (t - start) / part
    fun mix(of: (Foot) -> Double, speed: (Foot) -> Double) = bend(of(from), of(to), speed(from) * part, speed(to) * part, share)
    return Foot(
        Vec2(mix({ it.at.x }, { it.speed.x }), mix({ it.at.y }, { it.speed.y })), mix({ it.yaw }, { it.spin }),
        from.heelY + (to.heelY - from.heelY) * share, from.ballY + (to.ballY - from.ballY) * share,
        pitch, max(0.0, mix({ it.lift }, { it.climb })), planted = false,
    )
}

/** A value that follows its target without overshooting, whatever its speed was. */
internal class Spring(var at: Double, private val rate: Double) {
    var speed = 0.0
    private val fade = StrictMath.exp(-rate * STEP)

    fun follow(target: Double): Double {
        val gap = at - target
        val push = (speed + rate * gap) * STEP
        at = target + (gap + push) * fade
        speed = (speed - rate * push) * fade
        return at
    }

    /** Follows an angle the short way round. */
    fun turnTo(heading: Double) = follow(at + turn(at, heading))

    /** Stops at a place it may not pass. */
    fun hold(place: Double) {
        at = place
        speed = 0.0
    }

    private companion object {
        const val STEP = DT
    }
}

internal fun Vec2.at(height: Double) = Vec3(x, height, y)

package app.sherdil.actors.walk

import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** Stairs and terraces. Between two places this far apart, ground that differs by more than [EDGE] is an edge and no slope. */
private const val SPACED = 0.03
private const val EDGE = 0.05

/** A boot keeps this far from an edge beside it, and farther from a wall before its toe, where it has to go up next. On a short tread it takes what there is. */
private val ROOM = listOf(0.03 to 0.12, 0.03 to 0.03, 0.015 to 0.02, 0.005 to 0.005)

/** Going up, the wall before his toes counts more, because his leg pulls the boot against it as it leaves. */
private val ROOM_UP = listOf(0.03 to 0.12, 0.03 to 0.03, 0.001 to 0.025, 0.001 to 0.012, 0.005 to 0.005)

/** Where the ground changes level by an edge, his hips go up or down over this distance to either side. */
private const val RAMP = 0.40

/** At rest no boot stands higher above him, or lower, than this. */
private const val ONE_STEP = 0.25
private const val LATE = 0.12

/** The heights along a line, from so far before its start to so far past its end. */
private class Profile(terrain: Terrain, start: Vec2, private val way: Vec2, private val from: Double, to: Double) {
    private val apart = (to - from) / ceil((to - from) / SPACED)
    private val heights = DoubleArray(((to - from) / apart + 1.5).toInt()) { terrain.height(start + way * (from + it * apart)) }
    val edge get() = (1 until heights.size).any { abs(heights[it] - heights[it - 1]) > EDGE }
    fun highest(low: Double, high: Double) = (place(low)..place(high)).maxOf { heights[it] }
    fun lowest(low: Double, high: Double) = (place(low)..place(high)).minOf { heights[it] }
    private fun place(at: Double) = ((at - from) / apart + 0.5).toInt().coerceIn(heights.indices)
}

/** The highest ground anywhere under a boot. */
internal fun Terrain.highest(at: Vec2, yaw: Double) = Profile(this, at, forward(yaw), -HEEL_BACK, TIP_AHEAD).highest(-1.0, 1.0)

/** Whether he is about to go over an edge, or has just done so. */
internal fun Terrain.ledge(at: Vec2, travel: Vec2) = !level && Profile(this, at, travel, -2 * RAMP, 2 * RAMP).edge

/**
 * The height that his hips go by. At an edge it is a ramp, and he goes up it late, because the lower boot has to reach.
 */
internal fun Terrain.ramp(at: Vec2, travel: Vec2): Double {
    if (level) return height(at)
    val profile = Profile(this, at, travel, -2 * RAMP, 2 * RAMP)
    if (!profile.edge) return height(at)
    return (0..16).sumOf { profile.lowest(-RAMP + it * RAMP / 8 - LATE, -RAMP + it * RAMP / 8) } / 17
}

/**
 * The boot on the tread nearest to this place where the whole sole fits, for no boot stands across an edge. Where the ground goes up from the
 * standing boot, he does not step beside it again.
 */
internal fun Terrain.tread(at: Vec2, yaw: Double, travel: Vec2, stands: Double) = seat(at, yaw, travel, stands) ?: print(this, at, yaw)

/**
 * Where a boot rests: the nearest such place along his way or to its side, because he may stand along an edge. It is no more than one step
 * above or below his own height.
 */
internal fun Terrain.rest(at: Vec2, yaw: Double, travel: Vec2, own: Double) =
    listOf(travel, Vec2(-travel.y, travel.x)).mapNotNull { seat(at, yaw, it, own - ONE_STEP, own + ONE_STEP) }.minByOrNull { distance(it.at, at) } ?: print(this, at, yaw)

private fun Terrain.seat(at: Vec2, yaw: Double, travel: Vec2, stands: Double, highest: Double = 1e9): Foot? {
    if (level) return print(this, at, yaw)
    val ahead = forward(yaw)
    fun fits(place: Vec2, room: Pair<Double, Double>): Boolean {
        val sole = Profile(this, place, ahead, -HEEL_BACK - room.first, TIP_AHEAD + room.second)
        return !sole.edge || !Profile(this, place, ahead, -HEEL_BACK - room.first, TIP_AHEAD + room.first).edge && sole.highest(-1.0, 1.0) < height(place) + EDGE
    }
    if (highest == 1e9 && fits(at, ROOM[0])) return print(this, at, yaw)
    val up = height(at + ahead * TIP_AHEAD) > stands + EDGE
    for (room in if (up) ROOM_UP else ROOM) for (tries in 0..80) {
        val place = at + travel * ((tries + 1) / 2 * if (tries % 2 == 0) 0.01 else -0.01)
        if (fits(place, room) && (if (highest == 1e9) !(up && height(place) < stands + EDGE) else height(place) in stands..highest)) return print(this, place, yaw)
    }
    return null
}

/**
 * How high a boot must be after it has gone so far of its way to the goal, or null where no edge lies between. It goes straight to the next
 * place that it has to clear.
 */
internal fun Terrain.over(from: Foot, goal: Foot, gone: Double, time: Double): Double? {
    if (level) return null
    val long = distance(from.at, goal.at)
    if (long < 0.02) return null
    val travel = (goal.at + from.at * -1.0) * (1 / long)
    val along = forward(goal.yaw) dot travel
    val back = min(-HEEL_BACK * along, TIP_AHEAD * along) - 0.015
    val front = max(-HEEL_BACK * along, TIP_AHEAD * along) + 0.015
    val ground = Profile(this, from.at, travel, back, long + front)
    if (!ground.edge) return null
    val start = max(from.heelY, from.ballY)
    val end = max(goal.heelY, goal.ballY)
    fun needs(at: Double) = if (at < 0.02) start else if (at > long - 0.02) end else ground.highest(at + back, at + front)
    var steepest = -1e9
    var at = max(0.03, gone)
    while (at < long) { steepest = max(steepest, (needs(at) - start) / at); at += SPACED }
    steepest = max(steepest, (end - start) / long)
    val way = if (steepest > 0) start + steepest * gone else start + (end - start) * time
    if (gone <= 0.02) return max(way, start)
    // Down over an edge he must not cut its corner within this tick.
    return max(way, (1..8).filter { gone * it / 8 >= 0.02 }.maxOf { needs(gone * it / 8).let { need -> if (need < start) start + (need + 0.01 - start) * 8 / it else need } })
}

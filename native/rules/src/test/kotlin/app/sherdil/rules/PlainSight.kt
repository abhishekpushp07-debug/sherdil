package app.sherdil.rules

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * The sight rules written the slow and plain way: every piece, no grid, no shortcuts. The game's own version must give
 * the same bits. It copies its geometry instead of sharing it, so a fault there cannot hide in both.
 */
internal class PlainSight(private val world: World) {
    private val terrain = world.terrain

    private fun enter(shape: Shape, from: Vec2, dx: Double, dy: Double): Double {
        fun endless(inside: Boolean) = if (inside) Double.NEGATIVE_INFINITY else Double.POSITIVE_INFINITY
        fun band(near: Double, far: Double, step: Double) =
            if (step == 0.0) endless(near <= 0.0 && far >= 0.0) else min(near / step, far / step)
        return when (shape) {
            is Shape.Box -> max(band(shape.x - from.x, shape.x + shape.w - from.x, dx), band(shape.y - from.y, shape.y + shape.h - from.y, dy))
            is Shape.Circle -> {
                val toX = shape.x - from.x
                val toY = shape.y - from.y
                val square = dx * dx + dy * dy
                val cross = toX * dy - toY * dx
                val reach = shape.r * shape.r * square - cross * cross
                if (square == 0.0) endless(from in shape)
                else if (reach < 0.0) endless(false)
                else (toX * dx + toY * dy - sqrt(reach)) / square
            }
        }
    }

    private fun leave(shape: Shape, from: Vec2, dx: Double, dy: Double) = -enter(shape, from, -dx, -dy)

    /** Where the line first and last touches the shape. */
    private fun contact(from: Vec2, to: Vec2, shape: Shape): Pair<Double, Double>? {
        val turned = to.x < from.x || to.x == from.x && to.y < from.y
        val (start, end) = if (turned) to to from else from to to
        val enter = enter(shape, start, end.x - start.x, end.y - start.y)
        val leave = leave(shape, start, end.x - start.x, end.y - start.y)
        val inside = from in shape
        if (!inside && to !in shape && !(enter <= leave + 1e-12 && enter <= 1.0 && leave >= 0.0)) return null
        val near = if (inside) 0.0 else (if (turned) 1 - leave else enter).coerceIn(0.0, 1.0)
        return near to (if (turned) 1 - enter else leave).coerceIn(near, 1.0)
    }

    private fun meets(from: Vec2, fromZ: Double, to: Vec2, toZ: Double, above: Double, start: Double, end: Double): Double? {
        if (terrain !is ZoneTerrain) {
            val steps = max(1, ceil(distance(from, to) * (end - start) / 0.25).toInt())
            return (0..steps).map { start + (end - start) * it / steps }
                .find { fromZ + (toZ - fromZ) * it <= terrain.height(between(from, to, it)) + above + 1e-9 }
        }
        val spans = world.zones.map { Triple(enter(it.shape, from, to.x - from.x, to.y - from.y), leave(it.shape, from, to.x - from.x, to.y - from.y), it.ground) }
        var t = start
        while (true) {
            val ahead = spans.filter { (enter, leave) -> leave - enter > 1e-12 && leave > t + 1e-12 }
            val under = ahead.indexOfFirst { it.first <= t + 1e-12 }
            // Only the zones that lie over this one can end it early.
            val next = (if (under < 0) ahead.map { it.first } else ahead.take(under).map { it.first } + ahead[under].second).fold(end, ::min)
            val top = (ahead.getOrNull(under)?.third ?: 0.0) + above + 1e-9
            val z = fromZ + (toZ - fromZ) * t
            if (z <= top) return t
            if (fromZ + (toZ - fromZ) * next <= top) return (t + (z - top) / (fromZ - toZ)).coerceIn(t, next)
            if (next >= end - 1e-12) return null
            t = next
        }
    }

    /** Every piece in the way with its place on the line, nearest first. */
    private fun contacts(from: Vec2, fromHeight: Double, to: Vec2, toHeight: Double): List<Pair<Double, Cover>> {
        val ground = terrain.height(from)
        val farGround = terrain.height(to)
        val target = farGround + toHeight
        return world.cover.mapNotNull { piece ->
            val (near, far) = contact(from, to, piece.shape) ?: return@mapNotNull null
            if (near == 0.0) return@mapNotNull null
            val height = piece.kind.height.metres
            val met = meets(from, ground + fromHeight, to, target, height, near, far)
            val sheltered = (1 - far) * distance(from, to) <= 1.5 + 1e-9 && ground - farGround < 3.0 - 1e-9 &&
                target <= height + terrain.height(between(from, to, far - 1e-12))
            (met ?: if (sheltered) near else null)?.let { it to piece }
        }.sortedWith(compareBy({ it.first }, { it.second.id }))
    }

    private fun groundStop(from: Vec2, fromHeight: Double, to: Vec2, toHeight: Double): Double? {
        val ground = terrain.height(from)
        val farGround = terrain.height(to)
        val eye = ground + fromHeight
        val target = farGround + toHeight
        fun stop(start: Double, end: Double, a: Double, b: Double) =
            if (end - start > 1e-12) meets(from, a, to, b, -2e-9, start, end) else null
        val whole = stop(0.0, 1.0, eye, target) ?: return null
        val looksDown = ground >= farGround
        val feet = max(ground, farGround)
        val drop = if (looksDown) eye - target else target - eye
        val reach = min(1.0, 1.0 / distance(from, to))
        val sinks = (if (looksDown) fromHeight else toHeight) / drop
        if (drop <= 0.0 || sinks >= reach) return whole
        return if (looksDown) stop(0.0, sinks, eye, target) ?: stop(sinks, reach, feet, feet) ?: stop(reach, 1.0, eye, target)
        else stop(0.0, 1 - reach, eye, target) ?: stop(1 - reach, 1 - sinks, feet, feet) ?: stop(1 - sinks, 1.0, eye, target)
    }

    fun lineOfSight(from: Vec2, fromHeight: Double, to: Vec2, toHeight: Double) =
        contacts(from, fromHeight, to, toHeight).isEmpty() && groundStop(from, fromHeight, to, toHeight) == null

    fun bulletPath(from: Vec2, fromHeight: Double, to: Vec2, toHeight: Double, penetration: Int): BulletPath {
        val ground = groundStop(from, fromHeight, to, toHeight)
        val met = contacts(from, fromHeight, to, toHeight).filter { ground == null || it.first <= ground }
        val stop = met.indexOfFirst { penetration < it.second.kind.material.stops }
        val pieces = met.map { it.second }
        if (stop >= 0) return BulletPath(pieces.take(stop + 1), met[stop].first, pieces[stop], 0.0)
        return BulletPath(pieces, ground, null, if (ground == null) pieces.fold(1.0) { scale, _ -> scale * 0.5 } else 0.0)
    }

    fun visionRange(viewer: Body, at: Vec2): Double {
        val lit = world.weather in listOf(Weather.DUSK, Weather.NIGHT) && world.lamps.any { distance(it, at) <= 10.0 + 1e-9 }
        return (if (viewer is Foe) viewer.kind.sight else 340.0) * (if (lit) Weather.CLEAR else world.weather).sight
    }

    fun canSee(viewer: Body, target: Body): Boolean {
        val metres = distance(viewer.pos, target.pos)
        if (metres > visionRange(viewer, target.pos) * target.stance.row.sight) return false
        val off = abs(turn(viewer.heading, headingOf(target.pos - viewer.pos)))
        if (viewer is Foe && metres > 0.0 && off > viewer.kind.cone * PI / 360) return false
        return lineOfSight(viewer.pos, viewer.eyes, target.pos, target.eyes)
    }
}

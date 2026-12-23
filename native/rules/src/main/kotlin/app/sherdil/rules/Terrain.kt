package app.sherdil.rules

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** The one ground that feet, eyes and bullets share. The mountain mesh replaces the map's flat zones behind this. */
interface Terrain {
    /** Metres above sea level. */
    fun height(at: Vec2): Double
    fun surface(at: Vec2): Surface

    /** Metres of room above the ground there, or null under the open sky. */
    fun ceiling(at: Vec2): Double? = null

    /** True when the whole map is level, so sight can skip looking up heights. */
    val level: Boolean get() = false

    /**
     * How far along the line it first comes down to this height above the ground, looking only from start to end, or null.
     * Both ends are above sea level. This answer samples the ground every quarter metre, so it is slow and can miss a sharp edge.
     * Zones have an exact answer below, and a mountain mesh needs its own too.
     */
    fun meets(from: Vec2, fromZ: Double, to: Vec2, toZ: Double, above: Double, start: Double = 0.0, end: Double = 1.0): Double? {
        val steps = max(1, ceil(distance(from, to) * (end - start) / SAMPLE_METRES).toInt())
        for (step in 0..steps) {
            val t = start + (end - start) * step / steps
            if (fromZ + (toZ - fromZ) * t <= height(between(from, to, t)) + above + HAIR) return t
        }
        return null
    }

    private companion object {
        const val SAMPLE_METRES = 0.25
    }
}

class ZoneTerrain(zones: List<Zone>) : Terrain {
    /** Copies of a world share this list, so it never changes. It is read by index, because an iterator is garbage every time. */
    private val zones = zones.toList()
    override val level = this.zones.all { it.ground == 0.0 }
    private val highest = this.zones.maxOfOrNull { it.ground }?.coerceAtLeast(0.0) ?: 0.0
    override fun height(at: Vec2) = zoneAt(at)?.ground ?: 0.0
    override fun surface(at: Vec2) = zoneAt(at)?.surface ?: Surface.GROUND
    override fun ceiling(at: Vec2) = zoneAt(at)?.ceiling

    private fun zoneAt(at: Vec2): Zone? {
        for (index in zones.indices) if (at in zones[index].shape) return zones[index]
        return null
    }

    /** Goes from one change of ground to the next, so no ridge is too narrow. Flat ground lies between them. */
    override fun meets(from: Vec2, fromZ: Double, to: Vec2, toZ: Double, above: Double, start: Double, end: Double): Double? {
        // Nothing on the map is as high as the lowest part of the line.
        if (min(fromZ + (toZ - fromZ) * start, fromZ + (toZ - fromZ) * end) > highest + above + HAIR) return null
        val dx = to.x - from.x
        val dy = to.y - from.y
        var t = start
        while (true) {
            var ground = 0.0
            var next = end
            if (!level) for (index in zones.indices) {
                val zone = zones[index]
                val enter = zone.shape.enter(from, dx, dy)
                val leave = zone.shape.leave(from, dx, dy)
                if (leave - enter <= SLIVER || leave <= t + SLIVER) continue
                if (enter > t + SLIVER) {
                    next = min(next, enter)
                    continue
                }
                ground = zone.ground
                next = min(next, leave)
                // The zones after this one lie under it.
                break
            }
            val top = ground + above + HAIR
            val z = fromZ + (toZ - fromZ) * t
            if (z <= top) return t
            if (fromZ + (toZ - fromZ) * next <= top) return (t + (z - top) / (fromZ - toZ)).coerceIn(t, next)
            if (!(next < end - SLIVER)) return null
            t = next
        }
    }
}

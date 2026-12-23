package app.sherdil.game.campaign

import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.crossing
import kotlin.math.abs
import kotlin.math.hypot

/** A telegraphed game attack. The mark is fixed before the projectile appears. */
internal class LedgeGrenade {
    var x = .0
        private set
    var north = .0
        private set
    private var age = -1
    val remaining get() = if (age in 0 until WARNING_TICKS) WARNING_TICKS - age else 0
    val impact get() = age == WARNING_TICKS
    val risk get() = if (remaining > 0) .18f + .82f * age / WARNING_TICKS else 0f

    fun tick(canThrow: Boolean, east: Double, playerNorth: Double, low: Boolean): Int {
        if (age < 0) {
            if (canThrow && abs(east) <= 5.3 && playerNorth in 33.0..37.0) {
                x = east.coerceIn(-4.1, 4.1)
                north = playerNorth.coerceIn(33.2, 36.8)
                age = 0
            }
            return 0
        }

        age++
        if (age >= WARNING_TICKS + RECOVERY) age = -1
        if (!impact || hypot(east - x, playerNorth - north) >= RADIUS) return 0
        val protected = low && hypot(east - COVER.x, playerNorth - COVER.y) > COVER.r + .12 &&
            crossing(Vec2(x, north), Vec2(east, playerNorth), COVER) != null
        return if (protected) 0 else DAMAGE
    }

    fun scene(out: SceneSink) {
        if (remaining > 0) out.put(Feature.LANDING, x, north, RADIUS)
        if (age in WIND_UP until WARNING_TICKS) {
            val t = (age - WIND_UP).toDouble() / (WARNING_TICKS - WIND_UP)
            val lift = (1.0 - t) * HAND_HEIGHT + 13.6 * t * (1.0 - t)
            out.elevated(Feature.THROWN, 9.0 + (x - 9.0) * t, 44.0 + (north - 44.0) * t, .26, lift, 7.5 * t)
        }
        if (age in WARNING_TICKS until WARNING_TICKS + FLASH_TICKS) out.put(Feature.BLAST, x, north, 2.15)
    }

    companion object {
        const val WARNING_TICKS = 58
        private const val WIND_UP = 20
        private const val RECOVERY = 104
        private const val FLASH_TICKS = 12
        private const val DAMAGE = 28
        private const val RADIUS = 3.65
        private const val HAND_HEIGHT = Rockslide.LEDGE + 1.05
        private val COVER = Shape.Circle(-5.45, 34.75, .98)

        fun isCoverRock(x: Double, y: Double) = x == COVER.x && y == COVER.y

        fun cover(out: SceneSink) = out.put(Feature.ROCK, COVER.x, COVER.y, 1.4)
    }
}

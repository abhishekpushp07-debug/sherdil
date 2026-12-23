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
    val viewTick get() = if (age in 0..VIEW_END) age else -1
    enum class Safety { MOVE, COVER, CLEAR }
    var safety = Safety.CLEAR
        private set
    val remaining get() = if (age in 0 until WARNING_TICKS) WARNING_TICKS - age else 0
    val impact get() = age == WARNING_TICKS
    val dustAge get() = if (age in WARNING_TICKS until WARNING_TICKS + 24) age - WARNING_TICKS else -1
    val risk get() = if (remaining > 0) .18f + .82f * age / WARNING_TICKS else 0f

    fun tick(canThrow: Boolean, east: Double, playerNorth: Double, low: Boolean): Int {
        if (age < 0) {
            if (canThrow && abs(east) <= 5.3 && playerNorth in 33.0..37.0) {
                x = east.coerceIn(-4.1, 4.1)
                north = playerNorth.coerceIn(33.2, 36.8)
                age = 0
                safety = protection(east, playerNorth, low)
            }
            return 0
        }

        age++
        if (age >= WARNING_TICKS + RECOVERY) age = -1
        if (remaining > 0 || impact) safety = protection(east, playerNorth, low)
        return if (impact && safety == Safety.MOVE) DAMAGE else 0
    }

    private fun protection(east: Double, playerNorth: Double, low: Boolean): Safety {
        if (hypot(east - x, playerNorth - north) >= RADIUS) return Safety.CLEAR
        val protected = low && hypot(east - COVER.x, playerNorth - COVER.y) >= BODY_RADIUS - .000001 &&
            crossing(Vec2(x, north), Vec2(east, playerNorth), COVER) != null
        return if (protected) Safety.COVER else Safety.MOVE
    }

    fun scene(out: SceneSink) {
        if (remaining > 0) out.put(Feature.LANDING, x, north, RADIUS)
        if (age in WIND_UP until WARNING_TICKS) {
            val t = (age - WIND_UP).toDouble() / (WARNING_TICKS - WIND_UP)
            val lift = (1.0 - t) * HAND_HEIGHT + .5 * 9.81 * FLIGHT_TIME * FLIGHT_TIME * t * (1.0 - t)
            out.elevated(Feature.THROWN, 9.0 + (x - 9.0) * t, 44.0 + (north - 44.0) * t, .26, lift, 7.5 * t)
        }
        if (age in WARNING_TICKS until WARNING_TICKS + FLASH_TICKS) out.put(Feature.BLAST, x, north, FLASH_SIZE)
    }

    companion object {
        const val WARNING_TICKS = 58
        const val VIEW_END = WARNING_TICKS + 27
        private const val WIND_UP = 20
        private const val RECOVERY = 104
        private const val FLASH_TICKS = 12
        private const val DAMAGE = 28
        private const val FLIGHT_TIME = (WARNING_TICKS - WIND_UP) / 30.0
        private const val BODY_RADIUS = 1.10
        const val FLASH_SIZE = 2.15
        const val RADIUS = 3.65
        private const val HAND_HEIGHT = Rockslide.LEDGE + 1.05
        private val COVER = Shape.Circle(-5.45, 34.75, .98)

        /** Project the attempted step onto the rock instead of cancelling
         * both axes. A glancing retreat can still slide round its shoulder. */
        fun movePastRock(east: Double, north: Double): Vec2? {
            val dx = east - COVER.x
            val dy = north - COVER.y
            if (abs(dx) >= BODY_RADIUS || abs(dy) >= BODY_RADIUS) return null
            val d = hypot(dx, dy)
            if (d >= BODY_RADIUS) return null
            if (d == .0) return Vec2(COVER.x + BODY_RADIUS, COVER.y)
            return Vec2(COVER.x + dx * BODY_RADIUS / d, COVER.y + dy * BODY_RADIUS / d)
        }

        fun isCoverRock(x: Double, y: Double) = x == COVER.x && y == COVER.y

        fun cover(out: SceneSink) = out.put(Feature.ROCK, COVER.x, COVER.y, 1.4)
    }
}

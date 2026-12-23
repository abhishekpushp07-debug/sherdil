package app.sherdil.game.expedition

import app.sherdil.firstnight.NightView
import app.sherdil.firstnight.Step
import app.sherdil.rules.Shape
import app.sherdil.rules.TICKS_PER_SECOND

/** Keep the world-space footprint fixed while the last half-second of light fades.
 * A replay, checkpoint or pause can move directly to any tick of the burn. */
internal class FlarePool(private val uniform: Uniform) {
    fun interface Uniform {
        fun set(east: Float, south: Float, inverseRadius: Float, strength: Float)
    }

    private var last: Shape.Circle? = null
    private var level = 0

    init {
        uniform.set(0f, 0f, 0f, 0f)
    }

    fun update(view: NightView) {
        val pool = if (view.flareTicks > 0) (view.step as? Step.Defend)?.flare else null
        val fade = TICKS_PER_SECOND / 2
        val next = if (pool == null) 0 else minOf(view.flareTicks, fade)
        if (next == level && pool == last) return
        if (pool == null) uniform.set(0f, 0f, 0f, 0f)
        else uniform.set(pool.x.toFloat(), pool.y.toFloat(), (1.0 / pool.r).toFloat(), next.toFloat() / fade)
        last = pool
        level = next
    }
}

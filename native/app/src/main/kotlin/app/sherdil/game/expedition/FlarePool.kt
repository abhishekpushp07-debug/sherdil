package app.sherdil.game.expedition

import app.sherdil.firstnight.NightView
import app.sherdil.firstnight.Step
import app.sherdil.game.night.NightSession
import app.sherdil.rules.Shape
import app.sherdil.rules.TICKS_PER_SECOND

/** Keep the world-space footprint fixed while the last half-second of light fades.
 * A replay, checkpoint or pause can move directly to any tick of the burn. */
internal class FlarePool(landscape: Uniform) {
    fun interface Uniform {
        fun set(east: Float, south: Float, inverseRadius: Float, strength: Float)
    }

    private var last: Shape.Circle? = null
    private var level = 0
    private val fade = TICKS_PER_SECOND / 2
    private val targets = ArrayList<Uniform>()

    init {
        attach(landscape)
    }

    // The renderer keeps actor slots and reuses them throughout a mission.
    // A newly visible patrol must get the current level even during a steady burn.
    fun attach(receiver: Uniform) {
        targets.add(receiver)
        write(receiver)
    }

    private fun write(receiver: Uniform) {
        val pool = last
        if (pool == null) receiver.set(0f, 0f, 0f, 0f)
        else receiver.set(pool.x.toFloat(), pool.y.toFloat(), (1.0 / pool.r).toFloat(), level.toFloat() / fade)
    }

    fun update(session: NightSession) = update(session.view)

    fun update(view: NightView) {
        val pool = if (view.flareTicks > 0) (view.step as? Step.Defend)?.flare else null
        val next = if (pool == null) 0 else minOf(view.flareTicks, fade)
        if (next == level && pool == last) return
        last = pool
        level = next
        for (i in targets.indices) write(targets[i])
    }
}

package app.sherdil.game.night

import app.sherdil.rules.Event
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/** The soldier's last sound stays at its source, in metres, for one simulation second. */
internal class NoiseRing {
    var centre: Vec2? = null
        private set
    var raised = 0.0
        private set
    var radius = 0.0
        private set
    var opacity = 0f
        private set

    private var previous: World? = null
    private var completed = -1L
    private var heard = -1L

    fun clear() {
        previous = null
        completed = -1L
        heard = -1L
        centre = null
        raised = 0.0
        radius = 0.0
        opacity = 0f
    }

    /** Observe each completed tick, including those between display frames. */
    fun observe(world: World) {
        if (world !== previous || world.tick < completed) clear()
        if (world.tick == completed) return
        previous = world
        completed = world.tick
        if (completed == 0L) return
        val player = world.soldier.id
        for (event in world.events) {
            when (event) {
                is Event.Step -> if (event.who == player) sound(event.at, event.raised, event.radius)
                is Event.Noise -> if (event.who == player) sound(event.at, event.raised, event.radius)
                else -> Unit
            }
        }
        if (centre == null) return
        val age = completed - heard
        if (age >= TICKS_PER_SECOND) clear() else opacity = 1f - age.toFloat() / TICKS_PER_SECOND
    }

    private fun sound(at: Vec2, height: Double, metres: Double) {
        // A later quiet step replaces an older shot, but cannot win against a shot this tick.
        if (metres <= 0.0 || heard == completed && metres <= radius) return
        heard = completed
        centre = at
        raised = height
        radius = metres
    }
}

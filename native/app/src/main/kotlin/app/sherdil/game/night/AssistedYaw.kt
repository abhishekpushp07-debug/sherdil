package app.sherdil.game.night

import app.sherdil.rules.Foe
import app.sherdil.rules.Status
import app.sherdil.rules.World
import app.sherdil.rules.hostile
import kotlin.math.abs
import kotlin.math.atan2

/** One turn toward a tapped figure. Never follow an actor behind cover. */
internal class AssistedYaw {
    private var selected: Foe? = null
    private var tick = 0L
    private var bearing = .0
    var reducedMotion = false
    val turning get() = selected != null
    var completedTurns = 0L
        private set

    fun cancel() {
        selected = null
    }

    fun begin(world: World, foe: Foe) {
        val from = world.soldier.pos
        val to = foe.pos
        selected = foe.takeUnless { from == to }
        tick = world.tick
        // Retain only the bearing seen at selection. Moving after the tap
        // must not drag the view or reveal a change in the guard's route.
        bearing = Math.toDegrees(atan2(to.x - from.x, from.y - to.y)).mod(360.0)
    }

    fun advance(world: World, current: Double): Double {
        val target = selected ?: return current
        if (world.tick < tick || world.status != Status.PLAYING || target.id !in world.visible ||
            world.foe(target.id) !== target || !target.hostile) {
            cancel()
            return current
        }
        if (tick == world.tick) return current
        val limit = (world.tick - tick) * if (reducedMotion) 2.0 else 4.0
        tick = world.tick
        val arc = Math.IEEEremainder(bearing - current, 360.0)
        if (abs(arc) <= limit + 1e-9) {
            completedTurns++
            cancel()
            return bearing
        }
        return (current + arc.coerceIn(-limit, limit)).mod(360.0)
    }
}

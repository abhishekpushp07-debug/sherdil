package app.sherdil.actors.hold

import app.sherdil.rules.Event
import app.sherdil.rules.World
import app.sherdil.rules.keyedEvents

/**
 * What the events of earlier ticks still mean for one actor's pose.
 * Show it every completed tick once. Showing it the same tick again changes nothing.
 */
class Recent(private val who: Long) {
    private var tick = 0L
    private var shotTick: Long? = null
    private var hurtTick: Long? = null

    /** Ticks since this actor's last shot and last wound. 0 means during the last completed tick. */
    val sinceShot get() = shotTick?.let { tick - 1 - it }
    val sinceHurt get() = hurtTick?.let { tick - 1 - it }

    fun observe(world: World) {
        if (world.tick == tick) return
        tick = world.tick
        for ((id, event) in world.keyedEvents()) {
            if (event is Event.Shot && event.who == who) shotTick = id.tick
            if (event is Event.Hit && event.target == who) hurtTick = id.tick
        }
    }
}

package app.sherdil.actors.hold

import app.sherdil.rules.Event
import app.sherdil.rules.EventKey
import app.sherdil.rules.World
import app.sherdil.rules.keyedEvents

/** How long a flash stays in view, in ticks. A frame that covers two ticks still shows it. */
const val FLASH_TICKS = 2

/** One round leaving the muzzle. The id is the shot's own, so it can be drawn often and counted once. */
data class Flash(val id: EventKey, val shot: Event.Shot)

/**
 * What the events of earlier ticks still show on one actor.
 * Show it every completed tick once. Showing it the same tick again changes nothing.
 */
class Recent(private val who: Long) {
    private var tick = 0L
    private var shotTick: Long? = null
    private var hurtTick: Long? = null

    /** Ticks since this actor's last shot and last wound. 0 means during the last completed tick. */
    val sinceShot get() = shotTick?.let { tick - 1 - it }
    val sinceHurt get() = hurtTick?.let { tick - 1 - it }

    private val lit = mutableListOf<Flash>()

    /** The flashes in view, oldest first. */
    val flashes: List<Flash> get() = lit

    fun observe(world: World) {
        if (world.tick == tick) return
        tick = world.tick
        lit.removeAll { tick - it.id.tick > FLASH_TICKS }
        for ((id, event) in world.keyedEvents()) {
            if (event is Event.Shot && event.who == who) {
                shotTick = id.tick
                lit += Flash(id, event)
            }
            if (event is Event.Hit && event.target == who) hurtTick = id.tick
        }
    }
}

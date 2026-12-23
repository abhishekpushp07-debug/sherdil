package app.sherdil.game.night

import app.sherdil.rules.*

/** A quick look over the bags should not pump the lens. Drive the longer
 * shoulder move from mission ticks, independent of target visibility. */
internal class CoverLook {
    private var source: World? = null
    private var tick = 0L
    private var held = 0
    private var travel = 0

    fun advance(world: World): Double {
        if (source !== world || world.tick < tick) {
            source = world
            tick = world.tick
            held = 0
            travel = 0
        }
        if (world.tick > tick) {
            val dt = (world.tick - tick).coerceAtMost(4L).toInt()
            tick = world.tick
            val man = world.soldier
            val over = world.status == Status.PLAYING && man.hp > .0 && man.raised == .0 &&
                man.guard == Guard.PEEKING && world.cover.any {
                    it.id == man.shelter?.cover && it.kind == CoverKind.SANDBAG_WALL
                }
            if (over) {
                // The first exposed sample starts the clock at zero elapsed time.
                val wait = minOf(dt, TICKS_PER_SECOND + 1 - held)
                held += wait
                travel = minOf(20, travel + dt - wait)
            } else {
                travel = maxOf(0, travel - dt)
                if (travel == 0) held = 0
            }
        }
        val u = travel / 20.0
        return u * u * (3 - 2 * u)
    }
}

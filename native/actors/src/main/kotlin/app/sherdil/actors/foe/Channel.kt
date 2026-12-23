package app.sherdil.actors.foe

import app.sherdil.actors.rig.mix

/** One number that a picture shows. It keeps its speed when it is sent somewhere else, so no change ever jumps. */
internal class Channel(at: Double) {
    private var before = at
    var now = at
        private set
    private var speed = 0.0

    fun at(fraction: Double) = mix(before, now, fraction)

    /** One tick of a way that ends at rest after so many. */
    fun toward(goal: Double, ticks: Int) {
        val s = 1.0 / ticks.coerceAtLeast(1)
        val way = goal - now
        // The cubic that leaves with today's speed and arrives without any.
        val next = if (ticks <= 1) goal else goal - way * (1 - s) * (1 - s) * (1 + 2 * s) + speed * (1 - s) * (1 - s)
        go(next)
    }

    /** One tick of following something that moves, at most so far. Within reach it is there at once. */
    fun follow(goal: Double, most: Double) = go(now + (goal - now).coerceIn(-most, most))

    fun jump(goal: Double) {
        go(goal)
        speed = 0.0
    }

    /** The place without a way to it, for a man nobody has seen before. */
    fun reset(goal: Double) {
        jump(goal)
        before = goal
    }

    private fun go(next: Double) {
        before = now
        speed = next - now
        now = next
    }
}

package app.sherdil.game.night

import app.sherdil.rules.*
import kotlin.math.abs
import kotlin.math.min

/** Route planning owns the destination. The mission host resolves close
 * physical contact after a guard moves and before sights and shots use it. */
internal fun Rules.withPatrolClearance(): Rules {
    val contact = PatrolClearance()
    return with(Stage.SENSES, contact::remember).with(Stage.AI, contact::resolve)
}

// Two body discs plus the forearms and equipment of the crouched patrol.
private const val SPACE = 2 * BODY_RADIUS + .28

private class PatrolClearance {
    private var sentries = arrayOfNulls<Foe>(0)
    private var starts = arrayOfNulls<Vec2>(0)
    private var count = 0

    // Reuse the per-attempt buffers. Never carry a position across ticks.
    fun remember(world: World) {
        val people = world.foes
        if (people.size > starts.size) {
            starts = arrayOfNulls(people.size)
            sentries = arrayOfNulls(people.size)
        }
        count = people.size
        for (i in people.indices) {
            val foe = people[i]
            sentries[i] = foe
            starts[i] = foe.pos
        }
    }

    fun resolve(world: World) {
        val player = world.soldier
        for (i in 0 until min(world.foes.size, count)) {
            val foe = world.foes[i]
            val from = starts[i] ?: continue
            if (foe !== sentries[i] || !foe.hostile || foe.pos == from ||
                abs(foe.raised - player.raised) >= 1.8) continue
            if (abs(foe.pos.x - player.pos.x) >= SPACE || abs(foe.pos.y - player.pos.y) >= SPACE) continue
            val gap = distance(from, player.pos)
            if (gap == .0 || distance(foe.pos, player.pos) >= min(SPACE, gap)) continue
            val radial = (from - player.pos) * (1 / gap)
            val step = foe.pos - from
            // Prefer the path with the least change in direction. A shoulder
            // against a wall can still pass on the other side.
            val side = if (radial.x * step.y < radial.y * step.x) -1.0 else 1.0
            val tangent = Vec2(-radial.y, radial.x) * (side * step.length)
            val end = around(world, from, tangent, gap) ?: around(world, from, tangent * -1.0, gap) ?: from
            foe.pos = end
            foe.velocity = (end - from) * TICKS_PER_SECOND.toDouble()
            for (e in world.events.indices.reversed()) {
                val sound = world.events[e]
                if (sound is Event.Step && sound.who == foe.id) {
                    if (end == from) world.events.removeAt(e)
                    else world.events[e] = sound.copy(at = end, surface = world.terrain.surface(end))
                }
            }
        }
    }

    private fun around(world: World, from: Vec2, delta: Vec2, gap: Double): Vec2? {
        val end = slide(world, from, delta).end
        val moved = distance(end, from)
        if (moved < .001 || moved > delta.length + 1e-8 ||
            distance(world.soldier.pos, end) + 1e-8 < min(gap, SPACE)) return null
        return end
    }
}

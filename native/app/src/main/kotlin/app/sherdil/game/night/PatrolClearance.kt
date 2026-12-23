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
        for (i in 0 until min(world.foes.size, count)) {
            val foe = world.foes[i]
            val from = starts[i] ?: continue
            if (foe !== sentries[i] || !foe.hostile || foe.pos == from) continue
            val centre = obstacle(world, i, from, foe.pos) ?: continue
            val radial = (from - centre) * (1 / distance(from, centre))
            val step = foe.pos - from
            // Prefer the path with the least change in direction. A shoulder
            // against a wall can still pass on the other side.
            val side = if (radial.x * step.y < radial.y * step.x) -1.0 else 1.0
            val tangent = Vec2(-radial.y, radial.x) * (side * step.length)
            val end = around(world, i, from, tangent) ?: around(world, i, from, tangent * -1.0) ?: from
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

    // Use the mission's stable roster order. Reserve each guard's start until
    // his turn, then his resolved position, including when trying a sidestep.
    private fun obstacle(world: World, index: Int, from: Vec2, to: Vec2): Vec2? {
        val floor = world.foes[index].raised
        val man = world.soldier
        if (abs(floor - man.raised) < 1.8 && approaching(from, to, man.pos)) return man.pos
        for (j in world.foes.indices) {
            if (j == index) continue
            val other = world.foes[j]
            if (other.hp <= .0 || abs(floor - other.raised) >= 1.8) continue
            val at = if (j > index && j < count && other === sentries[j]) starts[j] ?: continue else other.pos
            if (approaching(from, to, at)) return at
        }
        return null
    }

    private fun approaching(from: Vec2, to: Vec2, at: Vec2): Boolean {
        if (abs(to.x - at.x) >= SPACE || abs(to.y - at.y) >= SPACE) return false
        // A restored actor already within the margin must still be able to walk out.
        return distance(to, at) + 1e-8 < min(SPACE, distance(from, at))
    }

    private fun around(world: World, index: Int, from: Vec2, delta: Vec2): Vec2? {
        val end = slide(world, from, delta).end
        val moved = distance(end, from)
        if (moved < .001 || moved > delta.length + 1e-8 ||
            obstacle(world, index, from, end) != null) return null
        return end
    }
}

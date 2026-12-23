package app.sherdil.game.night

import app.sherdil.rules.*
import kotlin.math.abs
import kotlin.math.min

/** Route planning owns the destination. The mission host resolves close
 * physical contact after a guard moves and before sights and shots use it. */
internal fun Rules.withPatrolClearance(): Rules {
    val contact = PatrolClearance()
    return with(Stage.INPUT, contact::begin)
        .with(Stage.MOVE, contact::limitPlayer)
        .with(Stage.SENSES, contact::remember)
        .with(Stage.AI, contact::resolve)
}

// Two body discs plus the forearms and equipment of the crouched patrol.
private const val SPACE = 2 * BODY_RADIUS + .28

private class PatrolClearance {
    private var sentries = arrayOfNulls<Foe>(0)
    private var starts = arrayOfNulls<Vec2>(0)
    private var count = 0
    private var foot = Vec2(.0, .0)
    private var stride = .0

    fun begin(world: World) {
        foot = world.soldier.pos
        stride = world.soldier.stride
    }

    fun limitPlayer(world: World) {
        val man = world.soldier
        // Climbs and rolls have their own landing and occupancy checks.
        if (man.pos == foot || man.action is Action.Climb || man.action is Action.Roll) return
        var end = man.pos
        for (i in world.foes.indices) {
            val guard = world.foes[i]
            if (guard.hp <= .0 || abs(guard.raised - man.raised) >= 1.8 ||
                !approaching(foot, end, guard.pos)) continue
            // Remove only the inward part of the stick motion. Unlike a sentry,
            // the player should never take a sidestep he did not ask for.
            val gap = distance(foot, guard.pos)
            val out = (foot - guard.pos) * (1.0 / gap)
            val delta = end - foot
            val into = -(out.x * delta.x + out.y * delta.y)
            val trim = into - maxOf(.0, gap - SPACE)
            val candidate = slide(world, foot, delta + out * trim).end
            end = if (distance(foot, candidate) <= delta.length + 1e-8 &&
                obstacle(world, -1, foot, candidate) == null) candidate else foot
            break
        }
        if (end == man.pos) return
        val metres = distance(end, foot)
        world.events.removeAll { it is Event.Step && it.who == man.id }
        man.bumped = true
        man.pos = end
        man.velocity = (end - foot) * TICKS_PER_SECOND.toDouble()
        man.stride = stride
        if (metres < .001) man.gait = Gait.STILL
        if (man.gait == Gait.STILL) return
        man.stride += metres
        val length = Steps.length(man.stance, man.gait)
        if (man.stride >= length) {
            man.stride %= length
            val surface = world.terrain.surface(end)
            world.events += Event.Step(man.id, end, surface, stepRadius(man.stance, man.gait, surface), man.raised)
        }
    }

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
        val man = world.soldier
        val floor = if (index < 0) man.raised else world.foes[index].raised
        if (index >= 0 && abs(floor - man.raised) < 1.8 && approaching(from, to, man.pos)) return man.pos
        for (j in world.foes.indices) {
            if (j == index) continue
            val other = world.foes[j]
            if (other.hp <= .0 || abs(floor - other.raised) >= 1.8) continue
            val at = if (index >= 0 && j > index && j < count && other === sentries[j]) starts[j] ?: continue else other.pos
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

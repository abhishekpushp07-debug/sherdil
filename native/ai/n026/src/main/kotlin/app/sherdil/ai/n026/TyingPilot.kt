package app.sherdil.ai.n026

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.rules.Input
import app.sherdil.rules.Pilot
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import app.sherdil.rules.minus
import app.sherdil.rules.times

/** A prisoner farther away than this is not worth the walk. */
private const val ERRAND = 20.0

/** A corner this near is behind him already. */
private const val AT_CORNER = 0.2

/** A prisoner the pilot has set out for, and where he last saw him. */
private data class Sighting(val who: Long, val at: Vec2)

/**
 * Walks to every prisoner he sees nearby and ties him, while no enemy is in sight. Otherwise the other pilot plays. When a wall hides
 * the one he set out for, he walks on to where he last saw him, and gives him up if he is not there. A new run finds him without a memory.
 */
fun tyingPilot(base: Pilot): Pilot {
    var goal: Sighting? = null
    var last = 0L
    return { world ->
        if (world.tick < last || goal?.let { Tied(it.who) in world.events } == true) goal = null
        last = world.tick
        val seen = world.visible.mapNotNull(world::foe)
        when {
            seen.any { it.hostile } -> null
            inReach(world) != null -> Input(tie = true)
            else -> {
                val here = world.soldier.pos
                val prisoners = seen.filter { it.surrendered && it.hp > 0.0 }.map { Sighting(it.id, it.pos) }
                val near = prisoners.filter { distance(it.at, here) <= ERRAND }.sortedBy { distance(it.at, here) }
                val own = goal?.let { old -> if (seen.any { it.id == old.who }) prisoners.find { it.who == old.who } else old }
                val way = (listOfNotNull(own) + near).firstNotNullOfOrNull { man -> nextCorner(world, here, man.at)?.let { man to it } }
                goal = way?.first
                way?.let { (_, corner) ->
                    val step = (corner - here) * (1 / distance(corner, here))
                    Input(mx = step.x, my = step.y, tie = true)
                }
            }
        } ?: base(world).copy(tie = false)
    }
}

/** The next point to walk straight to, or null when no path leads there. */
private fun nextCorner(world: World, from: Vec2, to: Vec2) =
    findPath(gridOf(world), from, to)?.points?.find { distance(it, from) > AT_CORNER }

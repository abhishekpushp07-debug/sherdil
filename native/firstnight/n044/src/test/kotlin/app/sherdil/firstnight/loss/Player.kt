package app.sherdil.firstnight.loss

import app.sherdil.ai.fight.Path
import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.n027.withDirector
import app.sherdil.firstnight.ARMOURY
import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.SpotState
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.times

/** Every enemy rule there is: senses, minds, the fight, pressure, squads and the director. Morale is not joined to them yet. */
internal val enemies = Rules.BASE.withDirector()

/** A player with a finger on the stick and nothing else: he changes the world only through his input. */
internal class Player {
    private var path: Path? = null
    private var goal: Vec2? = null
    private var leg = 1

    fun walk(world: World, to: Vec2): Input {
        val at = world.soldier.pos
        if (goal != to) {
            goal = to
            path = findPath(gridOf(world), at, to)
            leg = 1
        }
        val points = path?.points ?: return Input()
        while (leg < points.size - 1 && distance(at, points[leg]) < 0.3) leg++
        val way = points[leg] - at
        return if (way.length < 0.15) Input() else (way * (1 / way.length)).let { Input(mx = it.x, my = it.y) }
    }

    /** Goes for the nearest armed man. */
    fun hunt(world: World): Input {
        val near = world.foes.filter { it.hostile }.minByOrNull { distance(it.pos, world.soldier.pos) } ?: return Input()
        // A man who moves would ask for a new way on every tick.
        return walk(world, goal?.takeIf { distance(it, near.pos) < 3.0 } ?: near.pos)
    }

    /** Walks there, then holds the button until the thing is done. */
    private fun use(world: World, at: Vec2, what: Long): Input {
        val way = walk(world, at)
        return if (way == Input()) Input(take = what) else way
    }

    /** What the step he is in asks of him. */
    fun work(world: World): Input {
        val night = Night.of(world)
        return when (night.step?.id) {
            "chowki7_reach" -> walk(world, ARMOURY)
            "chowki7_plant", "chowki7_defend" -> {
                val lying = world.items.filter { it.id == 303L || it.id == 304L }.minByOrNull { it.id }
                val open = night.plant.spots.indices.firstOrNull { night.spots[it] == SpotState.EMPTY }
                when {
                    lying != null -> use(world, lying.pos, lying.id)
                    open != null -> use(world, night.plant.spots[open].at, night.plant.spots[open].id)
                    else -> walk(world, ARMOURY)
                }
            }
            "chowki7_collect" -> night.radioAt?.let { at ->
                // A press and a release, in turn.
                use(world, at, ChowkiId.RADIO).takeIf { it.take == null || world.tick % 2 == 0L }
            } ?: Input()
            else -> use(world, night.mark.at, ChowkiId.FIRE)
        }
    }
}

package app.sherdil.firstnight

import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance

/** A guard stood still here from the first to the last of these ticks. */
class Pause(val at: Vec2, val from: Long, val to: Long) {
    val ticks get() = to - from + 1
}

/** The real guards on the real map, watched by a silent man who never moves. */
class Guards(mission: Mission, lookout: Vec2, private val stance: Stance) {
    private val attempt = Attempt(mission, NIGHT_RULES, seed = 1)
    val world: World get() = attempt.world
    private val stops = mutableMapOf<Long, MutableList<Pause>>()
    private val standing = mutableMapOf<Long, Pause>()

    /** On how many ticks he saw exactly these guards. */
    val seen = mutableMapOf<List<Long>, Int>()

    init {
        world.soldier.pos = lookout
        world.soldier.stance = stance
    }

    fun beat(guard: Long) = (checkNotNull(world.foe(guard)).routine as Routine.Patrol).points

    /** Two rounds are four walks. The first pause may have begun before the night, so it does not count. */
    fun pauses(guard: Long) = stops[guard].orEmpty().drop(1).take(4)
    val twoRounds get() = world.foes.all { pauses(it.id).size == 4 }

    fun step() {
        val before = world.foes.associate { it.id to it.pos }
        val tick = world.tick
        attempt.step(Input(holdFire = true, stance = stance))
        seen.merge(world.visible.toList(), 1, Int::plus)
        for (guard in world.foes) {
            check(Senses.of(world)[guard].aware == 0.0) { "Guard ${guard.id} noticed him on tick $tick" }
            if (guard.pos == before[guard.id]) standing[guard.id] = Pause(guard.pos, standing[guard.id]?.from ?: tick, tick)
            else standing.remove(guard.id)?.let { stops.getOrPut(guard.id) { mutableListOf() } += it }
        }
    }

    /** The end of his beat where he paused. */
    fun end(guard: Long, pause: Pause) = beat(guard).indexOfFirst { distance(it, pause.at) <= 0.5 }
}

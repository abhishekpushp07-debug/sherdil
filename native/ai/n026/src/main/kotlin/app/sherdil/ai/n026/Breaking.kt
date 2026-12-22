package app.sherdil.ai.n026

import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.hostile
import app.sherdil.rules.minus
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs

/** Ways out along the edge keep a man's own width from it. */
private const val EDGE = 0.35

/** This close to the way out he is through it. */
private const val AT_EXIT = 1.0

/** A man on the run, with his ways out in the order he prefers them. */
internal class Flight(private val ways: List<Vec2>, private var way: Int = 0, private var nextTry: Long = 0) {
    val to get() = ways[way]

    fun waits(tick: Long) = tick < nextTry

    /** No path leads there. A search is dear, so he looks for the next way only a second later. */
    fun turnBack(tick: Long) {
        way = (way + 1) % ways.size
        nextTry = tick + TICKS_PER_SECOND
    }

    fun copy() = Flight(ways, way, nextTry)

    fun digest(into: Digest) = with(into) {
        addAll(ways) { add(it) }
        add(way)
        add(nextTry)
    }
}

/** Away from the soldier the nearest comes first. The rest follow, the widest of him first. */
private fun waysOut(world: World, below: Below, foe: Foe): List<Vec2> {
    val (w, h) = world.size
    val x = foe.pos.x.coerceIn(EDGE, w - EDGE)
    val y = foe.pos.y.coerceIn(EDGE, h - EDGE)
    val exits = below.exits(world).ifEmpty { listOf(Vec2(x, EDGE), Vec2(w - EDGE, y), Vec2(x, h - EDGE), Vec2(EDGE, y)) }
    val soldier = headingOf(world.soldier.pos - foe.pos)
    fun angle(exit: Vec2) = abs(turn(soldier, headingOf(exit - foe.pos)))
    val (away, towards) = exits.partition { angle(it) >= PI / 2 - ROUNDING }
    return away.sortedBy { distance(foe.pos, it) } + towards.sortedByDescending(::angle)
}

internal fun Morale.flee(world: World, below: Below, foe: Foe) {
    below.stopFighting(world, foe)
    foe.aiming = false
    fleeing[foe.id] = Flight(waysOut(world, below, foe))
}

/** The weaker half of those who still fight loses heart. */
internal fun Morale.shake(world: World, below: Below, fighters: List<Foe>) =
    fighters.sortedWith(compareBy({ it.hp }, { it.id })).take(fighters.size / 2).forEach { flee(world, below, it) }

internal fun Morale.runAway(world: World, below: Below) {
    val runners = fleeing.iterator()
    for ((man, flight) in runners) {
        val foe = world.foe(man)?.takeIf { it.hostile }
        if (foe == null) {
            runners.remove()
            continue
        }
        if (!flight.waits(world.tick) && !below.run(world, foe, flight.to)) flight.turnBack(world.tick)
        if (distance(foe.pos, flight.to) > AT_EXIT) continue
        runners.remove()
        leave(world, foe)
        world.events += Escaped(man)
        // He lives, so his squad feels half a loss.
        charge(world, man, share = 0.5)
    }
}

/** He is no longer part of the fight, and nobody can look for him. */
internal fun leave(world: World, foe: Foe) {
    world.foes -= foe
    world.visible -= foe.id
    lookAway(world, foe)
}

/** The soldier stops aiming at him at once. */
internal fun lookAway(world: World, foe: Foe) {
    val aim = world.soldier.aim
    if (aim.target == foe.id) {
        aim.target = null
        aim.unsettle()
    }
    if (aim.tapped == foe.id) aim.tapped = null
}

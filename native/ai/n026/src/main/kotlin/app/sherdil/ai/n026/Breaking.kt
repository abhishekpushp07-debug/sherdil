package app.sherdil.ai.n026

import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Posture
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.headingOf
import app.sherdil.rules.hostile
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.minus
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs

/** Ways out along the edge keep a man's own width from it. */
private const val EDGE = 0.35

/** This close to a way out or a shelter, a man is there. */
internal const val ARRIVED = 1.0

/** A man gives up only to a soldier who is this near. */
private const val CORNERED = 20.0

/** The soldier watches a prisoner from this near. Left alone this long, a man finds his courage again. */
private const val WATCHED = 15.0
private const val ALONE_TICKS = 40 * TICKS_PER_SECOND

private val STILL = Vec2(0.0, 0.0)

/** When he raised his hands, the gun he dropped, and for how many ticks nobody has watched him. */
internal data class Prisoner(val since: Long, val dropped: Long?, val alone: Int = 0)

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

/** One he already stands in comes first, then the nearest away from the soldier. The rest follow, the widest of him first. */
private fun waysOut(world: World, below: Below, foe: Foe): List<Vec2> {
    val (w, h) = world.size
    val x = foe.pos.x.coerceIn(EDGE, w - EDGE)
    val y = foe.pos.y.coerceIn(EDGE, h - EDGE)
    val exits = below.exits(world).ifEmpty { listOf(Vec2(x, EDGE), Vec2(w - EDGE, y), Vec2(x, h - EDGE), Vec2(EDGE, y)) }
    val soldier = headingOf(world.soldier.pos - foe.pos)
    fun angle(exit: Vec2) = abs(turn(soldier, headingOf(exit - foe.pos)))
    val (away, towards) = exits.partition { distance(foe.pos, it) <= ARRIVED || angle(it) >= PI / 2 - ROUNDING }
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

/** Nobody is left standing: whoever is cornered gives up, runner or not, and the rest run. */
internal fun Morale.scatter(world: World, below: Below, men: List<Foe>) {
    for (foe in men) {
        if (cornered(world, foe)) giveUp(world, below, foe)
        else if (foe.id !in fleeing) flee(world, below, foe)
    }
}

/** Near and in the open, he and the soldier look at each other. A Bhaari never gives up. */
private fun cornered(world: World, foe: Foe): Boolean {
    val soldier = world.soldier
    return foe.kind != FoeKind.BHAARI && foe.posture == Posture.OPEN && distance(foe.pos, soldier.pos) <= CORNERED &&
        lineOfSight(world, foe.pos, foe.eyes, soldier.pos, soldier.eyes) && lineOfSight(world, soldier.pos, soldier.eyes, foe.pos, foe.eyes)
}

private fun Morale.giveUp(world: World, below: Below, foe: Foe) {
    fleeing -= foe.id
    foe.surrendered = true
    foe.aiming = false
    foe.velocity = STILL
    below.stopFighting(world, foe)
    val dropped = below.disarm(world, foe)?.let { world.addItem(it.weapon.id, foe.pos, gun = it) }
    prisoners[foe.id] = Prisoner(world.tick, dropped)
    lookAway(world, foe)
    world.events += Surrendered(foe.id)
    charge(world, foe)
}

/** A prisoner nobody watches takes his own gun back, if it still lies there. */
internal fun Morale.watch(world: World, below: Below) {
    val soldier = world.soldier
    for ((man, prisoner) in prisoners.toList()) {
        val foe = world.foe(man)?.takeIf { it.surrendered && it.hp > 0.0 } ?: continue
        if (prisoner.dropped == null || prisoner.since == world.tick) continue
        val watched = distance(soldier.pos, foe.pos) <= WATCHED && lineOfSight(world, soldier.pos, soldier.eyes, foe.pos, foe.eyes)
        val alone = if (watched) 0 else prisoner.alone + 1
        prisoners[man] = prisoner.copy(alone = alone)
        if (alone < ALONE_TICKS) continue
        val item = world.items.find { it.id == prisoner.dropped } ?: continue
        prisoners -= man
        world.items -= item
        foe.surrendered = false
        below.rejoin(world, foe, item.gun!!)
        world.events += TookUpArms(man)
    }
}

internal fun Morale.runAway(world: World, below: Below) {
    for ((man, flight) in fleeing.toList()) {
        val foe = world.foe(man)?.takeIf { it.hostile }
        if (foe == null) {
            fleeing -= man
            continue
        }
        if (isBroken(man) && cornered(world, foe)) {
            giveUp(world, below, foe)
            continue
        }
        if (flight.waits(world.tick)) continue
        if (below.run(world, foe, flight.to)) {
            foe.posture = Posture.OPEN
            // Only a man who could walk there is out, not one who stands on the wrong side of a wall.
            if (distance(foe.pos, flight.to) <= ARRIVED) escape(world, foe)
        } else if (cornered(world, foe)) giveUp(world, below, foe)
        else {
            foe.velocity = STILL
            flight.turnBack(world.tick)
        }
    }
}

private fun Morale.escape(world: World, foe: Foe) {
    fleeing -= foe.id
    leave(world, foe)
    world.events += Escaped(foe.id)
    charge(world, foe)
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

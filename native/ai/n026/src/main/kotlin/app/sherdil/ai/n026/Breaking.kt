package app.sherdil.ai.n026

import app.sherdil.ai.minds.Pose
import app.sherdil.ai.minds.Walk
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.minds.walkTo
import app.sherdil.ai.squads.Squads
import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Posture
import app.sherdil.rules.Stance
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.crossing
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.headingOf
import app.sherdil.rules.hostile
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.minus
import app.sherdil.rules.turn
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter
import kotlin.math.PI
import kotlin.math.abs

/** Ways out along the edge keep a man's own width from it. */
private const val EDGE = 0.35

/** This close to a way out or a shelter, a man is there. */
internal const val ARRIVED = 1.0

/** A man gives up only to a soldier who is this near. */
internal const val CORNERED = 20.0

/** The soldier watches a prisoner from this near. Left alone this long, a man finds his courage again. */
internal const val WATCHED = 15.0
private const val ALONE_TICKS = 40 * TICKS_PER_SECOND

private val STILL = Vec2(0.0, 0.0)

/** When he raised his hands, the gun he dropped, and for how many ticks nobody has watched him. */
internal data class Prisoner(val since: Long, val dropped: Long, val alone: Int = 0)

/** A man on the run, with his ways out in the order he prefers them. */
internal class Flight(private val ways: List<Vec2>, private var way: Int = 0, private var nextTry: Long = 0) {
    constructor(from: SaveReader) : this(from.list { point() }, from.int(), from.long())

    val to get() = ways[way]

    fun waits(tick: Long) = tick < nextTry

    /** No path leads there. A search is dear, so he looks for the next way only a second later. */
    fun turnBack(tick: Long) {
        way = (way + 1) % ways.size
        nextTry = tick + TICKS_PER_SECOND
    }

    fun copy() = Flight(ways, way, nextTry)

    fun write(to: SaveWriter) = with(to) {
        list(ways) { point(it) }
        int(way)
        long(nextTry)
    }

    fun digest(into: Digest) = with(into) {
        addAll(ways) { add(it) }
        add(way)
        add(nextTry)
    }
}

/** One he already stands in comes first, then the nearest away from the soldier. The rest follow, the widest of him first. */
private fun waysOut(world: World, foe: Foe): List<Vec2> {
    val (w, h) = world.size
    val x = foe.pos.x.coerceIn(EDGE, w - EDGE)
    val y = foe.pos.y.coerceIn(EDGE, h - EDGE)
    val exits = Squads.of(world).entries.map { it.pos }.ifEmpty { listOf(Vec2(x, EDGE), Vec2(w - EDGE, y), Vec2(x, h - EDGE), Vec2(EDGE, y)) }
    val soldier = headingOf(world.soldier.pos - foe.pos)
    fun angle(exit: Vec2) = abs(turn(soldier, headingOf(exit - foe.pos)))
    val (away, towards) = exits.partition { distance(foe.pos, it) <= ARRIVED || angle(it) >= PI / 2 - ROUNDING }
    return away.sortedBy { distance(foe.pos, it) } + towards.sortedByDescending(::angle)
}

internal fun Morale.flee(world: World, foe: Foe) {
    standDown(world, foe, Pose.WALK)
    fleeing[foe.id] = Flight(waysOut(world, foe))
}

/** The weaker half of those who still fight loses heart. */
internal fun Morale.shake(world: World, fighters: List<Foe>) =
    fighters.sortedWith(compareBy({ it.hp }, { it.id })).take(fighters.size / 2).forEach { flee(world, it) }

/** Nobody is left standing: whoever is cornered gives up, runner or not, and the rest run. */
internal fun Morale.scatter(world: World, men: List<Foe>) {
    for (foe in men) {
        if (cornered(world, foe)) giveUp(world, foe)
        else if (foe.id !in fleeing) flee(world, foe)
    }
}

/** Near and in the open, he and the soldier look at each other. A Bhaari never gives up. */
private fun cornered(world: World, foe: Foe): Boolean {
    val soldier = world.soldier
    return foe.kind != FoeKind.BHAARI && foe.posture == Posture.OPEN && distance(foe.pos, soldier.pos) <= CORNERED &&
        lineOfSight(world, foe.pos, foe.eyes, soldier.pos, soldier.eyes) && lineOfSight(world, soldier.pos, soldier.eyes, foe.pos, foe.eyes)
}

/** From now on his mind leaves him alone, until he takes up arms again. */
private fun standDown(world: World, foe: Foe, pose: Pose) {
    val mind = mindOf(world, foe)
    mind.out = true
    mind.pose = pose
    foe.stance = Stance.STAND
    foe.aiming = false
}

/**
 * N023 keeps every man's own gun to itself. Until it hands it over, he drops a full one of his kind, and taking it back
 * makes him dangerous again whatever is left in it.
 */
private fun dropGun(world: World, foe: Foe) = world.addItem(foe.kind.weapon.id, foe.pos, gun = world.newGun(foe.kind.weapon))

/** One tick towards a way out. False when he cannot get there. N023's followPath belongs here once N023 keeps the way of a man who is out of the fight. */
private fun run(world: World, foe: Foe, to: Vec2) = walkTo(world, foe, to, foe.kind.speed) != Walk.STUCK

private fun isOut(world: World, foe: Foe, way: Vec2) =
    distance(foe.pos, way) <= ARRIVED && world.cover.none { crossing(foe.pos, way, it.shape) != null }

private fun Morale.giveUp(world: World, foe: Foe) {
    fleeing -= foe.id
    foe.surrendered = true
    foe.velocity = STILL
    standDown(world, foe, Pose.STAND)
    prisoners[foe.id] = Prisoner(world.tick, dropGun(world, foe))
    lookAway(world, foe)
    world.events += Surrendered(foe.id)
    charge(world, foe)
}

/** A prisoner nobody watches takes his own gun back, if it still lies there. */
internal fun Morale.watch(world: World) {
    val soldier = world.soldier
    for ((man, prisoner) in prisoners.toList()) {
        val foe = world.foe(man)?.takeIf { it.surrendered && it.hp > 0.0 } ?: continue
        if (prisoner.since == world.tick) continue
        val watched = distance(soldier.pos, foe.pos) <= WATCHED && lineOfSight(world, soldier.pos, soldier.eyes, foe.pos, foe.eyes)
        val alone = if (watched) 0 else prisoner.alone + 1
        prisoners[man] = prisoner.copy(alone = alone)
        if (alone < ALONE_TICKS) continue
        val item = world.items.find { it.id == prisoner.dropped } ?: continue
        prisoners -= man
        world.items -= item
        foe.surrendered = false
        mindOf(world, foe).out = false
        world.events += TookUpArms(man)
    }
}

internal fun Morale.runAway(world: World) {
    for ((man, flight) in fleeing.toList()) {
        val foe = world.foe(man)?.takeIf { it.hostile }
        if (foe == null) {
            fleeing -= man
            continue
        }
        if (isBroken(man) && cornered(world, foe)) {
            giveUp(world, foe)
            continue
        }
        if (flight.waits(world.tick)) continue
        if (run(world, foe, flight.to)) {
            foe.posture = Posture.OPEN
            // Only a man who could walk there is out, not one who stands on the wrong side of a wall.
            if (isOut(world, foe, flight.to)) escape(world, foe)
        } else if (cornered(world, foe)) giveUp(world, foe)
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

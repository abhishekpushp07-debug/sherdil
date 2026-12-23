package app.sherdil.ai.n026

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.followPath
import app.sherdil.ai.fight.giveGun
import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.fight.takeGun
import app.sherdil.ai.minds.Pose
import app.sherdil.ai.minds.Walk
import app.sherdil.ai.minds.face
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Senses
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
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.hostile
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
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
internal data class Prisoner(val since: Long, val dropped: Long?, val alone: Int = 0)

/** A man on the run, with his ways out in the order he prefers them, and the place where he will stand at the way he takes. */
internal class Flight(
    private val ways: List<Vec2>, private var way: Int = 0, var nextTry: Long = 0, var place: Vec2? = null,
    /** His mission wants him gone, so his squad does not take it for a loss. */
    val calledOff: Boolean = false,
) {
    constructor(from: SaveReader) : this(from.list { point() }, from.int(), from.long(), from.optional { point() }, from.flag())

    val to get() = ways[way]

    fun waits(tick: Long) = tick < nextTry

    /** No path leads there. A search is dear, so he looks for the next way only a second later. */
    fun turnBack(tick: Long) {
        way = (way + 1) % ways.size
        nextTry = tick + TICKS_PER_SECOND
        place = null
    }

    fun copy() = Flight(ways, way, nextTry, place, calledOff)

    fun write(to: SaveWriter) = with(to) {
        list(ways) { point(it) }
        int(way)
        long(nextTry)
        optional(place) { point(it) }
        flag(calledOff)
    }

    fun digest(into: Digest) = with(into) {
        addAll(ways) { add(it) }
        add(way)
        add(nextTry)
        addOptional(place) { add(it) }
        add(calledOff)
    }
}

/**
 * One he already stands in comes first, then the nearest away from where he believes the soldier is. The rest follow, the widest
 * of that place first. If he knows of nobody, the nearest is best.
 */
private fun waysOut(world: World, foe: Foe): List<Vec2> {
    val (w, h) = world.size
    val (x, y) = inside(world, foe.pos)
    val exits = Squads.of(world).entries.map { it.pos }.ifEmpty { listOf(Vec2(x, EDGE), Vec2(w - EDGE, y), Vec2(x, h - EDGE), Vec2(EDGE, y)) }
    val danger = Senses.of(world)[foe].clue ?: return exits.sortedBy { distance(foe.pos, it) }
    val soldier = headingOf(danger - foe.pos)
    fun angle(exit: Vec2) = abs(turn(soldier, headingOf(exit - foe.pos)))
    val (away, towards) = exits.partition { distance(foe.pos, it) <= ARRIVED || angle(it) >= PI / 2 - ROUNDING }
    return away.sortedBy { distance(foe.pos, it) } + towards.sortedByDescending(::angle)
}

/** calledOff is the way out his mission named, and he tries it before his own. */
internal fun Morale.flee(world: World, foe: Foe, calledOff: Vec2? = null) {
    standDown(world, foe, Pose.WALK)
    foe.leaving = true
    fleeing[foe.id] = Flight(listOfNotNull(calledOff) + waysOut(world, foe), calledOff = calledOff != null)
}

/**
 * His mission calls him off: he runs for this way out first, then for the others. When he leaves, it costs his squad no morale.
 * If he falls or gives up before that, it costs what it always does. Nothing changes for a man who is dead or tied, has given up
 * or runs already. A mission may call it between two ticks and in any stage. Called in the AI stage or later, he starts in the next tick.
 */
fun breakOff(world: World, foe: Foe, way: Vec2) {
    // The caller may have kept him from before a copy or a load.
    val man = world.foe(foe.id) ?: return
    if (man.hostile && !man.leaving) Morale.of(world).flee(world, man, way)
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

/** Near and in the open, he sees the soldier now and the soldier can see him. A Bhaari never gives up. */
private fun cornered(world: World, foe: Foe): Boolean {
    val soldier = world.soldier
    return foe.kind != FoeKind.BHAARI && foe.posture == Posture.OPEN && distance(foe.pos, soldier.pos) <= CORNERED &&
        Senses.of(world)[foe].seesNow && lineOfSight(world, soldier, foe)
}

/** From now on his mind leaves him alone, until he takes up arms again. */
private fun standDown(world: World, foe: Foe, pose: Pose) {
    val mind = mindOf(world, foe)
    mind.out = true
    mind.pose = pose
    foe.stance = Stance.STAND
    foe.aiming = false
}

/** He lays down his own gun as he left it. Null when he had none. */
private fun dropGun(world: World, foe: Foe) = takeGun(world, foe)?.let { own ->
    // Some guns never fall into other hands. Then he leaves the one of his kind, with the rounds he had, as far as they fit.
    val kind = foe.kind.drops
    val gun = if (own.weapon == kind) own else world.newGun(kind, rounds = minOf(own.rounds, kind.magazine))
    world.addItem(gun.weapon.id, foe.pos, gun = gun, raised = foe.raised)
}

/**
 * The way from here to a place where a man can stand to be there, or null when there is none. A body may not fit at the very place,
 * on the edge or in a narrow opening, so he takes the place around it that is nearest to him and that he can walk to. The goal must
 * lie in an opening or in front of a wall: nobody ever reaches one inside a wall or exactly on its face.
 */
internal fun wayTo(world: World, goal: Vec2, from: Vec2): List<Vec2>? {
    if (isThere(world, from, goal)) return listOf(from)
    val grid = gridOf(world)
    val near = inside(world, goal)
    val around = AROUND.flatMap { metres -> (0 until 16).map { near + forward(it * PI / 8) * metres } }
    // A place he cannot walk to costs no search, because the grid knows that at once.
    return (listOf(near) + around.sortedBy { distance(from, it) })
        .firstNotNullOfOrNull { at -> if (grid.clear(at, at) && isThere(world, at, goal)) findPath(grid, from, at)?.points else null }
}

/** Rings around a place, all of them near enough to be there. */
private val AROUND = listOf(0.25, 0.5, 0.75, 0.95)

private fun inside(world: World, at: Vec2) = Vec2(at.x.coerceIn(EDGE, world.size.w - EDGE), at.y.coerceIn(EDGE, world.size.h - EDGE))

/** Near enough, and not on the other side of a wall. */
internal fun isThere(world: World, at: Vec2, goal: Vec2) =
    distance(at, goal) <= ARRIVED && world.cover.none { crossing(at, goal, it.shape) != null }

private fun Morale.giveUp(world: World, foe: Foe) {
    fleeing -= foe.id
    foe.surrendered = true
    foe.leaving = false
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
        val watched = distance(soldier.pos, foe.pos) <= WATCHED && lineOfSight(world, soldier, foe)
        val alone = if (watched) 0 else prisoner.alone + 1
        prisoners[man] = prisoner.copy(alone = alone)
        if (alone < ALONE_TICKS) continue
        val item = world.items.find { it.id == prisoner.dropped } ?: continue
        giveGun(world, foe, checkNotNull(item.gun))
        prisoners -= man
        world.items -= item
        foe.surrendered = false
        mindOf(world, foe).out = false
        world.events += TookUpArms(man)
    }
}

/** A search is dear, so in one tick only the first who needs a place to run to looks for one. */
internal fun Morale.runAway(world: World) {
    val seeker = fleeing.entries.filter { (_, flight) -> flight.place == null && !flight.waits(world.tick) }.minByOrNull { (_, flight) -> flight.nextTry }?.key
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
        if (flight.waits(world.tick)) {
            turnToDanger(world, foe)
            continue
        }
        if (flight.place == null) {
            if (man != seeker) {
                foe.velocity = STILL
                continue
            }
            flight.place = wayTo(world, flight.to, from = foe.pos)?.last()
        }
        val place = flight.place
        if (place != null && (followPath(world, foe, place, foe.kind.speed) == Walk.WALKING || isThere(world, foe.pos, flight.to))) {
            foe.posture = Posture.OPEN
            // Only a man who could walk there is out, not one who stands on the wrong side of a wall.
            if (isThere(world, foe.pos, flight.to)) escape(world, foe, flight)
        } else if (cornered(world, foe)) giveUp(world, foe)
        else {
            foe.velocity = STILL
            flight.turnBack(world.tick)
        }
    }
}

/** With no way out he looks where he believes the soldier is, so he can see him and give up. */
private fun turnToDanger(world: World, foe: Foe) {
    val danger = Senses.of(world)[foe].clue ?: return
    if (danger != foe.pos) face(world, foe, headingOf(danger - foe.pos))
}

private fun Morale.escape(world: World, foe: Foe, flight: Flight) {
    fleeing -= foe.id
    leave(world, foe)
    world.events += Escaped(foe.id)
    if (!flight.calledOff) charge(world, foe)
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

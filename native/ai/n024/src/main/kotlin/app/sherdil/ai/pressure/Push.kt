package app.sherdil.ai.pressure

import app.sherdil.ai.fight.Spot
import app.sherdil.ai.fight.coverScore
import app.sherdil.ai.fight.coverSpots
import app.sherdil.ai.fight.fighterOf
import app.sherdil.ai.fight.followPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.minds.Walk
import app.sherdil.rules.Foe
import app.sherdil.rules.SquadRole
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.row
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs

private const val PUSH_METRES = 8.0
private const val APART = 40 * PI / 180

/** So far from him are the open places, and so many are tried round him. */
private const val OPEN_METRES = 7.0
private const val DIRECTIONS = 36

/** Stands for the cover of an open place. No piece has this id, so the fight looks for real cover once he is there. */
private const val NO_COVER = -1L

/** The places from which two men close in on a remembered place, one from each man's own spots, best first. Null when both would come from one side. */
internal fun pushSpots(known: Vec2, first: List<Spot>, second: List<Spot>): Pair<Spot, Spot>? {
    fun close(spots: List<Spot>) = spots.filter { distance(it.at, known) <= PUSH_METRES }
    fun bearing(spot: Spot) = headingOf(spot.at - known)
    for (one in close(first)) for (other in close(second)) {
        if (abs(turn(bearing(one), bearing(other))) >= APART) return one to other
    }
    return null
}

/** The two nearest men of the line who know where he is set off, once for each time he ducks. Nobody runs towards a live grenade. */
internal fun push(world: World, spell: Spell) {
    val pressure = Pressure.of(world)
    if (spell.pushed || pressure.live.isNotEmpty()) return
    val men = world.foes.filter { it.kind.squad == SquadRole.LINE && !fighterOf(world, it).holds && ducksAt(world, it, spell) != null }
        .sortedWith(compareBy({ distance(it.pos, spell.at) }, { it.id }))
    if (men.size < 2) return
    pressure.spell = spell.copy(pushed = true)
    val (one, other) = men
    val known = checkNotNull(ducksAt(world, one, spell))
    val spots = pushSpots(known, places(world, one, known), places(world, other, known)) ?: return
    pressure.pushes[one.id] = spots.first
    pressure.pushes[other.id] = spots.second
}

/** Where this man could go: cover before open ground, and what is near him before what is far. */
private fun places(world: World, foe: Foe, known: Vec2) =
    closeSpots(world, foe, known).sortedBy { distance(it.at, foe.pos) } + openSpots(world, known).sortedBy { distance(it.at, foe.pos) }

/** Open ground round a place from which a man who stands sees one who ducks there. */
private fun openSpots(world: World, known: Vec2): List<Spot> {
    val grid = gridOf(world)
    return (0 until DIRECTIONS).map { known + forward(it * 2 * PI / DIRECTIONS) * OPEN_METRES }
        .filter { grid.clear(it, it) && lineOfSight(world, it, Stance.STAND.row.eyes, known, Stance.CROUCH.row.eyes) }
        .map { Spot(NO_COVER, it, it) }
}

/** Good cover round a place. The search looks only round the man himself, so it gets one who stands there. */
private fun closeSpots(world: World, foe: Foe, known: Vec2): List<Spot> {
    val there = foe.copy().also { it.pos = known }
    return coverSpots(world, there, known).filter { distance(it.at, known) <= PUSH_METRES && coverScore(world, there, known, it) > Double.NEGATIVE_INFINITY }
}

/** Whoever pushes runs to his place without a shot, and fights from there. He stops when he knows that the soldier is somewhere else. */
internal fun closeIn(world: World) {
    val pushes = Pressure.of(world).pushes
    for ((who, spot) in pushes.toList()) {
        val foe = world.foe(who)?.takeIf { foe -> quarry(world, foe)?.let { distance(it, spot.at) <= PUSH_METRES + SAME_PLACE } == true }
        if (foe == null) {
            pushes -= who
            continue
        }
        keep(world, foe)
        val walk = followPath(world, foe, spot.at, foe.kind.speed)
        if (walk == Walk.WALKING) continue
        pushes -= who
        if (walk == Walk.ARRIVED) fighterOf(world, foe).spot = spot
    }
}

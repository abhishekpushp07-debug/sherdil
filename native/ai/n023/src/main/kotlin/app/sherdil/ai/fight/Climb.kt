package app.sherdil.ai.fight

import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Deck
import app.sherdil.rules.Foe
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.distance
import app.sherdil.rules.floorAt
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.stepTo
import app.sherdil.rules.times
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max

/*
 * Ways over floors and stairs. On the ground everything solid is closed like a wall, and the grid knows that. Above the
 * ground there is little room and there are few corners, so there one short search from corner to corner gives the way at once.
 */

/** World.stepTo wants no longer steps than this. */
private const val PIECE = 0.1

/** A hair farther from a corner than a body needs. */
private const val PAST_CORNER = BODY_RADIUS + 0.01

/** So many steps cost the budget as much as one node of a search. */
private const val STEPS_PER_NODE = 4

private const val EDGE = 1e-9

/** Where a man goes first on his way, how high that is, and whether this part leads over floors and stairs. */
internal class Leg(val to: Vec2, val raised: Double, val climbs: Boolean)

private class Footing(val at: Vec2, val raised: Double)

/** What lies no higher than one tread belongs to the ground. */
private fun tread(world: World) = world.decks.maxOfOrNull { (it as? Deck.Stair)?.step ?: 0.0 } ?: 0.0

private fun Deck.top() = when (this) { is Deck.Floor -> height; is Deck.Stair -> head }

/** The middle in front of the lowest step and behind the highest one, with room for a body. */
private fun Deck.Stair.below() = footAt + (footAt - headAt) * (BODY_RADIUS / length)
private fun Deck.Stair.above() = headAt + (headAt - footAt) * (BODY_RADIUS / length)

private fun Deck.reaches(at: Vec2, room: Double) =
    at.x >= box.x - room && at.x <= box.x + box.w + room && at.y >= box.y - room && at.y <= box.y + box.h + room

/** What closes the ground. An id below zero sets it apart from cover. */
internal fun masonry(world: World): List<Piece> = world.decks.mapIndexedNotNull { index, deck ->
    Piece(-1L - index, deck.box).takeIf { deck.solid && deck.top() > tread(world) }
}

/** The decks someone stands on, with all that join on to them. None on the ground, but at the foot of a stair he is on it already. */
private fun decksUnder(world: World, at: Vec2, raised: Double): Set<Deck> {
    val tread = tread(world)
    val found = world.decks.filterTo(linkedSetOf()) { deck ->
        if (raised > tread) deck.reaches(at, EDGE) && abs(deck.height(at) - raised) <= tread + EDGE
        else deck is Deck.Stair && deck.foot <= tread && deck.reaches(at, BODY_RADIUS - EDGE)
    }
    do {
        val more = world.decks.filter { deck -> deck !in found && deck.top() > tread && found.any { meet(it, deck) } }
    } while (found.addAll(more))
    return found
}

/** Whether two decks touch at one height. Walls between them are for the search. */
private fun meet(a: Deck, b: Deck): Boolean {
    val at = Vec2(max(a.box.x, b.box.x), max(a.box.y, b.box.y))
    return a.reaches(at, EDGE) && b.reaches(at, EDGE) && listOf(a, b).flatMap { ends(it) }.any { height -> height > EDGE && ends(a).any { abs(it - height) < EDGE } && ends(b).any { abs(it - height) < EDGE } }
}

private fun ends(deck: Deck) = when (deck) { is Deck.Floor -> listOf(deck.height); is Deck.Stair -> listOf(deck.foot, deck.head) }

/** The floor or the ground there that is nearest to this height. */
private fun floorNear(world: World, at: Vec2, raised: Double): Double {
    val decks = world.decks.filter { it.reaches(at, EDGE) }
    val floors = decks.map { it.height(at) } + if (decks.none { it.solid }) listOf(0.0) else emptyList()
    return floors.minBy { abs(it - raised) }
}

/**
 * The first part of the way to a place: to it, or to the foot of the stair by which he gets up there or down from here. A foot
 * he already goes to stays the same.
 */
internal fun nextLeg(world: World, foe: Foe, to: Vec2, raised: Double?): Leg {
    val height = floorNear(world, to, raised ?: foe.raised)
    val here = decksUnder(world, foe.pos, foe.raised)
    val there = decksUnder(world, to, height)
    if (here.isEmpty() && there.isEmpty()) return Leg(to, height, climbs = false)
    val feet = here.ifEmpty { there }.filterIsInstance<Deck.Stair>().filter { it.foot <= tread(world) }.map { it.below() }
    val starts = here.any { it in there } || here.isEmpty() && feet.any { distance(foe.pos, it) <= THERE_METRES }
    // Without a stair there is no way, and the search says so.
    if (starts || feet.isEmpty()) return Leg(to, height, climbs = true)
    val grid = gridOf(world)
    val foot = feet.find { it == Fighting.of(world)[foe].route.goal }
        ?: feet.filter { grid.joins(if (here.isEmpty()) foe.pos else to, it) }.ifEmpty { feet }.minBy { distance(foe.pos, it) + distance(it, to) }
    return Leg(foot, 0.0, climbs = here.isNotEmpty())
}

/** The shortest way over floors and stairs, from corner to corner. Null when there is none. */
internal fun climb(world: World, foe: Foe, leg: Leg, spend: (Int) -> Unit): Path? {
    val decks = decksUnder(world, foe.pos, foe.raised) + decksUnder(world, leg.to, leg.raised)
    val cover = gridOf(world).pieces.filter { piece -> piece.id >= 0 && decks.any { piece.isNear(Piece(0, it.box)) } }
    val corners = (cover.map { it.shape } + decks.map { it.box }).flatMap(::around) + decks.flatMap { corners(it.box) } +
        decks.filterIsInstance<Deck.Stair>().flatMap { listOf(it.below(), it.above()) }
    val places = listOf(Footing(foe.pos, foe.raised), Footing(leg.to, leg.raised)) + corners.flatMap { at ->
        val heights = decks.filter { it.reaches(at, EDGE) }.map { it.height(at) }.ifEmpty { listOf(0.0) }.distinct()
        heights.filter { height -> world.floorAt(at, height) == height && cover.none { it.touches(at, at) } }.map { Footing(at, it) }
    }
    val metres = DoubleArray(places.size) { if (it == 0) 0.0 else Double.MAX_VALUE }
    val cameBy = IntArray(places.size)
    val waiting = places.indices.toMutableSet()
    var steps = 0
    while (true) {
        val now = waiting.minByOrNull { metres[it] }?.takeIf { metres[it] < Double.MAX_VALUE } ?: break
        if (now == 1) break
        waiting -= now
        for (next in waiting) {
            val far = metres[now] + distance(places[now].at, places[next].at)
            if (far >= metres[next]) continue
            val end = walk(world, cover, places[now].at, places[now].raised, places[next].at) { steps++ } ?: continue
            if (abs(end - places[next].raised) > EDGE) continue
            metres[next] = far
            cameBy[next] = now
        }
    }
    spend(steps / STEPS_PER_NODE)
    if (metres[1] == Double.MAX_VALUE) return null
    return Path(generateSequence(1) { cameBy[it].takeIf { _ -> it != 0 } }.map { places[it].at }.toList().asReversed())
}

/** Whether a man can walk straight on from one place near him to another, on his floor or over a stair. */
internal fun isFree(world: World, foe: Foe, from: Vec2, to: Vec2): Boolean {
    val grid = gridOf(world)
    if (world.decks.isEmpty() || decksUnder(world, foe.pos, foe.raised).isEmpty() && grid.clear(from, to)) return grid.clear(from, to)
    return walk(world, grid.pieces.filter { it.id >= 0 }, from, foe.raised, to) != null
}

/** How high he is at the end of a straight walk, or null when something stops him. */
private fun walk(world: World, cover: List<Piece>, from: Vec2, raised: Double, to: Vec2, count: () -> Unit = {}): Double? {
    if (cover.any { it.touches(from, to) }) return null
    val pieces = ceil(distance(from, to) / PIECE).toInt()
    var at = from
    var height = raised
    for (piece in 1..pieces) {
        val next = between(from, to, piece / pieces.toDouble())
        count()
        height = world.stepTo(at, next, height) ?: return null
        at = next
    }
    return height
}

private fun corners(box: Shape.Box, room: Double = 0.0) = listOf(
    Vec2(box.x - room, box.y - room), Vec2(box.x + box.w + room, box.y - room),
    Vec2(box.x + box.w + room, box.y + box.h + room), Vec2(box.x - room, box.y + box.h + room),
)

private fun around(shape: Shape) = when (shape) {
    is Shape.Box -> corners(shape, PAST_CORNER)
    is Shape.Circle -> corners(Shape.Box(shape.x - shape.r, shape.y - shape.r, 2 * shape.r, 2 * shape.r), PAST_CORNER)
}

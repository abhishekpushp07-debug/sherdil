package app.sherdil.ai.fight

import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Cover
import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Shape
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.bulletPath
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.length
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.row
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** A place to hide behind one piece of cover, and the place to shoot from. Behind low cover they are the same. */
data class Spot(val cover: Long, val at: Vec2, val peek: Vec2) {
    internal fun digest(into: Digest) = with(into) {
        add(cover)
        add(at)
        add(peek)
    }
}

private const val REACH = 15.0

/** A run to cover takes longer than this only when no other cover is nearer. */
private const val SHORT_RUN_SECONDS = 2.0
private const val SPOTS_PER_PIECE = 2

/** How far a man turns in a second. N022 keeps the same two numbers to itself. */
private const val TURN = 4 * PI / 3
private const val MACHINEGUN_TURN = PI / 3

/** From the middle of the man to the face of the cover. */
private const val GAP = 0.45

/** How far inside the end of high cover he hides, and how far past it he steps. The shortest that works is taken. */
private val INSIDE = doubleArrayOf(0.2, 0.5, 0.8)
private val OUTSIDE = doubleArrayOf(0.4, 0.7)

private val UP = Stance.STAND.row.eyes
private val DOWN = Stance.CROUCH.row.eyes

internal object Score {
    const val PROTECTED = 3.0
    const val BREAKABLE = 0.5
    const val CAN_FIRE = 2.0
    const val METRES_PER_POINT = 10.0
    const val LEAST_METRES = 6.0

    /** The strongest rifle round. */
    const val RIFLE = 2
}

internal fun hides(world: World, at: Vec2, threat: Vec2) = !lineOfSight(world, threat, UP, at, DOWN)

private fun sees(world: World, from: Vec2, threat: Vec2) = lineOfSight(world, from, UP, threat, UP)

/** The places other men have claimed, to hide, to shoot from or to run to, and where those stand still who have claimed none. */
internal fun claimed(world: World, foe: Foe) = Fighting.of(world).let { fighting ->
    world.foes.filter { it.id != foe.id }.flatMap { other ->
        val spot = fighting.spotOf(other)
        val goal = fighting.fighters[other.id]?.dash?.to
        when {
            spot != null -> listOf(spot.at, spot.peek)
            goal != null -> listOf(goal)
            other.hp > 0 && other.velocity == Vec2(0.0, 0.0) -> listOf(other.pos)
            else -> emptyList()
        }
    }
}

internal fun List<Vec2>.leave(at: Vec2) = none { distance(it, at) < 2 * BODY_RADIUS }

/** Whether a place that somebody else chose for him hides him, is free and can be reached. */
internal fun isGood(world: World, foe: Foe, threat: Vec2, spot: Spot) = claimed(world, foe).run { leave(spot.at) && leave(spot.peek) } &&
    isUsable(world, threat, spot) && hides(world, spot.at, threat) &&
    gridOf(world).run { clear(spot.at, spot.peek) && joins(foe.pos, spot.at) }

/** Whether his cover still stands and hides him, crouched, from the place where he believes the threat to be. */
internal fun protects(world: World, threat: Vec2, spot: Spot) = world.cover.any { it.id == spot.cover } && hides(world, spot.at, threat)

/** What a choice of cover has to look at. */
internal fun piecesNear(world: World, foe: Foe) = world.cover.filter { it.shape.gapTo(foe.pos) <= REACH }

/** Free places near a foe where cover stands between him and the threat, at most two for each piece, in the order of the ids. */
fun coverSpots(world: World, foe: Foe, threat: Vec2): List<Spot> {
    val claimed = claimed(world, foe)
    return piecesNear(world, foe).sortedBy { it.id }.flatMap { spotsBehind(world, foe, threat, it, claimed) }
}

/** The free places behind one piece, wherever it is. */
internal fun spotsBehind(world: World, foe: Foe, threat: Vec2, piece: Cover, claimed: List<Vec2> = claimed(world, foe)): List<Spot> {
    val grid = gridOf(world)
    fun check(at: Vec2, peek: Vec2) = grid.clear(at, peek) && claimed.leave(at) && claimed.leave(peek) && grid.cellsAround(at).isNotEmpty() &&
        hides(world, at, threat) && sees(world, peek, threat)
    val places = if (piece.kind.height.metres < UP) piece.shape.placesBehind(foe.pos, threat).map { sequenceOf(it to it) }
    else piece.shape.placesAtTheEnds(threat)
    return places.mapNotNull { tries -> tries.firstOrNull { (at, peek) -> check(at, peek) } }
        .map { (at, peek) -> Spot(piece.id, at, peek) }.distinct().take(SPOTS_PER_PIECE).toList()
}

/** Metres from a place outside to the edge. */
internal fun Shape.gapTo(at: Vec2) = when (this) {
    is Shape.Circle -> distance(at, Vec2(x, y)) - r
    is Shape.Box -> distance(at, Vec2(at.x.coerceIn(x, x + w), at.y.coerceIn(y, y + h)))
}

/** The faces of a box that the threat cannot see, each from one end to the other, and the way out from it. */
private class Face(val from: Vec2, val to: Vec2, val out: Vec2) {
    val metres = distance(from, to)
    val along = (to - from) * (1 / metres)

    fun beside(metres: Double) = from + along * metres + out * GAP
}

private fun Shape.Box.facesAwayFrom(threat: Vec2) = buildList {
    val right = x + w
    val bottom = y + h
    if (threat.y < bottom) add(Face(Vec2(x, bottom), Vec2(right, bottom), Vec2(0.0, 1.0)))
    if (threat.y > y) add(Face(Vec2(x, y), Vec2(right, y), Vec2(0.0, -1.0)))
    if (threat.x < right) add(Face(Vec2(right, y), Vec2(right, bottom), Vec2(1.0, 0.0)))
    if (threat.x > x) add(Face(Vec2(x, y), Vec2(x, bottom), Vec2(-1.0, 0.0)))
}

/** Behind low cover: what lies nearest to him, then the middle and the ends. */
private fun Shape.placesBehind(from: Vec2, threat: Vec2): Sequence<Vec2> = when (this) {
    is Shape.Circle -> sequenceOf(Vec2(x, y) + awayFrom(threat) * (r + GAP))
    is Shape.Box -> facesAwayFrom(threat).sortedBy { distance(from, it.beside(it.metres / 2)) }.asSequence().flatMap { face ->
        val room = minOf(BODY_RADIUS, face.metres / 2)
        val nearest = ((from - face.from).let { it.x * face.along.x + it.y * face.along.y }).coerceIn(room, face.metres - room)
        sequenceOf(nearest, face.metres / 2, room, face.metres - room).map(face::beside)
    }
}

/** Behind high cover he must step out past an end to shoot, so he hides just inside it. Each end comes with what he can try there. */
private fun Shape.placesAtTheEnds(threat: Vec2): Sequence<Sequence<Pair<Vec2, Vec2>>> = when (this) {
    is Shape.Circle -> {
        val away = awayFrom(threat)
        sequenceOf(Vec2(away.y, -away.x), Vec2(-away.y, away.x)).map { side ->
            fun beside(across: Double, back: Double) = Vec2(x, y) + side * across + away * back
            steps(longest = r) { inside -> sqrt((r + GAP) * (r + GAP) - (r - inside) * (r - inside)).let { back -> { past -> beside(r + past, back) } } }
        }
    }
    is Shape.Box -> facesAwayFrom(threat).asSequence().flatMap { face ->
        sequenceOf<(Double) -> Vec2>({ face.beside(-it) }, { face.beside(face.metres + it) }).map { end -> steps(face.metres / 2) { end } }
    }
}

/** Every way to hide so far inside an end and to step so far past it. */
private fun steps(longest: Double, end: (Double) -> (Double) -> Vec2) = INSIDE.asSequence().filter { it <= longest }.flatMap { inside ->
    val beside = end(inside)
    OUTSIDE.asSequence().map { past -> beside(-inside) to beside(past) }
}

private fun Shape.Circle.awayFrom(threat: Vec2): Vec2 {
    val away = Vec2(x, y) - threat
    return if (away.length > 0.0) away * (1 / away.length) else Vec2(0.0, 1.0)
}

/** Its cover still stands, and it is not under the nose of the man he fights. */
private fun isUsable(world: World, threat: Vec2, spot: Spot) =
    distance(spot.at, threat) >= Score.LEAST_METRES && world.cover.any { it.id == spot.cover }

/** What the place is worth, before the walk there. What stops a rifle round counts, whichever piece or ridge that is. */
private fun worth(world: World, threat: Vec2, spot: Spot): Double {
    val guard = when {
        !hides(world, spot.at, threat) -> 0.0
        bulletPath(world, threat, UP, spot.at, DOWN, Score.RIFLE).blocked -> Score.PROTECTED
        else -> Score.PROTECTED * Score.BREAKABLE
    }
    return guard + if (sees(world, spot.peek, threat)) Score.CAN_FIRE else 0.0
}

/** A place, what it is worth to him and how far he walks there. */
private class Offer(val spot: Spot, val score: Double, val metres: Double)

/** Each place with its score, without those that he cannot use or reach in the longest walk. */
private fun offers(world: World, foe: Foe, threat: Vec2, spots: List<Spot>, spend: (Int) -> Unit = {}): List<Offer> {
    val usable = spots.filter { isUsable(world, threat, it) }
    val walks = Walks(gridOf(world), foe.pos, usable.map { it.at })
    spend(walks.spent)
    return usable.mapNotNull { spot -> walks.metres(spot.at)?.let { Offer(spot, worth(world, threat, spot) - it / Score.METRES_PER_POINT, it) } }
}

/** How good a place is for this foe against this threat. Higher is better. It changes nothing in the world. */
fun coverScore(world: World, foe: Foe, threat: Vec2, spot: Spot): Double =
    offers(world, foe, threat, listOf(spot)).firstOrNull()?.score ?: Double.NEGATIVE_INFINITY

/** The nearest place within a run of so many seconds that brings him so many metres nearer to the threat. */
internal fun nextSpot(world: World, foe: Foe, threat: Vec2, seconds: Double, nearer: Double, spend: (Int) -> Unit): Spot? {
    spend(piecesNear(world, foe).size * NODES_PER_PIECE)
    val metres = distance(foe.pos, threat) - nearer
    val spots = coverSpots(world, foe, threat).filter { distance(it.at, threat) < metres }
    return offers(world, foe, threat, spots, spend).filter { it.metres <= foe.kind.speed * seconds }.minByOrNull { it.metres }?.spot
}

/**
 * The best place for him, or null when there is none that he can reach. Of equals he takes the one of the oldest piece.
 * He does not run past a place that would hide him within two seconds.
 * Once he is out of the front of the man he avoids, he does not go back there for cover.
 */
internal fun bestSpot(world: World, foe: Foe, threat: Vec2, avoid: Avoid? = null, spend: (Int) -> Unit = {}): Spot? {
    val front = avoid?.takeIf { !it.isAhead(foe.pos) }
    val spots = coverSpots(world, foe, threat).filter { front == null || !front.isAhead(it.at) && !front.isAhead(it.peek) }
    return offers(world, foe, threat, spots, spend).best(foe)
}

/** First what he reaches in a short run with his turn, then what is that near, then the rest. */
private fun List<Offer>.best(foe: Foe) = filter { runSeconds(foe, it.spot.at, it.metres) <= SHORT_RUN_SECONDS }
    .ifEmpty { filter { it.metres <= foe.kind.speed * SHORT_RUN_SECONDS } }.ifEmpty { this }.maxByOrNull { it.score }?.spot

/** A place that hides him sooner than the one he runs to by at least so many seconds, or null. */
internal fun soonerSpot(world: World, foe: Foe, threat: Vec2, now: Spot, seconds: Double, spend: (Int) -> Unit): Spot? {
    val offers = offers(world, foe, threat, coverSpots(world, foe, threat) + now, spend)
    val left = offers.find { it.spot == now }?.let { runSeconds(foe, now.at, it.metres) } ?: return null
    return offers.filter { runSeconds(foe, it.spot.at, it.metres) <= left - seconds }.best(foe)
}

/** How long he needs for a run of so many metres. He turns first, and backs along his way at half his speed meanwhile. */
internal fun runSeconds(foe: Foe, to: Vec2, metres: Double): Double {
    val run = metres / foe.kind.speed
    val turning = max(0.0, abs(turn(foe.heading, headingOf(to - foe.pos))) - SET_OFF_ANGLE) / if (foe.kind == FoeKind.MACHINEGUN) MACHINEGUN_TURN else TURN
    return min(run / BACKING, run + turning * (1 - BACKING))
}

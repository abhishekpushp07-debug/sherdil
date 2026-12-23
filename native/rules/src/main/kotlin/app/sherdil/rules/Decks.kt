package app.sherdil.rules

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** No tread is higher than this in metres, or it would be a wall. */
private const val HIGHEST_TREAD = 0.25

/**
 * Nobody goes faster than this on a stair, up or down, in metres per second. Like every speed it is measured on the map, so
 * a slope 5.1 m long takes 3.4 s.
 */
const val STAIR_SPEED = 1.5

/** The way up a stair. */
enum class Up { NORTH, EAST, SOUTH, WEST }

/**
 * Something built above the ground that people walk on. All heights are metres above the ground there, like Body.raised, so
 * the ground below one deck is level. Everybody stands on the surface within one tread of his feet and never changes his
 * height by more in one tick. So a roof never pulls up a man in the room below it, and the side of a stair is a wall from
 * below and an edge from above.
 */
sealed interface Deck {
    val box: Shape.Box

    /** Built up from the ground: nobody can be, see or shoot below its top. */
    val solid: Boolean

    /** How high feet are there. A place beside it counts as the nearest place on it. */
    fun height(at: Vec2): Double

    data class Floor(override val box: Shape.Box, val height: Double, override val solid: Boolean = false) : Deck {
        override fun height(at: Vec2) = height
    }

    /**
     * It goes up evenly from foot to head. The treads are only for the eye. The last step is the floor at its head, so
     * 17 treads make 18 steps.
     */
    data class Stair(override val box: Shape.Box, val up: Up, val foot: Double, val head: Double, val treads: Int) : Deck {
        override val solid get() = true
        val step get() = (head - foot) / (treads + 1)
        val length get() = if (up == Up.NORTH || up == Up.SOUTH) box.h else box.w
        val width get() = if (up == Up.NORTH || up == Up.SOUTH) box.w else box.h

        /** The middle of its lowest and of its highest edge. */
        val footAt get() = middle(0.0)
        val headAt get() = middle(1.0)

        override fun height(at: Vec2) = foot + (head - foot) * share(at)

        /**
         * The top of the tread there. It is one step above the slope where the stair begins and almost one below where it
         * ends, and never farther from it. At the very end the floor begins.
         */
        fun tread(at: Vec2) = foot + (floor(share(at) * treads + HAIR) + 1) * step

        private fun share(at: Vec2) = when (up) {
            Up.NORTH -> (box.y + box.h - at.y) / box.h
            Up.EAST -> (at.x - box.x) / box.w
            Up.SOUTH -> (at.y - box.y) / box.h
            Up.WEST -> (box.x + box.w - at.x) / box.w
        }.coerceIn(0.0, 1.0)

        private fun middle(share: Double) = when (up) {
            Up.NORTH -> Vec2(box.x + box.w / 2, box.y + box.h * (1 - share))
            Up.EAST -> Vec2(box.x + box.w * share, box.y + box.h / 2)
            Up.SOUTH -> Vec2(box.x + box.w / 2, box.y + box.h * share)
            Up.WEST -> Vec2(box.x + box.w * (1 - share), box.y + box.h / 2)
        }
    }

    fun digest(into: Digest) = with(into) {
        val deck = this@Deck
        add(solid)
        add(box.x)
        add(box.y)
        add(box.w)
        add(box.h)
        when (deck) {
            is Floor -> add(deck.height)
            is Stair -> {
                add(deck.up)
                add(deck.foot)
                add(deck.head)
                add(deck.treads)
            }
        }
    }

    /** What makes it impossible, in words an author can act on. */
    fun problem(size: Size): String? {
        if (!box.isSolid() || !box.fitsIn(size)) return "does not fit the map"
        return when (this) {
            is Floor -> if (positive(height)) null else "needs a height above the ground"
            is Stair -> when {
                !(foot >= 0.0 && head > foot && head.isFinite()) -> "needs a head above its foot"
                treads < 1 || step > HIGHEST_TREAD -> "needs more treads"
                length / treads < LONGEST_PIECE -> "has treads too short for a foot"
                width < 2 * BODY_RADIUS -> "is narrower than a man"
                else -> null
            }
        }
    }
}

internal val Deck.corners get() = box.bounds.let { (west, north, east, south) ->
    listOf(Vec2(west, north), Vec2(east, north), Vec2(east, south), Vec2(west, south))
}

/** Edges count, and so does a hair beyond, so no crack is left where two decks meet. */
internal fun Deck.covers(at: Vec2) =
    at.x >= box.x - HAIR && at.x <= box.x + box.w + HAIR && at.y >= box.y - HAIR && at.y <= box.y + box.h + HAIR

/** The deck under somebody whose feet are at this height, or null when he stands on the ground. */
fun World.deckAt(at: Vec2, raised: Double): Deck? {
    var best: Deck? = null
    var least = highestStep + HAIR
    for (index in decks.indices) {
        val deck = decks[index]
        if (!deck.covers(at)) continue
        val off = abs(deck.height(at) - raised)
        if (off > least || off == least && best != null) continue
        best = deck
        least = off
    }
    return best
}

fun World.onStair(at: Vec2, raised: Double) = deckAt(at, raised) is Deck.Stair

/**
 * How high the feet of somebody at about this height are there, or null when there is nothing within one tread of them.
 * Below the top of something solid there is no floor either, so nobody can arrive there and nothing can land there.
 */
fun World.floorAt(at: Vec2, raised: Double): Double? {
    if (decks.isEmpty()) return raised
    deckAt(at, raised)?.let { return it.height(at) }
    return if (raised <= highestStep + HAIR && decks.none { it.solid && it.covers(at) }) 0.0 else null
}

/**
 * The one answer to whether somebody at this height gets from one place to another close by, a tenth of a metre or so.
 * It gives his height there, or null. It knows nothing of cover and of other people. A roll passes no stair.
 * Whoever something else has lifted off every floor, such as low cover he climbs over, moves as if there were no decks.
 */
fun World.stepTo(from: Vec2, to: Vec2, raised: Double, stairs: Boolean = true): Double? {
    if (decks.isEmpty() || floorAt(from, raised) == null) return raised
    val height = floorAt(to, raised) ?: return null
    if (onStair(to, raised)) return if (stairs) height else null
    return height.takeIf { roomBeside(to, raised) >= min(BODY_RADIUS, roomBeside(from, raised)) - HAIR }
}

/** Metres to the nearest masonry that is a wall to him. On a stair only its edges hold him, or the next treads would. */
private fun World.roomBeside(at: Vec2, raised: Double): Double {
    if (onStair(at, raised)) return Double.MAX_VALUE
    var room = Double.MAX_VALUE
    for (index in decks.indices) {
        val deck = decks[index]
        if (deck.solid && deck.height(at) - raised > highestStep + HAIR) room = min(room, deck.box.gap(at))
    }
    return room
}

/** How fast somebody goes who would go at this speed on the ground. */
fun World.pace(body: Body, speed: Double) = if (onStair(body.pos, body.raised)) min(speed, STAIR_SPEED) else speed

/** Whether a step on a stair would take him into somebody else, or deeper into him. He himself still stands at `self`. */
internal fun World.meets(self: Vec2, from: Vec2, to: Vec2, height: Double): Boolean {
    if (!onStair(to, height)) return false
    fun held(other: Body) = other.hp > 0.0 && other.pos != self && abs(other.raised - height) < 2 * BODY_RADIUS &&
        distance(to, other.pos) < min(2 * BODY_RADIUS, distance(from, other.pos)) - HAIR
    return held(soldier) || foes.any(::held)
}

/**
 * For the picture only: the flat top of the tread, floor or ground at any place, for somebody at about this height. It says
 * which of the floors above one another is meant. The rules never read it: they know only the even slope.
 */
fun World.treadTop(at: Vec2, near: Double): Double {
    var best = if (decks.any { it.solid && it.covers(at) }) Double.POSITIVE_INFINITY else 0.0
    for (deck in decks) {
        if (!deck.covers(at)) continue
        val top = if (deck is Deck.Stair) deck.tread(at) else deck.height(at)
        if (abs(top - near) < abs(best - near)) best = top
    }
    return best
}

/**
 * The share of a line where it first goes below the top of something solid or through the ceiling of a room, or null.
 * Heights are above the ground at each end. A ceiling stops only what begins or ends under it, or nobody could defend a roof.
 */
internal fun World.deckStop(from: Vec2, fromHeight: Double, to: Vec2, toHeight: Double): Double? {
    var first: Double? = null
    if (decks.isEmpty()) return null
    val eye = terrain.height(from) + fromHeight
    val target = terrain.height(to) + toHeight
    val reach = LEAN_METRES / distance(from, to)
    for (index in decks.indices) {
        val deck = decks[index]
        if (!deck.solid) {
            val middle = Vec2(deck.box.x + deck.box.w / 2, deck.box.y + deck.box.h / 2)
            val top = terrain.height(middle) + deck.height(middle)
            if (!(eye < top && deck.covers(from) || target < top && deck.covers(to)) || (eye < top) == (target < top)) continue
            val through = (top - eye) / (target - eye)
            if (deck.covers(between(from, to, through))) first = min(through, first ?: through)
            continue
        }
        // Within his reach a man leans over the edge of what he stands on.
        val near = max(if (deck.covers(from)) reach else 0.0, deck.box.enter(from, to.x - from.x, to.y - from.y))
        val far = min(if (deck.covers(to)) 1 - reach else 1.0, deck.box.leave(from, to.x - from.x, to.y - from.y))
        if (far - near <= SLIVER) continue
        // The line and the top are both straight, so the ends tell everything.
        fun room(share: Double) = between(from, to, share).let { eye + (target - eye) * share - terrain.height(it) - deck.height(it) }
        val start = room(near)
        val end = room(far)
        if (min(start, end) >= -2 * HAIR) continue
        val stop = if (start <= 0.0) near else near + (far - near) * start / (start - end)
        first = min(stop, first ?: stop)
    }
    return first
}

package app.sherdil.rules

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Cover this close in front of a target shelters whatever is lower than its top. */
private const val SHELTER_METRES = 1.5

/** From this much higher, a shooter looks down behind low cover and aims better. */
private const val HIGH_GROUND = 3.0
private const val HIGH_GROUND_FACTOR = 1.15

/** How far a man leans out over the ledge under him. */
internal const val LEAN_METRES = 1.0
private const val LAMP_METRES = 10.0
private const val SOLDIER_SIGHT = 340.0
private const val HALVED = 0.5

/** How far along the line it first touches the shape, from 0 to 1, or null. Starting inside gives 0. */
fun crossing(from: Vec2, to: Vec2, shape: Shape): Double? = contact(from, to, shape) { near, _ -> near }

/**
 * Calls back with the shares where the line first and last touches the shape, when it does. Whichever way the line runs,
 * the numbers are worked out from the same end, so rounding never lets one man see through a corner that blocks the other.
 */
private inline fun <R> contact(from: Vec2, to: Vec2, shape: Shape, found: (near: Double, far: Double) -> R): R? {
    val turned = to.x < from.x || to.x == from.x && to.y < from.y
    val start = if (turned) to else from
    val end = if (turned) from else to
    val enter = shape.enter(start, end.x - start.x, end.y - start.y)
    val leave = shape.leave(start, end.x - start.x, end.y - start.y)
    val inside = from in shape
    if (!inside && to !in shape && !(enter <= leave + SLIVER && enter <= 1.0 && leave >= 0.0)) return null
    val near = if (inside) 0.0 else (if (turned) 1 - leave else enter).coerceIn(0.0, 1.0)
    return found(near, (if (turned) 1 - enter else leave).coerceIn(near, 1.0))
}

private fun towers(ground: Double, farGround: Double) = ground - farGround >= HIGH_GROUND - HAIR

/** Whether the first man stands so much higher that low cover does not hide the second. */
internal fun highGround(world: World, from: Body, to: Body) =
    towers(world.terrain.height(from.pos) + from.raised, world.terrain.height(to.pos) + to.raised)

private class Contact(val t: Double, val piece: Cover)

/**
 * Stops at the first piece in the way, or collects them all for a bullet. Heights are above the ground at each end.
 * Raised is how much of each height is a floor under a man's feet.
 */
private fun obstructed(
    world: World, from: Vec2, fromHeight: Double, to: Vec2, toHeight: Double, pieces: List<Cover>, contacts: MutableList<Contact>?,
    fromRaised: Double = 0.0, toRaised: Double = 0.0,
): Boolean {
    val terrain = world.terrain
    val ground = terrain.height(from)
    val farGround = terrain.height(to)
    val eye = ground + fromHeight
    val target = farGround + toHeight
    for (piece in pieces) {
        val height = piece.kind.height.metres
        if (terrain.level && min(eye, target) > height) continue
        val at = contact(from, to, piece.shape) { near, far ->
            // Just inside the far face, so an edge shared with a zone never counts the ground beyond it.
            fun sheltered() = (1 - far) * distance(from, to) <= SHELTER_METRES + HAIR && !towers(ground + fromRaised, farGround + toRaised) &&
                target <= height + terrain.height(between(from, to, far - SLIVER))
            // A man can always look and shoot out of the piece he touches.
            if (near == 0.0) null else terrain.meets(from, eye, to, target, height, near, far) ?: if (sheltered()) near else null
        } ?: continue
        if (contacts == null) return true
        contacts += Contact(at, piece)
    }
    return !contacts.isNullOrEmpty()
}

/**
 * Where the line goes below the ground, into masonry or through a ceiling, or null. Unlike cover, bare ground does not stop a line that only touches it.
 * A man leans over the ledge or the roof he stands on, so within his reach the ground stops nothing unless it rises above his feet.
 * Without this nobody could defend a roof.
 */
private fun World.groundStop(
    from: Vec2, fromHeight: Double, to: Vec2, toHeight: Double, fromRaised: Double = 0.0, toRaised: Double = 0.0,
): Double? {
    val earth = earthStop(from, fromHeight, to, toHeight, fromRaised, toRaised)
    val deck = deckStop(from, fromHeight, to, toHeight) ?: return earth
    return min(deck, earth ?: deck)
}

private fun World.earthStop(from: Vec2, fromHeight: Double, to: Vec2, toHeight: Double, fromRaised: Double, toRaised: Double): Double? {
    if (terrain.level) return null
    val ground = terrain.height(from)
    val farGround = terrain.height(to)
    val eye = ground + fromHeight
    val target = farGround + toHeight
    fun stop(start: Double, end: Double, a: Double = eye, b: Double = target) =
        if (end - start > SLIVER) terrain.meets(from, a, to, b, above = -2 * HAIR, start, end) else null

    val stop = stop(0.0, 1.0) ?: return null
    val floor = ground + fromRaised
    val farFloor = farGround + toRaised
    val looksDown = floor >= farFloor
    val feet = max(floor, farFloor)
    val drop = if (looksDown) eye - target else target - eye
    // Shares of the line, from the higher man: how far he leans, and where the line sinks below his feet.
    val reach = min(1.0, LEAN_METRES / distance(from, to))
    val sinks = (if (looksDown) fromHeight - fromRaised else toHeight - toRaised) / drop
    if (drop <= 0.0 || sinks >= reach) return stop
    return if (looksDown) stop(0.0, sinks) ?: stop(sinks, reach, feet, feet) ?: stop(reach, 1.0)
    else stop(0.0, 1 - reach) ?: stop(1 - reach, 1 - sinks, feet, feet) ?: stop(1 - sinks, 1.0)
}

/** For two men use the one below, which knows when a roof makes high ground. */
fun lineOfSight(world: World, from: Vec2, fromHeight: Double, to: Vec2, toHeight: Double) = clear(world, from, fromHeight, to, toHeight, 0.0, 0.0)

fun lineOfSight(world: World, from: Body, to: Body) = clear(world, from.pos, from.eyes, to.pos, to.eyes, from.raised, to.raised)

private fun clear(world: World, from: Vec2, fromHeight: Double, to: Vec2, toHeight: Double, fromRaised: Double, toRaised: Double) =
    world.groundStop(from, fromHeight, to, toHeight, fromRaised, toRaised) == null &&
        !obstructed(world, from, fromHeight, to, toHeight, world.grid.along(from, to), null, fromRaised, toRaised)

/** The same answer without the grid, for checking it. */
internal fun lineOfSightByHand(world: World, from: Vec2, fromHeight: Double, to: Vec2, toHeight: Double) =
    !obstructed(world, from, fromHeight, to, toHeight, world.cover, null) && world.groundStop(from, fromHeight, to, toHeight) == null

/**
 * What a round goes through. Crossed names each piece in order, up to and including the one that stops it.
 * When the round stops and no piece stopped it, the ground did.
 */
class BulletPath(val crossed: List<Cover>, val stoppedAt: Double?, val stoppedBy: Cover?, val scale: Double) {
    val blocked get() = stoppedAt != null
}

fun CoverMaterial.lets(penetration: Int) = penetration >= stops

fun bulletPath(world: World, from: Vec2, fromHeight: Double, to: Vec2, toHeight: Double, penetration: Int) =
    path(world, from, fromHeight, to, toHeight, penetration, 0.0, 0.0)

/** The end is where a round goes that flies wide of him, as high above the ground as his eyes. */
fun bulletPath(world: World, from: Body, to: Body, penetration: Int, end: Vec2 = to.pos) =
    path(world, from.pos, from.eyes, end, to.eyes, penetration, from.raised, to.raised)

private fun path(
    world: World, from: Vec2, fromHeight: Double, to: Vec2, toHeight: Double, penetration: Int,
    fromRaised: Double, toRaised: Double,
): BulletPath {
    val contacts = mutableListOf<Contact>()
    obstructed(world, from, fromHeight, to, toHeight, world.grid.along(from, to), contacts, fromRaised, toRaised)
    contacts.sortWith(compareBy({ it.t }, { it.piece.id }))
    val ground = world.groundStop(from, fromHeight, to, toHeight, fromRaised, toRaised)
    val crossed = mutableListOf<Cover>()
    var scale = 1.0
    for (contact in contacts) {
        if (ground != null && contact.t > ground) break
        crossed += contact.piece
        if (!contact.piece.kind.material.lets(penetration)) return BulletPath(crossed, contact.t, contact.piece, 0.0)
        scale *= HALVED
    }
    return BulletPath(crossed, ground, null, if (ground == null) scale else 0.0)
}

/** Metres from the ground of the map to his eyes, with the floor he stands on. */
val Body.eyes get() = raised + stance.row.eyes

fun heightFactor(world: World, from: Body, to: Body) = if (highGround(world, from, to)) HIGH_GROUND_FACTOR else 1.0

/** Whether a lamp or a light that still burns shines on this place. */
fun World.lit(at: Vec2) =
    lamps.any { distance(it, at) <= LAMP_METRES + HAIR } || lights.any { tick < it.until && distance(it.at, at) <= it.radius + HAIR }

/** How far anyone sees something at this place, as a share of a clear day. A lamp or a light on it makes night as good as day. */
internal fun World.clearness(at: Vec2): Double {
    val dark = weather == Weather.DUSK || weather == Weather.NIGHT
    return (if (dark && lit(at)) Weather.CLEAR else weather).sight
}

/** Metres at which this viewer can see something at a place. */
fun visionRange(world: World, viewer: Body, at: Vec2) = (if (viewer is Foe) viewer.kind.sight else SOLDIER_SIGHT) * world.clearness(at)

/** Metres at which the soldier picks and shoots a man at this place with this gun. He may see him farther off. */
fun sightLimit(world: World, weapon: Weapon, at: Vec2) = weapon.sight.limit * world.clearness(at)

/** The one answer to who sees whom, for the soldier and for every foe. */
fun canSee(world: World, viewer: Body, target: Body): Boolean {
    val distance = distance(viewer.pos, target.pos)
    if (distance > visionRange(world, viewer, target.pos) * target.stance.row.sight) return false
    if (viewer is Foe && distance > 0.0) {
        val off = abs(turn(viewer.heading, headingOf(target.pos - viewer.pos)))
        if (off > viewer.kind.cone * PI / 360) return false
    }
    return lineOfSight(world, viewer, target)
}

internal fun lookAround(world: World) {
    world.visible.clear()
    for (foe in world.foes) if (canSee(world, world.soldier, foe)) world.visible += foe.id
    world.visible.sort()
}

package app.sherdil.rules

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Cover this close in front of a target shelters whatever is lower than its top. */
private const val SHELTER_METRES = 1.5

/** From this much higher, a shooter looks down behind low cover and aims better. */
private const val HIGH_GROUND = 3.0
private const val HIGH_GROUND_FACTOR = 1.15
private const val LAMP_METRES = 10.0
private const val SOLDIER_SIGHT = 340.0
private const val HALVED = 0.5

/** How far along the line it first touches the shape, from 0 to 1, or null. Starting inside gives 0. */
fun crossing(from: Vec2, to: Vec2, shape: Shape): Double? = when (shape) {
    is Shape.Circle -> crossCircle(from, to, shape)
    is Shape.Box -> crossBox(from, to, shape)
}

private fun crossCircle(from: Vec2, to: Vec2, circle: Shape.Circle): Double? {
    val line = to - from
    val x = circle.x - from.x
    val y = circle.y - from.y
    val outside = x * x + y * y - circle.r * circle.r
    if (outside <= 0.0) return 0.0
    val along = x * line.x + y * line.y
    if (along <= 0.0) return null
    // The cross product avoids subtracting two long squared distances when the line only grazes.
    val cross = x * line.y - y * line.x
    val reach = circle.r * circle.r * (line.x * line.x + line.y * line.y) - cross * cross
    if (reach < 0.0) return null
    return (outside / (along + sqrt(reach))).takeIf { it <= 1.0 }
}

private fun crossBox(from: Vec2, to: Vec2, box: Shape.Box): Double? {
    var enter = 0.0
    var exit = 1.0
    fun narrow(near: Double, far: Double, step: Double): Boolean {
        if (step == 0.0) return near <= 0.0 && far >= 0.0
        enter = max(enter, min(near / step, far / step))
        exit = min(exit, max(near / step, far / step))
        return true
    }
    val hits = narrow(box.x - from.x, box.x + box.w - from.x, to.x - from.x) &&
        narrow(box.y - from.y, box.y + box.h - from.y, to.y - from.y)
    return if (hits && enter <= exit) enter else null
}

/** Authored heights such as 4.1 and 1.1 are three metres apart, though their difference rounds to a little less. */
private fun towers(ground: Double, farGround: Double) = ground - farGround >= HIGH_GROUND - 1e-9

private class Contact(val t: Double, val piece: Cover)

/** Stops at the first piece in the way, or collects them all for a bullet. Heights are above the ground at each end. */
private fun obstructed(
    world: World, from: Vec2, fromHeight: Double, to: Vec2, toHeight: Double, pieces: List<Cover>, contacts: MutableList<Contact>?,
): Boolean {
    val terrain = world.terrain
    val ground = terrain.height(from)
    val farGround = terrain.height(to)
    val eye = ground + fromHeight
    val target = farGround + toHeight
    for (piece in pieces) {
        val height = piece.kind.height.metres
        if (terrain.level && min(eye, target) > height) continue
        // A man can always look and shoot out of the piece he touches.
        val near = crossing(from, to, piece.shape)?.takeIf { it > 0.0 } ?: continue
        if (eye + (target - eye) * near > height + terrain.height(between(from, to, near))) {
            // The far face can stand on higher ground, or meet a line that comes down behind the piece.
            val far = crossing(to, from, piece.shape) ?: continue
            val top = height + terrain.height(between(to, from, far))
            val sheltered = target <= top && !towers(ground, farGround) && far * distance(from, to) <= SHELTER_METRES
            if (!sheltered && target + (eye - target) * far > top) continue
        }
        if (contacts == null) return true
        contacts += Contact(near, piece)
    }
    return !contacts.isNullOrEmpty()
}

fun lineOfSight(world: World, from: Vec2, fromHeight: Double, to: Vec2, toHeight: Double) =
    !obstructed(world, from, fromHeight, to, toHeight, world.grid.along(from, to), null)

/** The same answer without the grid, for checking it. */
internal fun lineOfSightByHand(world: World, from: Vec2, fromHeight: Double, to: Vec2, toHeight: Double) =
    !obstructed(world, from, fromHeight, to, toHeight, world.cover, null)

/** What a round goes through. Crossed names each piece in order, up to and including the one that stops it. */
class BulletPath(val crossed: List<Cover>, val stoppedAt: Double?, val scale: Double) {
    val blocked get() = stoppedAt != null
}

fun CoverMaterial.lets(penetration: Int) = penetration >= stops

fun bulletPath(world: World, from: Vec2, fromHeight: Double, to: Vec2, toHeight: Double, penetration: Int): BulletPath {
    val contacts = mutableListOf<Contact>()
    obstructed(world, from, fromHeight, to, toHeight, world.grid.along(from, to), contacts)
    contacts.sortWith(compareBy({ it.t }, { it.piece.id }))
    val crossed = mutableListOf<Cover>()
    var scale = 1.0
    for (contact in contacts) {
        crossed += contact.piece
        if (!contact.piece.kind.material.lets(penetration)) return BulletPath(crossed, contact.t, 0.0)
        scale *= HALVED
    }
    return BulletPath(crossed, null, scale)
}

val Body.eyes get() = stance.row.eyes

fun heightFactor(world: World, from: Vec2, to: Vec2) =
    if (world.terrain.height(from) - world.terrain.height(to) >= HIGH_GROUND) HIGH_GROUND_FACTOR else 1.0

/** Metres at which this viewer can see something at a place. A lamp beside it makes night as good as day. */
fun visionRange(world: World, viewer: Body, at: Vec2): Double {
    val dark = world.weather == Weather.DUSK || world.weather == Weather.NIGHT
    val lit = dark && world.lamps.any { distance(it, at) <= LAMP_METRES }
    val sight = if (viewer is Foe) viewer.kind.sight else SOLDIER_SIGHT
    return sight * (if (lit) Weather.CLEAR else world.weather).sight
}

/** The one answer to who sees whom, for the soldier and for every foe. */
fun canSee(world: World, viewer: Body, target: Body): Boolean {
    val distance = distance(viewer.pos, target.pos)
    if (distance > visionRange(world, viewer, target.pos) * target.stance.row.sight) return false
    if (viewer is Foe && distance > 0.0) {
        val off = abs(turn(viewer.heading, headingOf(target.pos - viewer.pos)))
        if (off > viewer.kind.cone * PI / 360) return false
    }
    return lineOfSight(world, viewer.pos, viewer.eyes, target.pos, target.eyes)
}

internal fun lookAround(world: World) {
    world.visible.clear()
    world.foes.filter { canSee(world, world.soldier, it) }.mapTo(world.visible) { it.id }
    world.visible.sort()
}

package app.sherdil.rules

import kotlin.math.PI
import kotlin.math.abs
/** How far a piece of cover may be from the soldier's centre to its edge for him to use it, in metres. */
const val COVER_REACH = 0.8

/** Sums of metres or radians this close are the same, so an exact edge counts wherever it lies on the map. */
private const val ROUNDING = 1e-9

/** Cover protects this far to either side of its front, in radians. */
private const val HALF_ARC = PI / 3

/** How a soldier uses cover: not at all, hidden behind it, or up to look and shoot. */
enum class Guard { OPEN, DUCKED, PEEKING }

/** The piece of cover the soldier is using. The heading points from him to the piece. */
data class Shelter(val cover: Long, val heading: Double, val guard: Guard) {
    internal fun digest(into: Digest) = with(into) {
        add(cover)
        add(heading)
        add(guard)
    }
}

val Soldier.guard get() = shelter?.guard ?: Guard.OPEN

/** A piece of cover close enough to use, and the direction to its nearest point, one metre long. */
class Reach(val piece: Cover, val front: Vec2)

/** The nearest piece whose edge is within reach. The lowest id wins a tie. */
fun coverInReach(world: World, at: Vec2): Reach? {
    var best: Cover? = null
    var least = 0.0
    val reach = COVER_REACH + ROUNDING
    // Lines along two sides of the square around him cross every cell of the grid that the square touches.
    for (side in -1..1 step 2) {
        val y = at.y + side * reach
        for (piece in world.grid.along(Vec2(at.x - reach, y), Vec2(at.x + reach, y))) {
            val gap = distance(at, piece.shape.nearest(at))
            if (gap > reach) continue
            if (best == null || gap < least - ROUNDING || gap <= least + ROUNDING && piece.id < best.id) {
                best = piece
                least = gap
            }
        }
    }
    val shape = best?.shape ?: return null
    val towards = (if (at in shape) shape.middle else shape.nearest(at)) - at
    val length = towards.length
    // Exactly in the middle every direction is as good. Dividing keeps a front along an axis exact.
    return Reach(best, if (length > 0.0) Vec2(towards.x / length, towards.y / length) else forward(0.0))
}

private val Shape.middle get() = when (this) {
    is Shape.Circle -> Vec2(x, y)
    is Shape.Box -> Vec2(x + w / 2, y + h / 2)
}

/** The closest place in or on the shape. */
private fun Shape.nearest(to: Vec2) = when (this) {
    is Shape.Circle -> if (to in this) to else between(middle, to, r / distance(middle, to))
    is Shape.Box -> Vec2(to.x.coerceIn(x, x + w), to.y.coerceIn(y, y + h))
}

/** Holding the button ducks him behind whatever is in reach. The cover then decides his stance. */
internal fun takeCover(world: World) {
    val soldier = world.soldier
    if (soldier.shelter == null) {
        val reach = (if (world.controls.aad) coverInReach(world, soldier.pos) else null) ?: return
        soldier.shelter = Shelter(reach.piece.id, headingOf(reach.front), Guard.DUCKED)
        world.events += Event.Ducked
    }
    val shelter = soldier.shelter ?: return
    soldier.change = null
    soldier.stance = Stance.CROUCH
    soldier.heading = shelter.heading
}

/** Bullets never come through or round the edge of these. */
private val CoverMaterial.hard get() = when (this) {
    CoverMaterial.STONE, CoverMaterial.SANDBAG, CoverMaterial.EARTH, CoverMaterial.STEEL -> true
    CoverMaterial.WOOD, CoverMaterial.TIN, CoverMaterial.ICE, CoverMaterial.THINWALL -> false
}

/** The target factor that his cover decides, or null when it leaves him as he would be in the open. */
internal fun shelterFactor(world: World, soldier: Soldier, from: Vec2): Double? {
    val shelter = soldier.shelter?.takeIf { insideArc(world, soldier, from) } ?: return null
    val piece = world.cover.find { it.id == shelter.cover } ?: return null
    return if (shelter.guard == Guard.DUCKED && piece.kind.material.hard) 0.0 else null
}

/** Whether someone at this place faces the front of the cover or shield that this body is using. */
fun insideArc(world: World, body: Body, from: Vec2): Boolean {
    val toShooter = from - body.pos
    if (toShooter.length == 0.0) return false
    val front = when (body) {
        is Soldier -> body.shelter?.heading
        is Foe -> if (body.posture == Posture.SHIELD) body.heading else coverInReach(world, body.pos)?.let { headingOf(it.front) }
    } ?: return false
    return abs(turn(front, headingOf(toShooter))) <= HALF_ARC + ROUNDING
}

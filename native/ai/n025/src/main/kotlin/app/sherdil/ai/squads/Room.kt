package app.sherdil.ai.squads

import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.PI

/** A man who appears beside another place stands this many metres from it. */
const val APART = 2.0

/** Places along a border differ by this much at most, because sines are not exact. */
private const val ROUNDING = 1e-9

/** The directions tried round a place, clockwise from north. */
const val DIRECTIONS = 8

fun beside(at: Vec2, metres: Double, direction: Int) = at + forward(direction % DIRECTIONS * 2 * PI / DIRECTIONS) * metres

/** The nearest place to this one on the map where a whole man is clear of the border. */
fun insideBorder(size: Size, at: Vec2) = Vec2(at.x.coerceIn(BODY_RADIUS, size.w - BODY_RADIUS), at.y.coerceIn(BODY_RADIUS, size.h - BODY_RADIUS))

/** A man fits here, wholly on the map, clear of cover, of stairs and solid platforms, and of other people. The soldier is never this near a new man. */
fun fits(world: World, at: Vec2) = distance(at, insideBorder(world.size, at)) < ROUNDING &&
    world.cover.none { it.shape.gap(at) < BODY_RADIUS } &&
    world.decks.none { it.solid && it.box.gap(at) < BODY_RADIUS } &&
    world.civilians.none { distance(it.pos, at) < 2 * BODY_RADIUS } &&
    world.foes.none { it.hp > 0.0 && distance(it.pos, at) < 2 * BODY_RADIUS }

/** Nothing, however low, stands between two places. A wall that touches the first one counts. */
fun openGround(world: World, from: Vec2, to: Vec2) = lineOfSight(world, to, 0.0, from, 0.0)

/** Metres from a place to the edge of a shape, never above 0 inside it. */
internal fun Shape.gap(at: Vec2) = when (this) {
    is Shape.Circle -> distance(at, Vec2(x, y)) - r
    is Shape.Box -> distance(at, Vec2(at.x.coerceIn(x, x + w), at.y.coerceIn(y, y + h)))
}

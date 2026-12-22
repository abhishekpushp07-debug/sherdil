package app.sherdil.ai.n027

import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.PI

/** A man who appears beside another place stands this many metres from it. */
internal const val APART = 2.0

/** The directions tried round a place, clockwise from north. */
internal const val DIRECTIONS = 8

internal fun beside(at: Vec2, metres: Double, direction: Int) = at + forward(direction % DIRECTIONS * 2 * PI / DIRECTIONS) * metres

/** A man fits here, on the map, clear of cover and of other people. The soldier is never this near a new man. */
internal fun fits(world: World, at: Vec2) = at in world.size &&
    world.cover.none { it.shape.gap(at) < BODY_RADIUS } &&
    world.civilians.none { distance(it.pos, at) < 2 * BODY_RADIUS } &&
    world.foes.none { it.hp > 0.0 && distance(it.pos, at) < 2 * BODY_RADIUS }

/** Nothing, however low, stands between two places. A wall that touches the first one counts. */
internal fun openGround(world: World, from: Vec2, to: Vec2) = lineOfSight(world, to, 0.0, from, 0.0)

/** Metres from a place to the edge of a shape, never above 0 inside it. */
private fun Shape.gap(at: Vec2) = when (this) {
    is Shape.Circle -> distance(at, Vec2(x, y)) - r
    is Shape.Box -> distance(at, Vec2(at.x.coerceIn(x, x + w), at.y.coerceIn(y, y + h)))
}

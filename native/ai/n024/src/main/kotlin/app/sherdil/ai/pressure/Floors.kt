package app.sherdil.ai.pressure

import app.sherdil.rules.CoverHeight
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.contains
import app.sherdil.rules.crossing
import app.sherdil.rules.floorAt
import app.sherdil.rules.lineOfSight

/** A throw passes this far above both ends: over all cover a man hides behind, and below every ceiling. */
private const val THROW_HEIGHT = 2.5

/** How high something lies that comes down at a place from about this height: on the floor there, or else on the stair or the ground below. */
internal fun World.lies(at: Vec2, raised: Double): Double {
    // Without floors a man is only ever raised while he climbs over something.
    if (decks.isEmpty()) return 0.0
    return floorAt(at, raised) ?: decks.filter { it.solid && at in it.box }.maxOfOrNull { it.height(at) } ?: 0.0
}

/** Whether a grenade gets from one place to another. On the ground it flies over everything but a building, and from or to a floor also over that. */
internal fun canFly(world: World, from: Vec2, fromRaised: Double, to: Vec2, raised: Double) =
    if (fromRaised == 0.0 && raised == 0.0) world.cover.none { it.kind.height == CoverHeight.WALL && crossing(from, to, it.shape) != null }
    else lineOfSight(world, from, fromRaised + THROW_HEIGHT, to, raised + THROW_HEIGHT)

/** Whether a roof lies between two heights, also when both places are beside it. A blast comes through no door and then up through the roof. */
internal fun roofBetween(world: World, from: Vec2, fromHeight: Double, to: Vec2, toHeight: Double) = world.decks.any {
    val top = it.height(from)
    !it.solid && (fromHeight < top) != (toHeight < top) && between(from, to, (top - fromHeight) / (toHeight - fromHeight)) in it.box
}

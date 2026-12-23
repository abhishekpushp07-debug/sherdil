package app.sherdil.ai.pressure

import app.sherdil.ai.fight.Avoid
import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Foe
import app.sherdil.rules.Shape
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

private const val FRONT_HALF_ANGLE = PI / 3
internal const val FLANK_METRES = 10.0

/** Cover this close to a man is his to use. */
internal const val BESIDE = 1.5

/** More than the width of any map, so it outweighs every walk. */
private const val OPEN_METRES = 1e6

/** Whether a man at a place, facing this way, has the point in the 120 degrees before him. His own place counts as before him. */
fun inFrontArc(at: Vec2, facing: Double, point: Vec2) =
    point == at || abs(turn(facing, headingOf(point - at))) <= FRONT_HALF_ANGLE

/** Two men this close to each other would be in each other's way. */
private const val ELBOW_METRES = 1.5

/** Where a flanker at a place should go against a man last seen here, facing this way, and not where others go. Null when nowhere is free. */
fun flankGoal(world: World, from: Vec2, known: Vec2, facing: Double, others: List<Vec2> = emptyList()): Vec2? {
    val grid = gridOf(world)
    var best: Vec2? = null
    var least = Double.MAX_VALUE
    for (off in 75..180 step 15) for (side in 1 downTo -1 step 2) {
        val goal = known + forward(facing + side * off * PI / 180) * FLANK_METRES
        if (others.any { distance(it, goal) < ELBOW_METRES }) continue
        if (!grid.clear(goal, goal) || !grid.isOpen(goal.x.toInt(), goal.y.toInt())) continue
        // A place from which he can shoot comes before all others, and then one behind cover before those in the open.
        val metres = distance(from, goal) + (if (overlooks(world, goal, known)) 0.0 else 2 * OPEN_METRES) + if (isHidden(world, goal, known)) 0.0 else OPEN_METRES
        if (metres >= least) continue
        best = goal
        least = metres
    }
    return best
}

/** Whether a man there, or one step to either side, sees somebody who ducks at this place. */
private fun overlooks(world: World, from: Vec2, place: Vec2): Boolean {
    val aside = forward(headingOf(place - from) + PI / 2) * BESIDE
    return listOf(from, from + aside, from - aside).any {
        gridOf(world).clear(from, it) && lineOfSight(world, it, Stance.STAND.row.eyes, place, Stance.CROUCH.row.eyes)
    }
}

/** The soldier's front as this foe remembers it. Null when he is not in the fight. */
internal fun remembered(world: World, foe: Foe): Avoid? = quarry(world, foe)?.let { known ->
    Avoid(known, checkNotNull(Senses.of(world)[foe].lastSeenHeading))
}

/** Whether cover beside a place hides a man who ducks there from someone who stands over there. */
internal fun isHidden(world: World, at: Vec2, watcher: Vec2) =
    world.cover.any { it.shape.metresTo(at) <= BESIDE } && !lineOfSight(world, watcher, Stance.STAND.row.eyes, at, Stance.CROUCH.row.eyes)

internal fun Shape.metresTo(at: Vec2) = when (this) {
    is Shape.Circle -> distance(at, Vec2(x, y)) - r
    is Shape.Box -> distance(at, Vec2(at.x.coerceIn(x, x + w), at.y.coerceIn(y, y + h)))
}

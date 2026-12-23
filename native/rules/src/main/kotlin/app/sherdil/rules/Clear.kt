package app.sherdil.rules

import kotlin.math.PI
import kotlin.math.min

/** The search for a free place looks this many ways, and goes this many metres farther each time. */
private const val WAYS = 32
private const val FARTHER = 0.05

/** He steps aside this far for other people and no farther, or he would leap over a crowd. */
private const val ASIDE = 4 * BODY_RADIUS

/**
 * Something came down on him or closed on him: puts him in the nearest free place that a straight line reaches.
 * He never squeezes past anything else on the way, so he stays on his side of a wall. Shut in on all sides he stays put.
 * True when he had to move. Alone, he also keeps a body's width from everybody else.
 */
internal fun comeClear(world: World, alone: Boolean = false): Boolean {
    val soldier = world.soldier
    val at = soldier.pos
    // Walking meets every piece on whatever floor he is, so this does too: the walls below a roof are its edge.
    val nearest = coverInReach(world, at, raised = 0.0)
    val clear = nearest == null || nearest.piece.shape.gap(at) >= BODY_RADIUS - HAIR
    if (clear && !(alone && world.crowded(at))) return false

    // Only what lies on top of him may be crossed. From anything else he keeps the room he has.
    val others = world.cover.filter { at !in it.shape }
    val open = (0 until WAYS).mapTo(ArrayList()) { forward(it * 2 * PI / WAYS) }
    var metres = 0.0
    while (open.isNotEmpty() && !(alone && metres >= ASIDE)) {
        metres += FARTHER
        val ways = open.iterator()
        for (way in ways) {
            val spot = at + way * metres
            if (!world.holds(spot) || others.any { it.shape.gap(spot) < min(BODY_RADIUS, it.shape.gap(at)) - HAIR }) ways.remove()
            else if (world.cover.all { it.shape.gap(spot) >= BODY_RADIUS - HAIR } && !(alone && world.crowded(spot))) {
                soldier.pos = spot
                soldier.velocity += (spot - at) * TICKS_PER_SECOND.toDouble()
                return true
            }
        }
    }
    return false
}

/** Whether his whole body is on the map there. */
internal fun World.holds(at: Vec2) =
    min(at.x, size.w - at.x) >= BODY_RADIUS - HAIR && min(at.y, size.h - at.y) >= BODY_RADIUS - HAIR

/** Whether someone alive stands so near that two bodies do not fit. */
internal fun World.crowded(at: Vec2): Boolean {
    fun near(other: Vec2) = distance(at, other) < 2 * BODY_RADIUS - HAIR
    return foes.any { it.hp > 0.0 && near(it.pos) } || civilians.any { near(it.pos) }
}

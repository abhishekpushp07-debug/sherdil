package app.sherdil.ai.fight

import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Foe
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.minus
import app.sherdil.rules.slide
import app.sherdil.rules.times
import kotlin.math.abs
import kotlin.math.max

/** Two men this close touch each other. */
internal const val APART_METRES = 2 * BODY_RADIUS

/** Two men on different floors are not in each other's way. */
internal const val FLOOR_METRES = 1.0

/** So long he tries to get round somebody. Then he squeezes through, or a full doorway would hold everybody for ever. */
private const val SQUEEZE_TICKS = 3 * TICKS_PER_SECOND

/** He gives the other so long to go away. */
private const val MAKE_WAY_TICKS = TICKS_PER_SECOND / 2

/** As far as a crowd round one place reaches. It grows by a metre for every second somebody waits longer. */
private const val CROWD_METRES = 4.0

private val STILL = Vec2(0.0, 0.0)

/** Ways round somebody, as parts of the straight way and of the way to its right. Everybody keeps right, so two who meet pass each other. */
private val ROUND = listOf(Vec2(0.7, 0.7), Vec2(0.0, 1.0), Vec2(-0.5, 0.8))

/**
 * Whoever keeps his place lets nobody else stand there. Prisoners and civilians may stand in a door for good,
 * so they keep none, except from a man in a fight, who finds another place.
 */
private class Near(val at: Vec2, val alive: Boolean, val keeps: Boolean, val pace: Vec2)

private fun near(world: World, foe: Foe, reach: Double): List<Near> = buildList {
    val from = foe.pos
    val fighting = Fighting.of(world)
    val fights = fighting.fighters[foe.id]?.plan != null
    fun reaches(at: Vec2) = abs(at.x - from.x) < reach && abs(at.y - from.y) < reach
    fun meets(raised: Double) = abs(raised - foe.raised) < FLOOR_METRES
    for (other in world.foes) if (other !== foe && reaches(other.pos) && meets(other.raised)) {
        val alive = other.hp > 0
        // Whoever has arrived stands, whatever his last step was.
        val walks = alive && other.velocity != STILL && fighting[other].route.goal.let { it != null && distance(other.pos, it) > THERE_METRES }
        add(Near(other.pos, alive, keeps = alive && (fights || !other.surrendered) && !walks, if (walks) other.velocity else STILL))
    }
    // Civilians are always on the ground.
    if (meets(0.0)) for (civilian in world.civilians) if (reaches(civilian.pos)) add(Near(civilian.pos, alive = true, keeps = fights, STILL))
    if (reaches(world.soldier.pos) && meets(world.soldier.raised)) add(Near(world.soldier.pos, alive = true, keeps = true, STILL))
}

/** Whether somebody stands so near to this place that nobody else can stand there. */
private fun isTaken(world: World, foe: Foe, at: Vec2) =
    near(world, foe, distance(foe.pos, at) + APART_METRES).any { it.keeps && distance(it.at, at) < APART_METRES }

/** Whether a prisoner or a civilian stands on his goal and he is already beside them. He does not wait for them to go. */
private fun meetsHarmless(who: List<Near>, foe: Foe, goal: Vec2) =
    distance(foe.pos, goal) < 2 * APART_METRES && who.any { it.alive && !it.keeps && distance(it.at, goal) < APART_METRES }

/** Whether he is as near to a place as others let him come. Those who stand round it can keep him a little farther off. */
internal fun isKeptFrom(world: World, foe: Foe, at: Vec2, route: Route): Boolean {
    val close = if (route.crowded > SQUEEZE_TICKS) CROWD_METRES + (route.crowded - SQUEEZE_TICKS) / TICKS_PER_SECOND.toDouble() else 2 * APART_METRES
    return route.crowded > MAKE_WAY_TICKS && distance(foe.pos, at) < close && isTaken(world, foe, at)
}

/**
 * Corrects the step that a man has just made from one place towards the next corner of his way, so that he goes round others
 * or waits for them. He may always step away from somebody. The dead he goes round only where there is room.
 */
internal fun keepApart(world: World, foe: Foe, from: Vec2, raised: Double, corner: Vec2, route: Route) {
    val to = foe.pos
    val step = distance(from, to)
    if (step == 0.0) return
    val others = near(world, foe, APART_METRES + 2 * step)
    fun inWay(at: Vec2, who: List<Near>) = who.any { distance(it.at, at) < APART_METRES && distance(it.at, at) < distance(it.at, from) }
    if (!inWay(to, others)) {
        route.crowded = if (others.isEmpty()) 0 else max(0, route.crowded - 1)
        if (others.isEmpty()) route.leftward = false
        return
    }
    val living = others.filter { it.alive }
    route.crowded++
    val ahead = (to - from) * (1 / step)
    val goal = checkNotNull(route.goal)
    val patience = if (meetsHarmless(others, foe, goal)) MAKE_WAY_TICKS else SQUEEZE_TICKS
    // He lets those go first who go the same way, or two of one pace would walk on inside each other.
    val leaders = others.filter { it.pace.x * ahead.x + it.pace.y * ahead.y > 0.0 }
    if (route.crowded > patience && !isTaken(world, foe, goal) && !inWay(to, leaders)) return
    val right = Vec2(-ahead.y, ahead.x)
    // Past those who walk he keeps right, as they do.
    if (living.any { it.pace != STILL }) route.leftward = false
    for (left in listOf(route.leftward, !route.leftward)) for (way in ROUND) {
        val side = if (left) -1.0 else 1.0
        val move = Vec2(ahead.x * way.x + right.x * way.y * side, ahead.y * way.x + right.y * way.y * side)
        val moved = slide(world, from, move * step, raised)
        val end = moved.end
        // He keeps his way: from there he must still see the corner.
        if (distance(from, end) < step / 2 || inWay(end, others) || !isFree(world, foe, end, corner)) continue
        route.leftward = left
        return moveTo(foe, from, end, moved.raised)
    }
    if (inWay(to, living)) moveTo(foe, from, from, raised)
}

private fun moveTo(foe: Foe, from: Vec2, end: Vec2, raised: Double) {
    foe.pos = end
    foe.raised = raised
    foe.velocity = (end - from) * TICKS_PER_SECOND.toDouble()
}

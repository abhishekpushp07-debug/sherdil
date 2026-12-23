package app.sherdil.ai.fight

import app.sherdil.ai.minds.Walk
import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.hostile
import app.sherdil.rules.lit
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import app.sherdil.rules.visionRange
import kotlin.math.PI
import kotlin.math.min

/** He lies flat for 1 to 2 s and then runs for at most 2.5 s. */
private const val FLAT = TICKS_PER_SECOND
private const val RUN = 5 * TICKS_PER_SECOND / 4

/** He waits for a reload that ends this soon before he gets up. */
private const val RELOAD_TICKS = 2 * TICKS_PER_SECOND

/** In cover he stays down for 3 to 5 s before he goes on. */
private const val REST = 3 * TICKS_PER_SECOND
private const val REST_SPREAD = 2 * TICKS_PER_SECOND

/** He goes on to a place no farther than this many seconds, which brings him nearer by at least so many metres. */
private const val LONGEST_RUN = 4.0
private const val NEARER_METRES = 3.0

/** Somebody this close covers him while he runs, unless he runs as well. */
private const val COVERING_METRES = 15.0

/** A man closer than this to one who runs lets him go first, for a while. */
private const val MATE_METRES = 10.0
private const val MATE_TICKS = 3 * TICKS_PER_SECOND

/** What he can reach with about three runs. Cover, or a place to fire from, that is farther away is out of his reach. */
private const val REACH_METRES = 30.0

/** He looks at no more pieces than this. */
private const val FAR_PIECES = 8

/** Never quite up to the place he heard. */
private const val PRESS_SHARE = 0.8

private val TOWARDS = doubleArrayOf(PI / 6, -PI / 6, PI / 3, -PI / 3, 0.0)
private val AWAY = doubleArrayOf(0.0, PI / 6, -PI / 6, PI / 3, -PI / 3, PI / 2, -PI / 2)

/**
 * What a man does under shots from beyond his sight. Without cover he lies flat for a moment, or runs to a place. In cover
 * he only waits for his next move, and a run from there is an ordinary run to cover.
 */
internal data class Dash(
    val runs: Boolean,
    /** What is left of it. Below zero he waits for his mate. */
    val ticks: Int,
    /** Where he runs to, or goes on to with his next run. */
    val to: Vec2? = null,
) {
    fun digest(into: Digest) = with(into) {
        add(runs)
        add(ticks)
        addOptional(to) { add(it) }
    }
}

/** From the shortest to twice as long. It differs from man to man and from time to time, and draws nothing from the world. */
private fun spread(world: World, foe: Foe, shortest: Int) = shortest + (foe.id * SPREAD_STEP + world.tick).mod(shortest + 1)

/** One tick between the shots. True while he runs. All he goes by is the place he heard. */
internal fun dash(world: World, fighting: Fighting, foe: Foe, threat: Vec2): Boolean {
    val fighter = fighting[foe]
    val old = fighter.dash ?: Dash(runs = false, spread(world, foe, FLAT))
    val left = old.copy(ticks = old.ticks - 1)
    if (old.runs && old.to != null) {
        val walk = followPath(world, foe, old.to, foe.kind.speed)
        val runs = walk == Walk.WALKING && left.ticks > 0
        // He keeps his goal until he is there or finds no way.
        fighter.dash = if (runs) left else Dash(runs = false, spread(world, foe, FLAT), old.to.takeIf { walk == Walk.WALKING })
        return runs
    }
    fighter.dash = when {
        left.ticks > 0 -> left
        // He would be up there with nothing to fire.
        fighting.gunOf(world, foe).rounds == 0 && (fighting.reloads[foe.id] ?: 0) in 1..RELOAD_TICKS -> left.copy(ticks = 1)
        left.ticks > -MATE_TICKS && letsGo(world, fighting, foe, left) -> left
        else -> next(world, fighting, foe, threat, old.to) ?: Dash(runs = false, spread(world, foe, FLAT))
    }
    return false
}

/** Whether a man close to him runs, or has waited longer to run. The fight goes through the men in the order of their ids. */
private fun letsGo(world: World, fighting: Fighting, foe: Foe, own: Dash) = world.foes.any {
    val other = fighting.fighters[it.id]?.takeIf { mate -> mate.plan?.spot == null }?.dash
    it.id != foe.id && it.hp > 0.0 && other != null && distance(it.pos, foe.pos) < MATE_METRES && (other.runs || other.ticks <= own.ticks)
}

/**
 * Where he runs next: to the nearest cover, or towards the soldier until he can see and hit him. When neither is within his
 * reach he only leaves the light, because a man who lies still far away is hardly ever hit. Null when he stays.
 */
private fun next(world: World, fighting: Fighting, foe: Foe, threat: Vec2, goal: Vec2?): Dash? {
    val ticks = spread(world, foe, RUN)
    val claimed = claimed(world, foe)
    if (goal != null && hides(world, goal, threat) && claimed.leave(goal)) return Dash(runs = true, ticks, goal)
    farCover(world, fighting, foe, threat)?.let { return Dash(runs = true, ticks, it) }
    val metres = distance(foe.pos, threat)
    val nears = metres - REACH_METRES <= min(fighting.gunOf(world, foe).weapon.bestRange, visionRange(world, foe, threat))
    if (!nears && !world.lit(foe.pos)) return null
    val run = foe.kind.speed * ticks / TICKS_PER_SECOND
    val length = if (nears) min(run, metres * PRESS_SHARE) else run
    val ahead = headingOf(threat - foe.pos) + if (nears) 0.0 else PI
    val side = if (foe.id % 2 == 0L) 1 else -1
    val grid = gridOf(world)
    val places = listOf(length, length / 2).flatMap { far -> (if (nears) TOWARDS else AWAY).map { foe.pos + forward(ahead + it * side) * far } }
        .filter { grid.clear(foe.pos, it) && claimed.leave(it) }
    val to = places.firstOrNull { !world.lit(it) } ?: places.firstOrNull() ?: return null
    return Dash(runs = true, ticks, to)
}

/** The place behind the nearest piece that hides him, if that is nearer than the soldier. */
private fun farCover(world: World, fighting: Fighting, foe: Foe, threat: Vec2): Vec2? {
    val most = min(REACH_METRES, distance(foe.pos, threat))
    val pieces = world.cover.filter { it.shape.gapTo(foe.pos) < most }.sortedBy { it.shape.gapTo(foe.pos) }.take(FAR_PIECES)
    fighting.owed += pieces.size * NODES_PER_PIECE
    return pieces.firstNotNullOfOrNull { piece -> spotsBehind(world, foe, threat, piece).firstOrNull { isGood(world, foe, threat, it) } }?.at
}

/**
 * One tick in cover between the shots. From time to time he looks for the next cover on the way to the place he heard, and he
 * goes there while a mate nearby is down or fires. A man alone goes too.
 */
internal fun moveUp(world: World, fighting: Fighting, foe: Foe, threat: Vec2) {
    val fighter = fighting[foe]
    val old = fighter.dash?.takeIf { !it.runs } ?: Dash(runs = false, REST + (foe.id * SPREAD_STEP + world.tick).mod(REST_SPREAD + 1))
    fighter.dash = old.copy(ticks = old.ticks - 1)
    if (old.ticks > 1 || fighter.holds || fighting.gunOf(world, foe).rounds == 0) return
    val mates = world.foes.filter { it.id != foe.id && it.hostile && distance(it.pos, foe.pos) < COVERING_METRES }
    val run = mates.count { fighting.fighters[it.id]?.run { plan?.step == Step.RUN || dash?.runs == true } == true }
    if (mates.isNotEmpty() && run == mates.size || !fighting.mayLook(world, foe)) return
    fighter.dash = null
    nextSpot(world, foe, threat, LONGEST_RUN, NEARER_METRES) { fighting.owed += it }?.let { fighter.spot = it }
}

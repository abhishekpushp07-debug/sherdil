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
import app.sherdil.rules.lit
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.math.min

/** He lies flat for 1 to 2 s and then runs for 2 to 4 s. */
private const val FLAT = TICKS_PER_SECOND
private const val RUN = 2 * TICKS_PER_SECOND

/** A man closer than this to one who runs lets him go first, for a while. */
private const val MATE_METRES = 10.0
private const val MATE_TICKS = TICKS_PER_SECOND

/** He runs to cover within this many metres, and looks at no more pieces than this. */
private const val FAR_COVER_METRES = 60.0
private const val FAR_PIECES = 8

/** Up to here his gun reaches the place he heard, so he goes there. From farther away he falls back. */
private const val PRESS_METRES = 45.0

/** The soldier cannot hit him from here. */
private const val SAFE_METRES = 90.0

/** Never quite up to the place he heard. */
private const val PRESS_SHARE = 0.8

private val TOWARDS = doubleArrayOf(PI / 6, -PI / 6, PI / 3, -PI / 3, 0.0)
private val AWAY = doubleArrayOf(0.0, PI / 6, -PI / 6, PI / 3, -PI / 3, PI / 2, -PI / 2)

/** What a man without cover does under shots from beyond his sight: he lies flat for a moment, or runs to a place. */
internal data class Dash(
    val runs: Boolean,
    /** What is left of it. Below zero he waits for his mate. */
    val ticks: Int,
    val to: Vec2? = null,
    /** He is on his way to cover or falls back, and does not turn round as soon as the shots stop. */
    val back: Boolean = false,
) {
    fun digest(into: Digest) = with(into) {
        add(runs)
        add(ticks)
        addOptional(to) { add(it) }
        add(back)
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
        val walks = followPath(world, foe, old.to, foe.kind.speed) == Walk.WALKING && left.ticks > 0
        fighter.dash = if (walks) left else Dash(runs = false, spread(world, foe, FLAT), back = old.back)
        return walks
    }
    val waits = left.ticks > 0 || left.ticks > -MATE_TICKS && world.foes.any {
        it.id != foe.id && it.hp > 0.0 && fighting.fighters[it.id]?.dash?.runs == true && distance(it.pos, foe.pos) < MATE_METRES
    }
    fighter.dash = if (waits) left else next(world, fighting, foe, threat) ?: Dash(runs = false, spread(world, foe, FLAT), back = old.back)
    return false
}

/** Where he runs next: to the nearest cover, however far, or towards the soldier if his gun reaches, or else away from him. */
private fun next(world: World, fighting: Fighting, foe: Foe, threat: Vec2): Dash? {
    val ticks = spread(world, foe, RUN)
    farCover(world, fighting, foe, threat)?.let { return Dash(runs = true, ticks, it, back = true) }
    val metres = distance(foe.pos, threat)
    if (metres >= SAFE_METRES) return null
    val back = metres > PRESS_METRES
    val run = foe.kind.speed * ticks / TICKS_PER_SECOND
    val length = if (back) run else min(run, metres * PRESS_SHARE)
    val ahead = headingOf(threat - foe.pos) + if (back) PI else 0.0
    val side = if (foe.id % 2 == 0L) 1 else -1
    val grid = gridOf(world)
    val places = listOf(length, length / 2).flatMap { far -> (if (back) AWAY else TOWARDS).map { foe.pos + forward(ahead + it * side) * far } }
        .filter { grid.clear(foe.pos, it) }
    val to = places.firstOrNull { !world.lit(it) } ?: places.firstOrNull() ?: return null
    return Dash(runs = true, ticks, to, back)
}

/** The place behind the nearest piece that hides him, if that is nearer than the soldier. */
private fun farCover(world: World, fighting: Fighting, foe: Foe, threat: Vec2): Vec2? {
    val most = min(FAR_COVER_METRES, distance(foe.pos, threat))
    val pieces = world.cover.filter { it.shape.gapTo(foe.pos) < most }.sortedBy { it.shape.gapTo(foe.pos) }.take(FAR_PIECES)
    fighting.owed += pieces.size * NODES_PER_PIECE
    return pieces.firstNotNullOfOrNull { piece -> spotsBehind(world, foe, threat, piece).firstOrNull { isGood(world, foe, threat, it) } }?.at
}

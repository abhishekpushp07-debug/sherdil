package app.sherdil.ai.pressure

import app.sherdil.rules.Digest
import app.sherdil.rules.Guard
import app.sherdil.rules.Stance
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.guard

/** He may be up this long, and move this many metres, and still count as the man who stays behind his cover. */
private const val PEEK_TICKS = TICKS_PER_SECOND / 2
internal const val SAME_PLACE = 2.0

/** One spell of the soldier behind his cover: where he ducked, from which tick, and the last tick he was down. */
internal data class Spell(val at: Vec2, val since: Long, val lastDown: Long) {
    fun digest(into: Digest) = with(into) {
        add(at)
        add(since)
        add(lastDown)
    }
}

/** Completed ticks for which the soldier has stayed ducked in one place. A quick peek counts as staying. */
fun duckedTicks(world: World): Long = Pressure.of(world).spell?.let { world.tick - it.since } ?: 0

internal fun countDucked(world: World) {
    val pressure = Pressure.of(world)
    val soldier = world.soldier
    // Low beside cover he is as safe as with the button held, so he may not escape what follows either.
    val down = soldier.guard == Guard.DUCKED ||
        soldier.stance != Stance.STAND && world.cover.any { it.shape.metresTo(soldier.pos) <= BESIDE }
    val spell = pressure.spell?.takeIf { distance(it.at, soldier.pos) <= SAME_PLACE }
    pressure.spell = if (down) spell?.copy(lastDown = world.tick) ?: Spell(soldier.pos, since = world.tick, lastDown = world.tick)
    else spell?.takeIf { world.tick - it.lastDown <= PEEK_TICKS }
}

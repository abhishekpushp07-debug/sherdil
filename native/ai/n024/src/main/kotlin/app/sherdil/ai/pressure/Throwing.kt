package app.sherdil.ai.pressure

import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.startTell
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Rng
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.hostile

/** The soldier may stay ducked this long before somebody does something about it. */
private const val PATIENCE_TICKS = 6L * TICKS_PER_SECOND

/** From the start of one throw to the start of the next, whoever throws. */
private const val PAUSE_TICKS = 8L * TICKS_PER_SECOND
private const val WIND_UP_SECONDS = 1.2
private const val THROW_METRES = 30.0

/** One rifleman in four has a grenade. */
private const val RIFLEMAN_CHANCE = 0.25

/** Spreads the ids of one run far apart, so neighbours do not draw alike. */
private const val SPREAD = 0x9e3779b1L

/** Grenades this foe still carries. What he came with follows from the seed and his id, so nothing in a fight can change it. */
fun grenadesLeft(world: World, foe: Foe) = when (foe.kind) {
    FoeKind.GOLABAAZ -> 3
    FoeKind.BANDOOKCHI -> if (Rng(world.seed + foe.id * SPREAD).next() < RIFLEMAN_CHANCE) 1 else 0
    else -> 0
}

/** Where a man who fights the soldier last saw him. Null for everyone who is not in the fight. */
internal fun quarry(world: World, foe: Foe): Vec2? {
    val sense = Senses.of(world)[foe]
    if (!foe.hostile || sense.far) return null
    val state = Minds.of(world)[foe].state
    return if (state is State.Combat || state is State.Lost) sense.lastSeen else null
}

/** When the soldier stays ducked too long, the nearest man with a grenade who knows the place throws it there. */
internal fun flushOut(world: World) {
    val pressure = Pressure.of(world)
    val spell = pressure.spell ?: return
    if (pressure.hold || world.tick - spell.since < PATIENCE_TICKS) return
    if (pressure.lastThrow?.let { world.tick - it < PAUSE_TICKS } == true) return

    fun reach(foe: Foe) = quarry(world, foe)?.takeIf { distance(it, spell.at) <= SAME_PLACE }?.let { distance(it, foe.pos) } ?: Double.MAX_VALUE
    world.foes.filter { grenadesLeft(world, it) > 0 && reach(it) <= THROW_METRES }
        .sortedWith(compareBy({ reach(it) }, { it.id }))
        .firstOrNull { startTell(world, it, Act.THROW, WIND_UP_SECONDS) } ?: return
    pressure.lastThrow = world.tick
}

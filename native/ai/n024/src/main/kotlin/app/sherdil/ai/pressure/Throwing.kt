package app.sherdil.ai.pressure

import app.sherdil.ai.fight.fighterOf
import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Acted
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.cancelTell
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.minds.startTell
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Event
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

/** A sighting this long before he ducked still tells where he is. */
private const val FRESH_TICKS = 1L * TICKS_PER_SECOND

/** From the start of one throw to the start of the next, whoever throws. */
private const val PAUSE_TICKS = 8L * TICKS_PER_SECOND
private const val WIND_UP_SECONDS = 1.2
private const val THROW_METRES = 30.0

/** From here or nearer his own blast could reach him. */
private const val LEAST_METRES = Frag.RADIUS + SCATTER

/** One rifleman in four has a grenade. */
private const val RIFLEMAN_CHANCE = 0.25

/** Spreads the ids of one run far apart, so neighbours do not draw alike. */
private const val SPREAD = 0x9e3779b1L

/** A foe whose arm goes back, and the place he throws at. */
internal data class WindUp(val by: Long, val target: Vec2)

/** Grenades this foe still carries. What he came with follows from the seed and his id, so nothing in a fight can change it. */
fun grenadesLeft(world: World, foe: Foe): Int {
    val brought = when (foe.kind) {
        FoeKind.GOLABAAZ -> 3
        FoeKind.BANDOOKCHI -> if (Rng(world.seed + foe.id * SPREAD).next() < RIFLEMAN_CHANCE) 1 else 0
        else -> 0
    }
    return brought - (Pressure.of(world).used[foe.id] ?: 0)
}

/**
 * Where a man in the fight last saw the soldier, also while he searches for him. Null for everyone who only suspects
 * something, gave up or is far away.
 */
internal fun quarry(world: World, foe: Foe): Vec2? {
    val state = Minds.of(world)[foe].state
    if (!takesPart(world, foe) || state is State.Routine || state is State.Suspicious) return null
    // A noise somewhere else can alarm a man who only glimpsed the soldier.
    return Senses.of(world)[foe].lastSeen?.takeIf { state !is State.Alert || distance(it, state.lastKnown) <= SAME_PLACE }
}

/** A man who is dead, gave up, runs for an exit or is far away has no part in the fight. */
private fun takesPart(world: World, foe: Foe) = foe.hostile && !Senses.of(world)[foe].far && !Minds.of(world)[foe].out

/**
 * Where he remembers the soldier, when that is where he ducked. A man who saw him there long before cannot know that he
 * is there now.
 */
internal fun ducksAt(world: World, foe: Foe, spell: Spell): Vec2? = quarry(world, foe)?.takeIf { place ->
    checkNotNull(Senses.of(world)[foe].lastSeenTick) >= spell.since - FRESH_TICKS && distance(place, spell.at) <= SAME_PLACE
}

/** The place at which he can throw. He throws over everything but a building. */
private fun throwTarget(world: World, foe: Foe, spell: Spell): Vec2? = ducksAt(world, foe, spell)?.takeIf { target ->
    val metres = distance(foe.pos, target)
    metres > LEAST_METRES && metres <= THROW_METRES && !buildingBetween(world, foe.pos, target)
}

/** When the soldier stays ducked too long, the nearest man with a grenade who knows the place throws it there. If there is none, two men go. */
internal fun flushOut(world: World) {
    val pressure = Pressure.of(world)
    val spell = pressure.spell ?: return
    if (pressure.hold || pressure.pushes.isNotEmpty() || world.tick - spell.since <= PATIENCE_TICKS) return
    val able = world.foes.filter { grenadesLeft(world, it) > 0 }.mapNotNull { foe -> throwTarget(world, foe, spell)?.let { foe to it } }
    if (able.isEmpty()) return push(world, spell)
    if (pressure.lastThrow?.let { world.tick - it < PAUSE_TICKS } == true) return
    for ((foe, target) in able.sortedWith(compareBy({ (foe, target) -> distance(foe.pos, target) }, { (foe, _) -> foe.id }))) {
        if (!startTell(world, foe, Act.THROW, WIND_UP_SECONDS)) continue
        pressure.lastThrow = world.tick
        pressure.windUp = WindUp(foe.id, target)
        return
    }
}

/** Neither his search nor his fight may use this man in the next tick. */
internal fun keep(world: World, foe: Foe) {
    mindOf(world, foe).taken = true
    fighterOf(world, foe).busy = true
}

/** An alarmed man who could throw waits where he is, and all the others search. The mark means nothing to a man in the fight. */
internal fun waitToThrow(world: World) {
    val pressure = Pressure.of(world)
    val spell = pressure.spell?.takeUnless { pressure.hold } ?: return
    for (foe in world.foes) {
        if (grenadesLeft(world, foe) > 0 && throwTarget(world, foe, spell) != null) mindOf(world, foe).taken = true
    }
}

/** A man whose arm is back stands still and does not fire. */
internal fun standStill(world: World) {
    val foe = Pressure.of(world).windUp?.let { world.foe(it.by) } ?: return
    keep(world, foe)
}

/** The grenade leaves his hand when the warning is over. A man who gives up, or is left far behind, keeps it. */
internal fun letGo(world: World) {
    val pressure = Pressure.of(world)
    val windUp = pressure.windUp ?: return
    val foe = world.foe(windUp.by)
    if (foe == null || !takesPart(world, foe)) {
        pressure.windUp = null
        foe?.let { cancelTell(world, it) }
    } else if (Acted(foe.id, Act.THROW) in world.events) {
        throwGrenade(world, foe.id, foe.pos, windUp.target)
        spend(pressure, foe.id)
    }
}

/** A hit before that, deadly or not, makes him drop it where he stands. */
internal fun fumble(world: World) {
    val pressure = Pressure.of(world)
    val foe = pressure.windUp?.let { world.foe(it.by) } ?: return
    if (world.events.none { it is Event.Hit && it.target == foe.id }) return
    cancelTell(world, foe)
    dropGrenade(world, foe.id, foe.pos)
    spend(pressure, foe.id)
}

private fun spend(pressure: Pressure, by: Long) {
    pressure.used[by] = (pressure.used[by] ?: 0) + 1
    pressure.windUp = null
}

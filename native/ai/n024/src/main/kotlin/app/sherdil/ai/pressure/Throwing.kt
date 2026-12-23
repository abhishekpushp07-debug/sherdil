package app.sherdil.ai.pressure

import app.sherdil.ai.fight.fighterOf
import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Acted
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.cancelTell
import app.sherdil.ai.minds.face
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
import app.sherdil.rules.gap
import app.sherdil.rules.headingOf
import app.sherdil.rules.hostile
import app.sherdil.rules.minus

/** The soldier may stay ducked this long before somebody does something about it. */
private const val PATIENCE_TICKS = 6L * TICKS_PER_SECOND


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

/** A foe whose arm goes back, and the place he throws at, on a floor how high. */
internal data class WindUp(val by: Long, val target: Vec2, val raised: Double = 0.0)

/** Grenades this foe still carries. What he came with follows from the seed and his id, so nothing in a fight can change it. */
fun grenadesLeft(world: World, foe: Foe): Int {
    val brought = when (foe.kind) {
        FoeKind.GOLABAAZ -> 3
        FoeKind.BANDOOKCHI -> if (Rng(world.seed + foe.id * SPREAD).next() < RIFLEMAN_CHANCE) 1 else 0
        else -> 0
    }
    return brought - (Pressure.of(world).used[foe.id] ?: 0)
}

/** The newest place that a man in the fight knows, also while he searches. Null for everyone who has no part in it. */
internal fun quarry(world: World, foe: Foe): Known? = newest(world, foe)?.takeIf { known ->
    // No step or shout after a shot makes him forget where it came from.
    if (known == Pressure.of(world).shots[foe.id]) hunts(world, foe) else huntsWhereHeSaw(world, foe, known.at)
}

/** Whether he is after a soldier he saw at this place. A noise somewhere else can alarm a man who only glimpsed him. */
internal fun huntsWhereHeSaw(world: World, foe: Foe, place: Vec2): Boolean {
    val state = Minds.of(world)[foe].state
    return hunts(world, foe) && (state !is State.Alert || distance(place, state.lastKnown) <= SAME_PLACE)
}

/** He is after nobody when he only suspects something, gave up or is far away. */
private fun hunts(world: World, foe: Foe) = takesPart(world, foe) && isAlarmed(world, foe)

internal fun isAlarmed(world: World, foe: Foe) = Minds.of(world)[foe].state.let { it !is State.Routine && it !is State.Suspicious }

/** A man who is dead, gave up, runs for an exit, fell back or is far away has no part in the fight. */
private fun takesPart(world: World, foe: Foe) = canFight(world, foe) && foe.id !in Pressure.of(world).hurt

internal fun canFight(world: World, foe: Foe) = foe.hostile && !Senses.of(world)[foe].far && !Minds.of(world)[foe].out

/** The newest place he knows, when cover lies beside it. He cannot know whether the soldier is still there. */
internal fun hideout(world: World, foe: Foe): Known? =
    quarry(world, foe)?.takeIf { known -> world.cover.any { it.shape.gap(known.at) <= BESIDE } }

/** Whether he has neither seen the soldier nor heard him fire for so long that he does something about it. */
internal fun isTired(world: World, known: Known) = world.tick - known.tick > PATIENCE_TICKS

/** The place at which he can throw. */
private fun throwTarget(world: World, foe: Foe): Known? = hideout(world, foe)?.takeIf { target ->
    val metres = distance(foe.pos, target.at)
    metres > LEAST_METRES && metres <= THROW_METRES && canFly(world, foe.pos, world.lies(foe.pos, foe.raised), target.at, target.raised)
}

/** When a man has lost sight of the soldier for too long, the nearest who can throws at that cover. If nobody can, two men go there. */
internal fun flushOut(world: World) {
    val pressure = Pressure.of(world)
    if (pressure.hold || pressure.pushes.isNotEmpty() || pressure.lastTry?.let { world.tick - it < PAUSE_TICKS } == true) return
    val able = world.foes.filter { grenadesLeft(world, it) > 0 }.mapNotNull { foe -> throwTarget(world, foe)?.let { foe to it } }
    if (able.isEmpty()) return push(world)
    val ready = able.filter { (_, target) -> isTired(world, target) }
    for ((foe, target) in ready.sortedWith(compareBy({ (foe, target) -> distance(foe.pos, target.at) }, { (foe, _) -> foe.id }))) {
        if (!startTell(world, foe, Act.THROW, WIND_UP_SECONDS)) continue
        pressure.lastTry = world.tick
        pressure.windUp = WindUp(foe.id, target.at, target.raised)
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
    for (foe in world.foes) {
        val waits = !pressure.hold && grenadesLeft(world, foe) > 0 && throwTarget(world, foe) != null
        // Nor does he go there before his own grenade has burst. From one he dropped he may walk away.
        if (waits || pressure.live.any { it.by == foe.id && distance(it.landing, foe.pos) >= Frag.RADIUS }) mindOf(world, foe).taken = true
    }
}

/** A man whose arm is back stands still, does not fire and turns to where he will throw. */
internal fun standStill(world: World) {
    val windUp = Pressure.of(world).windUp ?: return
    val foe = world.foe(windUp.by) ?: return
    keep(world, foe)
    face(world, foe, headingOf(windUp.target - foe.pos))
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
        throwGrenade(world, foe.id, foe.pos, windUp.target, world.lies(foe.pos, foe.raised), windUp.raised)
        spend(pressure, foe.id)
    }
}

/** A hit before that, deadly or not, makes him drop it where he stands. */
internal fun fumble(world: World) {
    val pressure = Pressure.of(world)
    val foe = pressure.windUp?.let { world.foe(it.by) } ?: return
    if (world.events.none { it is Event.Hit && it.target == foe.id }) return
    cancelTell(world, foe)
    dropGrenade(world, foe.id, foe.pos, foe.raised)
    spend(pressure, foe.id)
}

private fun spend(pressure: Pressure, by: Long) {
    pressure.used[by] = (pressure.used[by] ?: 0) + 1
    pressure.windUp = null
}

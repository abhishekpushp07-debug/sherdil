package app.sherdil.firstnight

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.n026.breakOff
import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.senses.raise
import app.sherdil.ai.squads.fairPoint
import app.sherdil.ai.squads.formSquad
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Shape
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.hostile
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.max

const val HUT_HEALTH = 100
private const val HUT_LOSS = 4
private const val HUT_METRES = 4.0

internal val FLARE_TICKS = ticks(20)

/** Metres. Loud enough to notice, and not so loud that it alarms anyone. */
private const val FLARE_NOISE = 20.0
private const val ROOM_TO_STAND = 1.0
private const val SECOND_ROW_METRES = 2.0
private const val BURNERS = 2
private const val GUARD_METRES = 3.0

/** More than the elbow room of a post in N022, or the second man would be sent to the ground beside his place. */
private const val ROW_METRES = 0.9

/** So long after the last man was near or did harm the warning is over. It must not flicker when they duck for a moment. */
private val WARNING_STAYS = ticks(5)

/** Metres to his place at the hut. At a run he needs about ten seconds for them. */
private const val WARNING_METRES = 45.0

/** A blocked group looks for another way in after this long. */
private val PATIENCE = ticks(10)

/** One tick of the attack: men arrive and advance, the hut suffers, and the clock runs out. */
internal fun Night.attack(world: World) {
    val since = (world.tick - checkNotNull(pressure)).toInt()
    if (since == 0) {
        // It goes up after everyone has looked, so the first tick they see by it is the next one.
        world.addLight(Vec2(defend.flare.x, defend.flare.y), defend.flare.r, FLARE_TICKS + 1)
        world.events += NightEvent.FlareUp
        startle(world)
    }
    if (since == FLARE_TICKS) burnOut(world)
    for (probe in defend.probes) if (since >= probe.enters) send(world, probe, since)
    // Whoever gave up or runs away has given up the attack too.
    val minds = Minds.of(world)
    val burning = world.foes.filter { it.hostile && !minds[it].out && isAtHut(it.pos) }
    hutLoss += burning.size
    warn(world, burning)
    if (hutHealth <= 0.0) {
        world.status = Status.LOST
        world.events += NightEvent.HutBurnt
    } else if (since >= ticks(defend.seconds)) {
        // An open mark keeps the post in danger only as long as somebody still attacks.
        if (ready || defend.probes.none { probe -> probe.men.any { stillAttacks(world, it.id) } }) {
            postHeld = true
            givenOrders.clear()
            endWarning(world)
        } else if (since == ticks(defend.seconds)) world.events += NightEvent.MarkOpen
    }
}

/** The player hears and reads that men come to burn the hut, and that it burns. */
private fun Night.warn(world: World, burning: List<Foe>) {
    val coming = world.foes.filter { foe -> orders[foe.id].let { it != null && isAtHut(it) && distance(foe.pos, it) <= WARNING_METRES && isOnHisWay(world, foe, it) } }
    if (burning.isNotEmpty() && burningAt == null) {
        burningAt = burning.first().pos
        world.events += NightEvent.HutBurning(burning.map { it.id })
    } else if (coming.isNotEmpty() && warnedAt == null) world.events += NightEvent.HutThreatened(coming.map { it.id })
    if (burning.isNotEmpty() || coming.isNotEmpty()) warnedAt = world.tick
    else if (warnedAt.let { it != null && world.tick - it >= WARNING_STAYS }) endWarning(world)
}

private fun Night.endWarning(world: World) {
    if (warnedAt == null) return
    warnedAt = null
    burningAt = null
    world.events += NightEvent.HutSafe
}

/** He has come, and has not fallen, given up or run away. */
private fun stillAttacks(world: World, id: Long): Boolean {
    val foe = world.foe(id) ?: return false
    return foe.hostile && !Minds.of(world)[foe].out
}

/**
 * The post is safe, so the groups turn back the way they came. Whoever is in a fight with the soldier, or has just lost
 * sight of him, first ends that.
 */
internal fun Night.callOff(world: World) {
    val leaving = defend.probes.flatMap { it.men }.filter { man ->
        stillAttacks(world, man.id) && Minds.of(world)[world.foe(man.id)!!].state.let { it !is State.Combat && it !is State.Lost }
    }
    if (leaving.isEmpty()) return
    for (man in leaving) breakOff(world, world.foe(man.id)!!, man.pos)
    world.events += NightEvent.BrokeOff(leaving.map { it.id })
}

/** The light goes and the fence falls on the same tick. Someone may have broken the fence before. */
private fun Night.burnOut(world: World) {
    if (world.cover.none { it.id == defend.fence }) return
    world.removeCover(defend.fence)
    world.events += Event.CoverBroken(defend.fence)
}

/** What is left of the light, which everyone sees by. */
internal fun Night.flareTicks(world: World) = if (pressure == null) 0 else world.ticksLeft(pressure, FLARE_TICKS)

/** The armed men of the west group in the flare who do not run away. The map shows them even where he cannot see them himself. */
fun shownByFlare(world: World): List<Long> = with(Night.of(world)) {
    if (flareTicks(world) == 0) return emptyList()
    val west = defend.probes.first { probe -> probe.men.any { it.id == collect.scout } }.men.map { it.id }
    world.foes.filter { it.id in west && it.hostile && !it.leaving && it.pos in defend.flare }.map { it.id }
}

/**
 * The flare tells the guards that something is wrong, but not where he is, so each of them looks round at his own place.
 * Nobody who attacks has come yet, so none of them is held up.
 */
private fun startle(world: World) {
    for (foe in world.foes) {
        val mind = mindOf(world, foe)
        if (!foe.hostile || mind.out || mind.state != State.Routine) continue
        Senses.of(world)[foe].heard = Heard(foe.pos, world.tick, FLARE_NOISE, blur = 0.0)
        raise(world, foe, Notice.SUSPICIOUS, foe.pos)
    }
}

/** The places where this group may come in at an entry. Behind those of its men lies a second row, 2 m farther in. */
internal fun Probe.placesAt(entry: Probe): List<Vec2> {
    val row = entry.men.map { it.pos }
    val second = row.map { at -> (goal - at).let { way -> at + way * (SECOND_ROW_METRES / way.length) } }
    return row + second.filter { at -> row.all { distance(it, at) >= ROOM_TO_STAND } }
}

private fun Night.send(world: World, probe: Probe, since: Int) {
    val goal = when {
        since >= probe.advances -> probe.goal
        since >= FLARE_TICKS -> probe.hide
        else -> probe.wait
    }
    if (probe.men.none { it.id in orders }) {
        val mayReroute = since >= max(probe.enters + PATIENCE, probe.advances)
        // They come all together or not at all, because a squad takes nobody in later.
        val places = (listOf(probe) + if (mayReroute) defend.probes else emptyList())
            .map { entry -> probe.placesAt(entry).filter { mayEnter(world, it) } }.find { it.size >= probe.men.size } ?: return
        for ((man, at) in probe.men zip places) {
            world.foes += Foe(man.id, man.kind, at, man.kind.hp, man.routine).also { it.heading = headingOf(goal - at) }
            world.events += NightEvent.Entered(man.id)
        }
        formSquad(world, probe.men.map { it.id })
    }
    val first = if (goal == probe.goal) burners(world, probe) else probe.men.map { it.id }
    if (goal == probe.goal && first.any { id -> orders[id]?.let(::isAtHut) != true }) world.events += NightEvent.BurnersSent(first)
    probe.men.forEachIndexed { index, man ->
        if (world.foes.none { it.id == man.id }) return@forEachIndexed
        givenOrders[man.id] = postOf(probe, index, isBurner = man.id in first, goal)
    }
}

/** Where the man with this number in his group is sent. */
internal fun Night.postOf(probe: Probe, index: Int, isBurner: Boolean, goal: Vec2 = probe.goal) =
    beside(goal, index - (probe.men.size - 1) / 2.0, if (isBurner) 0.0 else GUARD_METRES)

/**
 * Two men of a group burn the hut and the others guard them. Whoever is at it stays, and when he falls, gives up or runs
 * away the next one moves up. A man who takes up arms again later finds his place taken and stands guard.
 */
private fun Night.burners(world: World, probe: Probe): List<Long> {
    val able = probe.men.map { it.id }.filter { stillAttacks(world, it) }
    return able.sortedByDescending { id -> orders[id]?.let(::isAtHut) ?: false }.take(BURNERS)
}

internal fun Night.sentToBurn(world: World) = orders.filter { (id, order) -> isAtHut(order) && stillAttacks(world, id) }.keys.toList()

/** Each man of a group has his own place in a row along the wall of the hut, and the guards stand behind that row. */
private fun Night.beside(goal: Vec2, places: Double, back: Double): Vec2 {
    val way = (goal - defend.hut.walls.nearest(goal)).let { it * (1 / it.length) }
    return goal + way * back + Vec2(-way.y, way.x) * (places * ROW_METRES)
}

/** The director's rule for a fair entry, and a place that nobody stands on. */
private fun mayEnter(world: World, at: Vec2) =
    fairPoint(world, at) && world.foes.none { it.hp > 0.0 && distance(it.pos, at) < ROOM_TO_STAND }

/** Near enough to do the hut harm. */
internal fun Night.isAtHut(at: Vec2) = metresFrom(defend.hut.walls, at) <= HUT_METRES

/** A post at the hut or around it. Its man keeps his back to the hut. */
internal fun Night.isAround(at: Vec2) = metresFrom(defend.hut.walls, at) <= HUT_METRES + GUARD_METRES

private fun metresFrom(box: Shape.Box, at: Vec2) = distance(at, box.nearest(at))

internal fun Shape.Box.nearest(to: Vec2) = Vec2(to.x.coerceIn(x, x + w), to.y.coerceIn(y, y + h))

/** The hut loses health for each tick that each man stands beside it. Whole numbers keep the last tick exact. */
val Night.hutHealth get() = max(0.0, HUT_HEALTH - hutLoss * HUT_LOSS / ticks(1).toDouble())

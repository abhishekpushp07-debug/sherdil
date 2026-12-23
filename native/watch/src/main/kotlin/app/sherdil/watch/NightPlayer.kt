package app.sherdil.watch

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Tell
import app.sherdil.firstnight.ARMOURY_DOOR
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.SpotState
import app.sherdil.firstnight.Step
import app.sherdil.rules.Action
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Rng
import app.sherdil.rules.Slot
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.length
import app.sherdil.rules.minus
import kotlin.math.max

private val SPOTS = FirstNight.mission.steps.firstNotNullOf { it as? Step.Plant }.spots
private val TRENCH = Vec2(84.0, 114.3)

/**
 * The test players of the breaker, copied so that a film shows the very night that was measured. He shoots the guards, takes
 * what the armoury has, places both devices and holds the trench. When a man takes aim at him he ducks after a while of his own.
 */
fun nightPlayer(attempt: Attempt, seed: Long, waits: Boolean): Sequence<Input> = sequence {
    val me = Hands(attempt)
    clearYard(me)
    go(me, Vec2(54.3, 91.2))
    // Bent low he pushes the door of the armoury, and nobody hears it.
    for (tick in 1..TICKS_PER_SECOND) if (me.world.cover.any { it.id == ARMOURY_DOOR }) yield(Input(my = 1.0, stance = Stance.CROUCH))
    for (id in listOf(306L, 301L, 302L, 303L, 304L)) fetch(me, id)
    for (id in listOf(307L, 308L)) go(me, placeOf(id))
    for ((index, spot) in SPOTS.withIndex()) if (me.screen.devices > 0) {
        go(me, spot.at)
        for (tick in 1..600) {
            if (me.screen.spots[index] != SpotState.EMPTY) break
            yield(Input(take = spot.id.takeIf { me.screen.button == it }))
        }
        yield(Input())
    }
    fetch(me, 316)
    for (id in listOf(317L, 313L)) go(me, placeOf(id))
    go(me, TRENCH)
    holdTrench(me, Rng(seed * 77 + if (waits) 4 else 1), waits)
}

private fun placeOf(item: Long) = FirstNight.mission.scenario.items.first { it.id == item }.pos

/** What he knows: the screen, his own body and the men he sees. */
private class Hands(private val attempt: Attempt) {
    val world get() = attempt.world
    /** An open door is another way. */
    private val grid get() = gridOf(world)
    val screen get() = attempt.view()
    val at get() = world.soldier.pos
    val playing get() = world.status == Status.PLAYING
    val empty get() = (world.soldier.gun?.rounds ?: 0) == 0
    val spare get() = world.soldier.gun?.weapon?.calibre?.let { world.soldier.ammo[it] } ?: 0
    val reloading get() = world.soldier.action is Action.Reload
    val otherGun get() = Slot.entries.find { it != world.soldier.hand && (world.soldier[it]?.rounds ?: 0) > 0 }
    val enemies get() = world.visible.mapNotNull(world::foe).filter { it.hp > 0 }
    fun way(to: Vec2) = findPath(grid, at, to)?.points.orEmpty().drop(1) + to
}

private suspend fun SequenceScope<Input>.go(me: Hands, to: Vec2) {
    for (corner in me.way(to)) for (tick in 1..900) {
        val way = corner - me.at
        if (way.length < 0.15) break
        // The stick eases off for the last step.
        val push = minOf(1.0, way.length * 5) / way.length
        yield(Input(mx = way.x * push, my = way.y * push))
    }
}

private suspend fun SequenceScope<Input>.fetch(me: Hands, item: Long) {
    if (me.world.items.none { it.id == item }) return
    go(me, placeOf(item))
    yield(Input())
    yield(Input(take = item))
    yield(Input())
}

private suspend fun SequenceScope<Input>.clearYard(me: Hands) {
    go(me, Vec2(84.0, 116.3))
    for (tick in 1..40 * TICKS_PER_SECOND) {
        if (tick > 8 * TICKS_PER_SECOND && me.enemies.isEmpty()) break
        yield(overTheTop(me))
    }
}

private fun overTheTop(me: Hands): Input {
    if (me.empty && me.spare == 0 && !me.reloading) return Input(aad = true, swap = me.otherGun)
    val close = me.enemies.any { it.aiming && distance(it.pos, me.at) < 30.0 }
    val quiet = (me.world.soldier.gun?.rounds ?: 0) <= 8 && me.enemies.none { distance(it.pos, me.at) < 40.0 }
    val duck = me.reloading || me.empty || close && me.world.tick % 60 < 25
    return Input(aad = duck, reload = (me.empty || quiet) && !me.reloading && me.spare > 0)
}

private suspend fun SequenceScope<Input>.holdTrench(me: Hands, rng: Rng, waits: Boolean) {
    val due = mutableListOf<Long>()
    var downUntil = 0L
    while (me.playing && me.screen.step is Step.Defend) {
        val world = me.world
        for (event in world.events) if (event is Tell && event.act == Act.SHOT && event.who in world.visible) due += world.tick + 6 + (rng.next() * 24).toInt()
        val hit = world.events.any { it is Event.Hit && it.target == world.soldier.id }
        if (due.removeAll { it <= world.tick } || hit) downUntil = max(downUntil, world.tick + 15 + (rng.next() * 45).toInt())
        val open = !waits || me.enemies.any { distance(it.pos, me.at) < 25.0 }
        yield(
            if (me.empty && me.spare == 0 && !me.reloading) Input(aad = true, swap = me.otherGun)
            else Input(holdFire = !open, aad = me.reloading || me.empty || world.tick < downUntil, reload = me.empty && !me.reloading && me.spare > 0),
        )
    }
}

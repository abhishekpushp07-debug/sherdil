package app.sherdil.firstnight

import app.sherdil.ai.n027.fairPoint
import app.sherdil.rules.Foe
import app.sherdil.rules.Shape
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.hostile
import app.sherdil.rules.minus
import kotlin.math.max

const val HUT_HEALTH = 100
private const val HUT_LOSS = 4
private const val HUT_METRES = 4.0

private const val ROOM_TO_STAND = 1.0

/** A blocked group looks for another way in after this long. */
private val PATIENCE = ticks(10)

/** One tick of the attack: men arrive and advance, the hut suffers, and the clock runs out. */
internal fun Night.attack(world: World) {
    val since = (world.tick - checkNotNull(pressure)).toInt()
    for (probe in defend.probes) if (since >= probe.enters) send(world, probe, since)
    hutLoss += world.foes.count { it.hostile && metresFrom(defend.hut.walls, it.pos) <= HUT_METRES }
    if (hutHealth <= 0.0) {
        world.status = Status.LOST
        world.events += NightEvent.HutBurnt
    } else if (since >= ticks(defend.seconds) && ready) postHeld = true
}

private fun Night.send(world: World, probe: Probe, since: Int) {
    val goal = if (since >= probe.advances) probe.goal else probe.wait
    val mayReroute = since >= max(probe.enters + PATIENCE, probe.advances)
    probe.men.forEachIndexed { index, man ->
        if (man.id !in orders) {
            val at = when {
                mayEnter(world, man.pos) -> man.pos
                mayReroute -> defend.probes.map { it.men[index % it.men.size].pos }.find { mayEnter(world, it) }
                else -> null
            } ?: return@forEachIndexed
            world.foes += Foe(man.id, man.kind, at, man.kind.hp, man.routine).also { it.heading = headingOf(goal - at) }
            world.events += NightEvent.Entered(man.id)
        }
        givenOrders[man.id] = goal
    }
}

/** The director's rule for a fair entry, and a place that nobody stands on. */
private fun mayEnter(world: World, at: Vec2) =
    fairPoint(world, at) && world.foes.none { it.hp > 0.0 && distance(it.pos, at) < ROOM_TO_STAND }

private fun metresFrom(box: Shape.Box, at: Vec2) =
    distance(at, Vec2(at.x.coerceIn(box.x, box.x + box.w), at.y.coerceIn(box.y, box.y + box.h)))

/** The hut loses health for each tick that each man stands beside it. Whole numbers keep the last tick exact. */
val Night.hutHealth get() = max(0.0, HUT_HEALTH - hutLoss * HUT_LOSS / ticks(1).toDouble())

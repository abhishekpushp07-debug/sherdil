package app.sherdil.firstnight

import app.sherdil.ai.minds.Minds
import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Hit
import app.sherdil.rules.Soldier
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.headingOf
import app.sherdil.rules.hostile
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.minus
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs

const val DEVICE = "claymore"

/** From design2/throwables.json. */
private const val CONE_METRES = 12.0
private const val HALF_CONE = PI / 6
private const val DAMAGE = 200.0

/** From design2/senses.json. */
private const val BLAST_NOISE = 150.0
private const val DEVICE_HEIGHT = 0.3

val Soldier.devices get() = bag.sumOf { if (it.itemId == DEVICE) it.count else 0 }

internal fun Soldier.spendDevice() {
    val stack = bag.first { it.itemId == DEVICE }
    stack.count--
    if (stack.count == 0) bag -= stack
}

/** An armed device goes off once, at the first man who still attacks in front of it, and catches everyone with him there. */
internal fun fireDevices(world: World) {
    val night = Night.of(world)
    val minds = Minds.of(world)
    night.plant.spots.forEachIndexed { index, spot ->
        if (night.spots[index] != SpotState.ARMED) return@forEachIndexed
        val caught = world.foes.filter { it.hostile && !minds[it].out && spot.faces(world, it) }
        if (caught.isEmpty()) return@forEachIndexed
        night.spotStates[index] = SpotState.SPENT
        world.events += NightEvent.DeviceFired(spot.id)
        for (foe in caught) applyHit(world, Hit(foe.id, DAMAGE, Cause.BLAST, spot.at, by = world.soldier.id))
        world.events += Event.Noise(spot.id, spot.at, BLAST_NOISE)
    }
}

private fun Spot.faces(world: World, foe: Foe) = distance(at, foe.pos) <= CONE_METRES &&
    abs(turn(heading, headingOf(foe.pos - at))) <= HALF_CONE &&
    lineOfSight(world, at, DEVICE_HEIGHT, foe.pos, foe.eyes)

package app.sherdil.firstnight

import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.headingOf
import app.sherdil.rules.hostile
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.minus
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max

/** From design2/throwables.json. */
private const val CONE_METRES = 12.0
private const val HALF_CONE = PI / 6
private const val DAMAGE = 200.0

/** From design2/senses.json. */
private const val BLAST_NOISE = 150.0
private const val DEVICE_HEIGHT = 0.3

/** An armed device goes off once, at the first armed man in front of it, and catches everyone with him there. */
internal fun fireDevices(world: World) {
    val night = Night.of(world)
    night.plant.spots.forEachIndexed { index, spot ->
        if (night.spots[index] != SpotState.ARMED) return@forEachIndexed
        val caught = world.foes.filter { it.hostile && spot.faces(world, it) }
        if (caught.isEmpty()) return@forEachIndexed
        night.spotStates[index] = SpotState.SPENT
        for (foe in caught) foe.hp = max(0.0, foe.hp - DAMAGE)
        world.events += NightEvent.DeviceFired(spot.id, caught.map { it.id })
        world.events += Event.Noise(spot.id, spot.at, BLAST_NOISE)
    }
}

private fun Spot.faces(world: World, foe: Foe) = distance(at, foe.pos) <= CONE_METRES &&
    abs(turn(heading, headingOf(foe.pos - at))) <= HALF_CONE &&
    lineOfSight(world, at, DEVICE_HEIGHT, foe.pos, foe.eyes)

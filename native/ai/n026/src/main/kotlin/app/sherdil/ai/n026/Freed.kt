package app.sherdil.ai.n026

import app.sherdil.rules.Event
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance

/** A freed person has reached shelter. */
data class Sheltered(val who: Long) : Event

/** Sends someone who was held to a safe place. He stays a civilian all the way. */
fun free(world: World, civilian: Long, shelter: Vec2) {
    if (world.civilians.any { it.id == civilian }) Morale.of(world).freed[civilian] = shelter
}

internal fun Morale.walkFreed(world: World, below: Below) {
    for ((id, shelter) in freed.toList()) {
        val person = world.civilians.find { it.id == id }
        if (person == null) {
            freed -= id
            continue
        }
        below.walk(world, person, shelter)
        if (distance(person.pos, shelter) > ARRIVED) continue
        freed -= id
        world.events += Sheltered(id)
    }
}

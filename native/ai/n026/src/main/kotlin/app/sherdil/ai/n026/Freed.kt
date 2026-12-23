package app.sherdil.ai.n026

import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.minus
import app.sherdil.rules.slide
import app.sherdil.rules.times
import kotlin.math.min

/** A freed person has reached shelter. */
data class Sheltered(val who: Long) : Event

/** Sends someone who was held to a safe place. He stays a civilian all the way. */
fun free(world: World, civilian: Long, shelter: Vec2) {
    if (world.civilians.any { it.id == civilian }) Morale.of(world).freed[civilian] = shelter
}

/** Metres per second. */
private const val RUN = 5.0

internal fun Morale.walkFreed(world: World) {
    for ((id, shelter) in freed.toList()) {
        val person = world.civilians.find { it.id == id }
        if (person == null) {
            freed -= id
            continue
        }
        // Without a way he waits where he is.
        nextCorner(world, person.pos, shelter)?.let { corner ->
            val left = distance(person.pos, corner)
            person.pos = slide(world, person.pos, (corner - person.pos) * min(RUN * DT / left, 1.0)).end
        }
        if (distance(person.pos, shelter) > ARRIVED) continue
        freed -= id
        world.events += Sheltered(id)
    }
}

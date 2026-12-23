package app.sherdil.ai.n026

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.rules.Civilian
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.minus
import app.sherdil.rules.slide
import app.sherdil.rules.times
import kotlin.math.min

/** A freed person has reached shelter. */
data class Sheltered(val who: Long) : Event

/** Where a freed person goes, the corners still before him, and from when on he may look for a way again. */
internal data class Errand(val shelter: Vec2, val corners: List<Vec2> = emptyList(), val nextTry: Long = 0)

/** Sends someone who was held to a safe place. He stays a civilian all the way. */
fun free(world: World, civilian: Long, shelter: Vec2) {
    if (world.civilians.any { it.id == civilian }) Morale.of(world).freed[civilian] = Errand(shelter)
}

/** Metres per second. */
private const val RUN = 5.0

/** Less than this in one tick is no progress. */
private const val HALTED = 0.001

internal fun Morale.walkFreed(world: World) {
    for ((id, errand) in freed.toList()) {
        val person = world.civilians.find { it.id == id }
        if (person == null) {
            freed -= id
            continue
        }
        val next = step(world, person, errand)
        if (distance(person.pos, errand.shelter) > ARRIVED) freed[id] = next
        else {
            freed -= id
            world.events += Sheltered(id)
        }
    }
}

/** One tick of his way. A search is dear, so he keeps the way he found until something stops him, and looks again at most once a second. */
private fun step(world: World, person: Civilian, errand: Errand): Errand {
    if (errand.corners.isEmpty()) {
        if (world.tick < errand.nextTry) return errand
        val way = findPath(gridOf(world), person.pos, errand.shelter)?.points?.drop(1).orEmpty()
        return errand.copy(corners = way, nextTry = world.tick + TICKS_PER_SECOND).let { if (way.isEmpty()) it else step(world, person, it) }
    }
    val from = person.pos
    val corner = errand.corners.first()
    val left = distance(from, corner)
    if (left > HALTED) person.pos = slide(world, from, (corner - from) * min(RUN * DT / left, 1.0)).end
    return when {
        distance(person.pos, corner) <= HALTED -> errand.copy(corners = errand.corners.drop(1))
        distance(person.pos, from) < HALTED -> errand.copy(corners = emptyList())
        else -> errand
    }
}

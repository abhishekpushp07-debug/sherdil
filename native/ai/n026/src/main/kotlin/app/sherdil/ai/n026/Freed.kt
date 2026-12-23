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

/** The longest anyone waits before he looks for a way again. */
private const val LONGEST_WAIT = 8L * TICKS_PER_SECOND

/** Where a freed person goes, the corners still before him, from when on he may look for a way again, and how long he waits after that look. */
internal data class Errand(
    val shelter: Vec2, val corners: List<Vec2> = emptyList(), val nextTry: Long = 0, val wait: Long = TICKS_PER_SECOND.toLong(),
)

/** Sends someone who was held to a safe place. He stays a civilian all the way. */
fun free(world: World, civilian: Long, shelter: Vec2) {
    if (world.civilians.any { it.id == civilian }) Morale.of(world).freed[civilian] = Errand(shelter)
}

/** Metres per second. */
private const val RUN = 5.0

/** This near he stands on a corner. */
private const val AT_CORNER = 0.001

/** A search is dear, so in one tick only the first who needs one looks for a way. The others look in the next ticks. */
internal fun Morale.walkFreed(world: World) {
    var searched = false
    for ((id, errand) in freed.toList()) {
        val person = world.civilians.find { it.id == id }
        if (person == null) {
            freed -= id
            continue
        }
        val looks = !searched && errand.corners.isEmpty() && world.tick >= errand.nextTry
        if (looks) searched = true
        val next = step(world, person, if (looks) search(world, person, errand) else errand)
        if (!isThere(world, person.pos, errand.shelter)) freed[id] = next
        else {
            freed -= id
            world.events += Sheltered(id)
        }
    }
}

/** He keeps the way he finds until something stops him. Each time there is none he waits twice as long. */
private fun search(world: World, person: Civilian, errand: Errand): Errand {
    val way = findPath(gridOf(world), person.pos, footing(world, errand.shelter, from = person.pos))?.points?.drop(1).orEmpty()
    return errand.copy(
        corners = way, nextTry = world.tick + errand.wait,
        wait = if (way.isEmpty()) min(2 * errand.wait, LONGEST_WAIT) else TICKS_PER_SECOND.toLong(),
    )
}

/** One tick of his way. Whoever gets less than half as far as he should is held up, and looks for another way. */
private fun step(world: World, person: Civilian, errand: Errand): Errand {
    val corner = errand.corners.firstOrNull() ?: return errand
    val from = person.pos
    val left = distance(from, corner)
    val stride = min(RUN * DT, left)
    if (left > AT_CORNER) person.pos = slide(world, from, (corner - from) * (stride / left)).end
    return when {
        distance(person.pos, corner) <= AT_CORNER -> errand.copy(corners = errand.corners.drop(1))
        distance(person.pos, from) < stride / 2 -> errand.copy(corners = emptyList())
        else -> errand
    }
}

package app.sherdil.ai.pressure

import app.sherdil.ai.fight.Spot
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs

private const val PUSH_METRES = 8.0
private const val APART = 40 * PI / 180

/** The places from which two men close in on a remembered place, one from each man's own spots, best first. Null when both would come from one side. */
internal fun pushSpots(known: Vec2, first: List<Spot>, second: List<Spot>): Pair<Spot, Spot>? {
    fun close(spots: List<Spot>) = spots.filter { distance(it.at, known) <= PUSH_METRES }
    fun bearing(spot: Spot) = headingOf(spot.at - known)
    for (one in close(first)) for (other in close(second)) {
        if (abs(turn(bearing(one), bearing(other))) >= APART) return one to other
    }
    return null
}

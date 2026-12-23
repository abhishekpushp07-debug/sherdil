package app.sherdil.firstnight.loss

import app.sherdil.rules.Status
import app.sherdil.rules.World
import app.sherdil.save.Claim
import app.sherdil.save.Profile

/**
 * What belongs to the player after this night. The first win of a mission is claimed, with the number of its attempt.
 * A later win of the same mission adds nothing, whatever its number, and a defeat never does.
 */
fun Profile.afterNight(attempt: Long, world: World): Profile {
    val won = "${checkNotNull(world.scenarioId)}_won"
    return if (world.status != Status.WON || claimed.any { it.result == won }) this else copy(claimed = claimed + Claim(attempt, won))
}

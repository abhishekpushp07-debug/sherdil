package app.sherdil.firstnight.loss

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.SaveSlot
import app.sherdil.rules.Status
import app.sherdil.save.Claim
import app.sherdil.save.Profile

/**
 * What belongs to the player after this night. The first win of a mission is claimed, with the number the host gave the
 * attempt. A later win of the same mission adds nothing, whatever its number, and neither does a defeat or a practice night.
 */
fun Profile.afterNight(attempt: Attempt, number: Long): Profile {
    val won = "${checkNotNull(attempt.world.scenarioId)}_won"
    val nothing = attempt.slot == SaveSlot.PRACTICE || attempt.world.status != Status.WON || claimed.any { it.result == won }
    return if (nothing) this else copy(claimed = claimed + Claim(number, won))
}

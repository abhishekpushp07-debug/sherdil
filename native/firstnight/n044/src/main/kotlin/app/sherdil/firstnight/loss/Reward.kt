package app.sherdil.firstnight.loss

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.SaveSlot
import app.sherdil.rules.Status
import app.sherdil.save.Claim

/**
 * What the host gives to ProfileStore.claim after this night. The number is the one it began the attempt with, and claimed
 * is that of the stored profile. Null for a loss, a practice night, or a mission that was paid before under any number.
 */
fun Attempt.claim(number: Long, claimed: Set<Claim>): Claim? {
    val won = Claim(number, "${checkNotNull(world.scenarioId)}_won")
    return won.takeIf { slot != SaveSlot.PRACTICE && world.status == Status.WON && claimed.none { it.result == won.result } }
}

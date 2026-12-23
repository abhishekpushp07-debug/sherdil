package app.sherdil.firstnight.loss

import app.sherdil.rules.Status
import app.sherdil.rules.World
import app.sherdil.save.Claim
import app.sherdil.save.Profile

/**
 * What belongs to the player after this night. A win is claimed once for each attempt, however often the last tick or an
 * older checkpoint brings it back, and a defeat claims nothing. The attempt keeps its number through every retry. It is
 * the number its saves carry, and a restart from the menu gets a new one.
 */
fun Profile.afterNight(attempt: Long, world: World): Profile =
    if (world.status != Status.WON) this else copy(claimed = claimed + Claim(attempt, "${checkNotNull(world.scenarioId)}_won"))

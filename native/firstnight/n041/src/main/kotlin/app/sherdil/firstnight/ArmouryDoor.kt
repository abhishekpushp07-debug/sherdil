package app.sherdil.firstnight

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape

const val ARMOURY_DOOR = 240L

/**
 * Closes the gap in the north wall of the armoury with a door. The map comes without it, because only a host that also
 * adds [withArmouryDoor] to its rules can let anyone in. Use both or neither.
 */
fun Mission.withArmouryDoor() =
    copy(scenario = scenario.copy(cover = scenario.cover + ScenarioCover(CoverKind.HUT_WALL, Shape.Box(53.5, 92.0, 1.6, 0.3), ARMOURY_DOOR)))

fun Rules.withArmouryDoor() = withDoors(ARMOURY_DOOR)

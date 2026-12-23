package app.sherdil.firstnight

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape

const val ARMOURY_DOOR = 240L

/**
 * The first night with a door in the north wall of the armoury: its map and its rules, for an attempt and for a replay.
 * They come as one, because on this map with any other rules nobody could ever go in. The rules also tell him that he can
 * heal himself.
 */
fun nightWithDoor(): Pair<Mission, Rules> {
    val night = chowki7()
    val door = ScenarioCover(CoverKind.HUT_WALL, Shape.Box(53.5, 92.0, 1.6, 0.3), ARMOURY_DOOR)
    return night.copy(scenario = night.scenario.copy(cover = night.scenario.cover + door)) to NIGHT_RULES.withDoors(ARMOURY_DOOR).withHealHint()
}

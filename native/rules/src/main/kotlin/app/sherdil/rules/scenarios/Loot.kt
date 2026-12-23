package app.sherdil.rules.scenarios

import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioItem
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2

private const val STEP = 2.5

/** Thirty things in a line to the east of the soldier, with every kind among them and nobody to fight. */
fun loot(): Scenario {
    val start = Vec2(5.0, 6.0)
    val line = listOf(
        "pack1" to 1, "vest2" to 1, "ak" to 1, "ammo_7.62_ball" to 60, "ammo_5.56_ball" to 20,
        "bandage" to 3, "helmet1" to 1, "smg" to 1, "ammo_9mm_ball" to 30, "att_reddot" to 1,
        "frag" to 2, "intel" to 1, "medkit" to 1, "ammo_5.56_ap" to 30, "pistol" to 1,
        "pack3" to 1, "smoke" to 2, "key" to 1, "vest1" to 1, "ammo_9mm_subsonic" to 30,
        "firstaid" to 1, "dhaal" to 1, "shotgun" to 1, "ammo_5.56_tracer" to 30, "radio" to 1,
        "chai" to 1, "helmet3" to 1, "stone" to 5, "ammo_7.62_ap" to 40, "painkiller" to 2,
    )
    return Scenario(
        id = "loot",
        size = Size(90.0, 12.0),
        soldier = start,
        items = line.mapIndexed { index, (itemId, count) ->
            ScenarioItem(1L + index, itemId, Vec2(start.x + STEP * (index + 1), start.y), count)
        },
    )
}

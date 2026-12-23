package app.sherdil.rules.scenarios

import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Routine
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.ScenarioItem
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2

/**
 * The heaviest world the rules must carry: 200 foes, 400 items and 100 pieces of cover in a grid.
 * Half of the things are single rounds for his rifle, so whoever runs along a row keeps picking them up.
 */
fun crowd() = Scenario(
    id = "crowd",
    size = Size(210.0, 210.0),
    soldier = Vec2(105.0, 105.0),
    cover = List(100) { index ->
        ScenarioCover(CoverKind.entries[index % CoverKind.entries.size], Shape.Box(index % 10 * 20.0 + 8.0, index / 10 * 20.0 + 8.0, 2.0, 0.6))
    },
    items = List(400) { ScenarioItem(1_000L + it, if (it % 2 == 1) "ammo_5.56_ball" else "bandage", Vec2(it % 20 * 10.0 + 6.0, it / 20 * 10.0 + 6.0)) },
    foes = List(200) { index ->
        val at = Vec2(index % 20 * 10.0 + 3.0, index / 20 * 20.0 + 3.0)
        val routine = if (index % 2 == 0) Routine.Stand else Routine.Patrol(listOf(at, Vec2(at.x + 4.0, at.y)))
        ScenarioFoe(1L + index, FoeKind.entries[index % FoeKind.entries.size], at, routine)
    },
)

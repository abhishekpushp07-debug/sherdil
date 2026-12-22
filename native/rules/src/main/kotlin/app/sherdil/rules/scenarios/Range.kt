package app.sherdil.rules.scenarios

import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.ScenarioItem
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2

/** A straight firing range with targets at 15, 45 and 90 metres. */
fun range() = Scenario(
    id = "range",
    size = Size(60.0, 120.0),
    soldier = Vec2(30.0, 110.0),
    cover = listOf(
        ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(27.0, 107.0, 2.0, 0.6), id = 1),
        ScenarioCover(CoverKind.HUT_WALL, Shape.Box(40.0, 60.0, 4.0, 0.3), id = 2),
    ),
    items = listOf(
        ScenarioItem(3, "bandage", Vec2(31.0, 110.0)),
        ScenarioItem(4, "bandage", Vec2(29.0, 111.0)),
    ),
    foes = listOf(
        ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(30.0, 95.0)),
        ScenarioFoe(6, FoeKind.BANDOOKCHI, Vec2(30.0, 65.0)),
        ScenarioFoe(7, FoeKind.BANDOOKCHI, Vec2(30.0, 20.0)),
    ),
)

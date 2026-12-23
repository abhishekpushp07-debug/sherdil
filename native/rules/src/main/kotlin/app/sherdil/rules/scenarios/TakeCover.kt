package app.sherdil.rules.scenarios

import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2

/** Sandbags between the soldier and two foes, a third foe on his flank, and a crate one roll to the west. */
fun takeCover() = Scenario(
    id = "takecover",
    size = Size(40.0, 40.0),
    soldier = Vec2(20.0, 30.0),
    cover = listOf(
        ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(18.5, 28.8, 3.0, 0.6), id = 1),
        ScenarioCover(CoverKind.CRATE, Shape.Box(15.0, 29.5, 1.0, 1.0), id = 2),
    ),
    foes = listOf(
        ScenarioFoe(3, FoeKind.BANDOOKCHI, Vec2(19.0, 5.0)),
        ScenarioFoe(4, FoeKind.BANDOOKCHI, Vec2(21.0, 5.0)),
        ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(35.0, 30.0)),
    ),
)

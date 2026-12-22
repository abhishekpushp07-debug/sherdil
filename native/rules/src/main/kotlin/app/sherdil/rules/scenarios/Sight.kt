package app.sherdil.rules.scenarios

import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2

/** Four foes round the soldier. A boulder hides one, a wall hides another, and a low rock hides nobody who stands. */
fun sight() = Scenario(
    id = "sight",
    size = Size(52.0, 44.0),
    soldier = Vec2(26.0, 22.0),
    cover = listOf(
        ScenarioCover(CoverKind.BOULDER, Shape.Circle(19.0, 15.5, 2.2), id = 1),
        ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(31.0, 14.0, 6.0, 1.5), id = 2),
        ScenarioCover(CoverKind.ROCK, Shape.Circle(26.0, 31.0, 1.5), id = 3),
    ),
    foes = listOf(
        ScenarioFoe(4, FoeKind.BANDOOKCHI, Vec2(12.0, 9.0)),
        ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(40.0, 9.0)),
        ScenarioFoe(6, FoeKind.BANDOOKCHI, Vec2(12.0, 35.0)),
        ScenarioFoe(7, FoeKind.BANDOOKCHI, Vec2(40.0, 35.0)),
    ),
)

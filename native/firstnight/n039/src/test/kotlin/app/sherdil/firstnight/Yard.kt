package app.sherdil.firstnight

import app.sherdil.rules.FoeKind
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2

/** The smallest mission with all five steps: a hut on an open field, so each test controls everything else. */
object Yard {
    val MARKER = Vec2(30.0, 50.0)
    val SPOTS = listOf(Spot(1, Vec2(40.0, 60.0), Math.PI), Spot(2, Vec2(60.0, 60.0), Math.PI))
    const val RADIO = 3L
    const val FIRE = 4L
    val FIRE_AT = Vec2(50.0, 49.0)
    const val SCOUT = 12L

    val HUT = Hut(
        walls = Shape.Box(47.0, 47.0, 6.0, 6.0),
        floor = Shape.Box(47.3, 47.3, 5.4, 5.4),
        stair = Shape.Box(52.7, 49.0, 0.3, 1.4),
    )

    val PROBES = listOf(
        Probe(listOf(ScenarioFoe(10, FoeKind.BANDOOKCHI, Vec2(50.0, 99.0))), 0, Vec2(50.0, 99.0), 0, Vec2(50.0, 55.0)),
        Probe(listOf(ScenarioFoe(11, FoeKind.BANDOOKCHI, Vec2(99.0, 99.0))), ticks(70), Vec2(99.0, 99.0), ticks(70), Vec2(55.0, 50.0)),
        Probe(listOf(ScenarioFoe(SCOUT, FoeKind.BANDOOKCHI, Vec2(1.0, 50.0))), 0, Vec2(10.0, 50.0), ticks(140), Vec2(45.0, 50.0)),
    )

    val STEPS = listOf(
        Step.Reach("reach", MARKER),
        Step.Plant("plant", SPOTS, seconds = 60),
        Step.Defend("defend", HUT, PROBES, seconds = 210),
        Step.Collect("collect", RADIO, SCOUT),
        Step.Mark("mark", FIRE, FIRE_AT),
    )

    val SCENARIO = Scenario(id = "yard", size = Size(100.0, 100.0), soldier = Vec2(20.0, 50.0))

    val mission = Mission(SCENARIO, STEPS)
}

package app.sherdil.ai.minds.scenarios

import app.sherdil.ai.minds.Duty
import app.sherdil.ai.minds.Place
import app.sherdil.ai.minds.Roster
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2

/**
 * A quiet camp with all six jobs: one man walks his beat, one sits at the fire, one sleeps, two talk and one works.
 * The soldier waits unseen in a walled corner. Most men start 4 m from their places, so they first walk there.
 */
fun camp(): Scenario {
    val fire = Vec2(20.0, 14.0)
    val bench = Vec2(30.0, 16.0)
    return Scenario(
        id = "camp",
        size = Size(40.0, 40.0),
        soldier = Vec2(36.0, 36.0),
        cover = listOf(
            // The stones round the fire keep men from walking through it.
            ScenarioCover(CoverKind.ROCK, Shape.Circle(fire.x, fire.y, 0.4), id = 7),
            ScenarioCover(CoverKind.CRATE, Shape.Box(bench.x - 0.5, bench.y - 0.3, 1.0, 0.6), id = 8),
            // The soldier leaves his corner by the gap at the edge of the map.
            ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(32.0, 31.0, 6.0, 0.4), id = 9),
            ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(32.0, 31.4, 0.4, 8.6), id = 10),
        ),
        foes = listOf(
            ScenarioFoe(1, FoeKind.PEHREDAR, Vec2(6.0, 6.0)),
            ScenarioFoe(2, FoeKind.BANDOOKCHI, Vec2(20.0, 18.5)),
            ScenarioFoe(3, FoeKind.BANDOOKCHI, Vec2(8.0, 30.0)),
            ScenarioFoe(4, FoeKind.BANDOOKCHI, Vec2(9.0, 21.0)),
            ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(19.0, 22.0)),
            ScenarioFoe(6, FoeKind.BANDOOKCHI, Vec2(30.0, 20.5)),
        ),
        setups = listOf(
            Roster(
                places = listOf(
                    Place("gate", Vec2(6.0, 6.0)), Place("corner", Vec2(26.0, 6.0)), Place("fire", fire), Place("bench", bench),
                    Place("yard", Vec2(14.0, 22.0)), Place("bed", Vec2(8.0, 30.0)), Place("empty bed", Vec2(12.0, 30.0)),
                ),
                duties = mapOf(
                    1L to Duty.Patrol(listOf("gate", "corner")),
                    2L to Duty.Fire("fire"),
                    3L to Duty.Sleep("bed"),
                    4L to Duty.Chat("yard", with = 5),
                    5L to Duty.Chat("yard", with = 4),
                    6L to Duty.Work("bench"),
                ),
            ),
        ),
    )
}

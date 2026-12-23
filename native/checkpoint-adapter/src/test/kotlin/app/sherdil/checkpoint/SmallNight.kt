package app.sherdil.checkpoint

import app.sherdil.firstnight.DEVICE
import app.sherdil.firstnight.Hut
import app.sherdil.firstnight.Mission
import app.sherdil.firstnight.Probe
import app.sherdil.firstnight.Spot
import app.sherdil.firstnight.Step
import app.sherdil.firstnight.withMission
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.addToBag
import app.sherdil.rules.minus
import app.sherdil.rules.plus

/** The real mission of N039 in its smallest form: he can do every step up to the radio without walking. */
object SmallNight {
    const val SPOT = 1L
    const val OTHER_SPOT = 2L
    const val RADIO = 3L
    private val START = Vec2(20.0, 50.0)

    val scenario = Scenario(
        "small night", Size(100.0, 100.0), START,
        cover = listOf(ScenarioCover(CoverKind.FENCE, Shape.Box(80.0, 80.0, 3.0, 0.4), id = 26)),
    )

    /** The scout stands too near to come in, so the radio lies where he was meant to be. */
    private val scout = Probe(listOf(ScenarioFoe(12, FoeKind.BANDOOKCHI, START + Vec2(0.0, 1.0))), enters = 0, wait = START, advances = 0, goal = START)

    private val mission = Mission(
        scenario,
        listOf(
            Step.Reach("reach", START),
            Step.Plant("plant", listOf(Spot(SPOT, START + Vec2(1.0, 0.0), 0.0), Spot(OTHER_SPOT, START - Vec2(1.0, 0.0), 0.0)), seconds = 60),
            Step.Defend("defend", Hut(Shape.Box(60.0, 60.0, 6.0, 6.0), Shape.Box(60.3, 60.3, 5.4, 5.4), Shape.Box(65.7, 62.0, 0.3, 1.4), foot = Vec2(66.5, 62.7)), listOf(scout), seconds = 1, Shape.Circle(80.0, 80.0, 5.0), fence = 26),
            Step.Collect("collect", RADIO, scout = 12),
            Step.Mark("mark", fire = 4, at = Vec2(63.0, 62.0)),
        ),
    )

    private val rules = Rules.BASE.withMission()

    /** He has reached the place and has two devices, one for each spot. */
    fun start(): World = mission.start(seed = 7).also {
        addToBag(it.soldier, DEVICE, 2)
        it.play(1)
    }

    /** Plays with the same controls, and answers with everything that happened. */
    fun World.play(ticks: Int, input: Input = Input()): List<Event> = (1..ticks).flatMap {
        rules.step(this, input)
        events.toList()
    }

    fun World.place(spot: Long) = play(60, Input(take = spot)) + play(1)
}

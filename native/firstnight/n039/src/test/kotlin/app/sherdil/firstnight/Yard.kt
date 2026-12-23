package app.sherdil.firstnight

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Deck
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Up
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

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
        foot = Vec2(53.65, 43.5),
    )

    /** The door is in the south wall and the stair in the east wall. */
    private val WALLS = listOf(
        Shape.Box(47.0, 47.0, 6.0, 0.3),
        Shape.Box(47.0, 47.3, 0.3, 5.7),
        Shape.Box(47.3, 52.7, 2.0, 0.3),
        Shape.Box(50.7, 52.7, 2.3, 0.3),
        Shape.Box(52.7, 47.3, 0.3, 1.7),
        Shape.Box(52.7, 50.4, 0.3, 2.3),
    ).mapIndexed { index, box -> ScenarioCover(CoverKind.HUT_WALL, box, id = 20L + index) }

    /** The stair goes up along the east wall, and the landing at its head lies before the gap. */
    private val DECKS = listOf(
        Deck.Stair(Shape.Box(53.0, 43.9, 1.3, 5.1), Up.SOUTH, foot = 0.0, head = ROOF_METRES, treads = 17),
        Deck.Floor(Shape.Box(53.0, 49.0, 1.3, 1.4), ROOF_METRES, solid = true),
        Deck.Floor(HUT.walls, ROOF_METRES),
    )

    val FLARE = Shape.Circle(20.0, 50.0, 25.0)
    const val FENCE = 26L

    val PROBES = listOf(
        Probe(listOf(ScenarioFoe(10, FoeKind.BANDOOKCHI, Vec2(50.0, 99.0))), 0, Vec2(50.0, 99.0), 0, Vec2(50.0, 55.0)),
        Probe(listOf(ScenarioFoe(11, FoeKind.BANDOOKCHI, Vec2(99.0, 99.0))), ticks(70), Vec2(99.0, 99.0), ticks(70), Vec2(55.0, 50.0)),
        Probe(listOf(ScenarioFoe(SCOUT, FoeKind.BANDOOKCHI, Vec2(1.0, 50.0))), 0, Vec2(10.0, 50.0), ticks(140), Vec2(45.0, 50.0)),
    )

    val STEPS = listOf(
        Step.Reach("reach", MARKER),
        Step.Plant("plant", SPOTS, seconds = 60),
        Step.Defend("defend", HUT, PROBES, seconds = 210, FLARE, FENCE),
        Step.Collect("collect", RADIO, SCOUT),
        Step.Mark("mark", FIRE, FIRE_AT),
    )

    val SCENARIO = Scenario(id = "yard", size = Size(100.0, 100.0), soldier = Vec2(20.0, 50.0), cover = WALLS + ScenarioCover(CoverKind.FENCE, Shape.Box(10.0, 60.0, 3.0, 0.4), FENCE), decks = DECKS)

    val mission = Mission(SCENARIO, STEPS)

    val rules = Rules.BASE.withMission()

    /** A new run. The change prepares the case, for example by placing him somewhere. */
    fun world(change: World.(Night) -> Unit = {}) = mission.start(seed = 7).also { it.change(Night.of(it)) }

    /** A man of the second group stands at his entry. As long as he does, somebody still attacks, but too far away to warn of. */
    fun World.addAttacker() {
        val man = PROBES[1].men[0]
        foes += Foe(man.id, man.kind, man.pos, man.kind.hp, man.routine)
        Night.of(this).givenOrders[man.id] = man.pos
    }

    /** Plays this many ticks with the same controls. */
    fun World.play(ticks: Int = 1, input: Input = Input()) = repeat(ticks) { rules.step(this, input) }
}

package app.sherdil.checkpoint

import app.sherdil.ai.pressure.withPressure
import app.sherdil.ai.squads.EntryKind
import app.sherdil.ai.squads.EntryPoint
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.Reinforcements
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.ai.squads.expectSquad
import app.sherdil.ai.squads.withSquads
import app.sherdil.checkpoint.SmallNight.play
import app.sherdil.firstnight.NightEvent
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals

/** Two squads, one of them near him and with a radio, and help that a call may bring. */
val PATROL = Scenario(
    "field", Size(100.0, 100.0), Vec2(50.0, 60.0), cover = listOf(ScenarioCover(CoverKind.HUT_WALL, Shape.Box(54.0, 52.0, 16.0, 0.5), id = 1), ScenarioCover(CoverKind.ROCK, Shape.Circle(40.0, 48.0, 0.8), id = 2)),
    setups = listOf(SquadPlan(listOf(PlannedSquad(1, listOf(5, 6)), PlannedSquad(2, listOf(7, 8))), listOf(EntryPoint(1, Vec2(0.5, 5.0), EntryKind.EDGE)), Reinforcements(listOf(listOf(FoeKind.DHAAVA))))),
    foes = listOf(
        ScenarioFoe(5, FoeKind.RADIOWALA, Vec2(50.0, 40.0)), ScenarioFoe(6, FoeKind.BANDOOKCHI, Vec2(44.0, 36.0), Routine.Patrol(listOf(Vec2(44.0, 36.0), Vec2(44.0, 44.0)))),
        ScenarioFoe(7, FoeKind.RADIOWALA, Vec2(95.0, 5.0)), ScenarioFoe(8, FoeKind.BANDOOKCHI, Vec2(93.0, 5.0)),
    ),
)

class MemoryPlayTest {
    private fun assertGoesOn(place: Scenario, live: World, ticks: Int, every: Int, step: (World) -> List<Event>) {
        val saves = ArrayList<Pair<Int, World>>()
        val told = ArrayList<List<Event>>()
        repeat(ticks) { tick ->
            if (live.tick > 0 && tick % every == 0) saves += tick to savedAndOpened(place, live)
            told += step(live)
        }
        for ((tick, loaded) in saves) {
            for (later in tick until ticks) assertEquals(told[later], step(loaded), "Saved before tick $tick, now $later")
            assertSamePlay(live, loaded)
        }
    }

    @Test
    fun `Memory · a fight with a patrol, a call on the radio and help on its way goes on alike from every save`() {
        val rules = Rules.BASE.withPressure().withSquads()
        val live = PATROL.world(seed = 7)
        live.foes[0].heading = PI
        // Everybody lives until the end, so that every tick can be saved.
        for (body in live.foes + live.soldier) body.hp = 5_000.0
        val met = HashSet<String>()
        assertGoesOn(PATROL, live, ticks = 900, every = 15) { world ->
            if (world.tick == 200L) expectSquad(world, listOf(FoeKind.BANDOOKCHI, FoeKind.DHAAVA), Vec2(50.0, 40.0), listOf(Vec2(5.0, 5.0), Vec2(99.0, 5.0)))
            val way = when ((world.tick / 90 % 4).toInt()) { 0 -> 0.0; 1 -> 0.6; 2 -> 0.0; else -> -0.6 }
            rules.step(world, Input(mx = way, holdFire = world.tick % 200 < 150))
            world.events.toList().also { e -> met += e.map { it.javaClass.simpleName } }
        }
        assertEquals(emptySet(), setOf("Radio", "Told", "HelpCall", "Shout", "Shot") - met, "Never happened, so nothing was proved about it")
    }

    @Test
    fun `Once · the whole mission as far as the radio goes on alike from every save`() {
        val met = HashSet<String>()
        assertGoesOn(SmallNight.scenario, SmallNight.start(), ticks = 420, every = 7) { world ->
            val spot = when (world.tick) { in 1L..60L -> SmallNight.SPOT; in 65L..124L -> SmallNight.OTHER_SPOT; in 100L..110L -> 99L; in 300L..320L -> SmallNight.RADIO; else -> null }
            world.play(1, Input(take = spot)).also { e -> met += e.filterIsInstance<NightEvent.StepDone>().map { it.step } }
        }
        assertEquals(setOf("plant", "defend", "collect"), met)
    }
}

package app.sherdil.checkpoint

import app.sherdil.ai.squads.Arrived
import app.sherdil.ai.squads.Squads
import app.sherdil.ai.squads.arrive
import app.sherdil.ai.squads.expectSquad
import app.sherdil.ai.squads.fairEntry
import app.sherdil.ai.squads.withSquads
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.save.waitFor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The waiting list, the entries and the arrival are those of N025. A small rule here lets the help in at random, so that the random number counts too. In PlaysOnTest N027 decides. */
class ArrivalTest {
    private val east = Vec2(90.0, 20.0)
    private val west = Vec2(10.0, 20.0)
    private val caller = Vec2(60.0, 30.0)
    private val roster = listOf(FoeKind.RADIOWALA, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI)

    /** A long wall hides both entries from him. */
    private val yard = Scenario(
        "yard", Size(100.0, 100.0), soldier = Vec2(50.0, 80.0),
        cover = listOf(ScenarioCover(CoverKind.HUT_WALL, Shape.Box(0.0, 40.0, 100.0, 0.5), id = 1)),
        foes = listOf(ScenarioFoe(5, FoeKind.BANDOOKCHI, caller)),
    )

    /** Help is called on tick 30, and comes ten to twenty seconds later. */
    private val rules = Rules.BASE.withSquads().with(Stage.DAMAGE) { world ->
        if (world.tick == 30L) expectSquad(world, roster, caller, listOf(west, east))
        for (squad in Squads.of(world).due) if (world.tick >= squad.since + 300 && world.rng.next() < 0.01) arrive(world, squad, fairEntry(world, squad)!!)
    }

    /** The tick, the squad's number, the place and the men of every arrival until this tick. */
    private fun World.playUntil(end: Long): List<List<Any>> = buildList {
        waitFor("Tick $end", within = 2_000, { tick >= end }) {
            rules.step(this@playUntil, Input(mx = if (tick % 60 < 30) 1.0 else -1.0))
            for (event in events) if (event is Arrived) add(listOf(tick, event.squad, event.at, foes.takeLast(3).map { it.id to it.kind }))
        }
    }

    @Test
    fun `Arrival · help that was called before the save comes on the same tick, at the same entry, with the same men`() {
        val live = yard.world(seed = 7)
        assertEquals(emptyList(), live.playUntil(200))
        val loaded = savedAndOpened(yard, live)

        val expected = live.playUntil(900)
        assertEquals(1, expected.size)
        assertEquals(east, expected[0][2])
        assertEquals(roster, live.foes.takeLast(3).map { it.kind })
        assertEquals(expected, loaded.playUntil(900))
        assertSamePlay(live, loaded)
        // The next draw and the next number are the same too.
        assertEquals(live.rng.next(), loaded.rng.next())
        assertEquals(live.addFoe(FoeKind.DHAAVA, east), loaded.addFoe(FoeKind.DHAAVA, east))
    }

    @Test
    fun `Arrival · help that has come does not come again after loading`() {
        val live = yard.world(seed = 7)
        live.playUntil(900)
        val loaded = savedAndOpened(yard, live)
        assertEquals(emptyList(), loaded.playUntil(2_000))
        assertEquals(4, loaded.foes.size)
    }
}

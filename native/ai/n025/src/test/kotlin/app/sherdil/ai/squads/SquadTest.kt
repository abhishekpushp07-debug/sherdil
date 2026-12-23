package app.sherdil.ai.squads

import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SquadTest {
    private val help = Reinforcements(List(2) { listOf(FoeKind.DHAAVA) }, cap = 2)
    private val doors = listOf(EntryPoint(1, Vec2(10.0, 10.0), EntryKind.DOOR), EntryPoint(2, Vec2(280.0, 10.0), EntryKind.DOOR))

    private fun men(vararg ids: Long) = Scenario(
        "men", Size(100.0, 100.0), Vec2(50.0, 95.0),
        foes = ids.map { ScenarioFoe(it, FoeKind.BANDOOKCHI, Vec2(it * 5.0, 10.0)) },
    )

    private fun ids(squads: Squads) = squads.all.associate { squad -> squad.id to squad.members.map { it.id } }

    @Test
    fun `Squad · members are grouped on load`() {
        val scenario = men(8, 7, 6, 5, 4, 3, 2, 1)
        val plan = SquadPlan(squads = listOf(PlannedSquad(20, listOf(7, 4, 6, 5)), PlannedSquad(10, listOf(3, 1, 2))))
        val world = scenario.with(plan).world(1)
        val squads = Squads.of(world)
        assertEquals(mapOf(10L to listOf(1L, 2L, 3L), 20L to listOf(4L, 5L, 6L, 7L), 21L to listOf(8L)), ids(squads))
        assertEquals(listOf(10L, 20L, 21L), squads.all.map { it.id })
        assertEquals(20, squads[world.foe(5)!!]?.id)
        for (squad in squads.all) {
            assertEquals(Mood.CALM, squad.state)
            assertNull(squad.lastKnown)
        }

        // The copy owns its squads.
        val copy = world.copy()
        assertEquals(world.fingerprint(), copy.fingerprint())
        assertNotSame(squads.all.first(), Squads.of(copy).all.first())
        assertNotEquals(world.fingerprint(), scenario.with(SquadPlan(plan.squads.take(1))).world(1).fingerprint())

        // With no plan each man is his own squad. Looking changes nothing, and the rules keep them from the first tick.
        val bare = men(3, 1).world(seed = 1)
        val before = bare.fingerprint()
        assertEquals(mapOf(1L to listOf(1L), 2L to listOf(3L)), ids(Squads.of(bare)))
        assertEquals(before, bare.fingerprint())
        val rules = Rules.EMPTY.withSquads()
        rules.step(bare, Input())
        assertTrue("n025" in bare.parts)
        val late = bare.addFoe(FoeKind.DHAAVA, Vec2(9.0, 9.0))
        rules.step(bare, Input())
        assertEquals(mapOf(1L to listOf(1L), 2L to listOf(3L), 3L to listOf(late)), ids(Squads.of(bare)))
        assertTrue(Squads.of(men().world(1)).all.isEmpty())

        // Every mistake in the plan is named, and such a plan never becomes a world.
        val bad = SquadPlan(listOf(PlannedSquad(1, listOf(1, 2)), PlannedSquad(1, listOf(2, 99)), PlannedSquad(3, emptyList())))
        assertEquals(
            listOf("Duplicate squad 1", "Foe 2 is in more than one squad", "Squad 1 names foe 99, who is not in the scenario", "Squad 3 has no members"),
            bad.problems(scenario),
        )
        assertEquals(emptyList(), plan.problems(scenario))
        assertFailsWith<IllegalArgumentException> { scenario.with(bad).world(1) }
    }

    @Test
    fun `Squad · entry points are checked on load`() {
        val scenario = Scenario(
            "yard", Size(60.0, 40.0), Vec2(30.0, 20.0),
            cover = listOf(
                ScenarioCover(CoverKind.CRATE, Shape.Box(10.0, 10.0, 2.0, 2.0)),
                ScenarioCover(CoverKind.TREE, Shape.Circle(59.0, 20.0, 0.5)),
            ),
        )
        fun edge(id: Long, x: Double, y: Double) = EntryPoint(id, Vec2(x, y), EntryKind.EDGE)
        fun problems(vararg entries: EntryPoint) = SquadPlan(entries = entries.toList()).problems(scenario)

        val good = arrayOf(edge(1, 58.0, 30.0), EntryPoint(2, Vec2(30.0, 20.0), EntryKind.DOOR), EntryPoint(3, Vec2(20.0, 15.0), EntryKind.VEHICLE))
        assertEquals(emptyList(), problems(*good))
        assertEquals(emptyList(), problems())
        // Two metres from any side is still the edge, and the least bit more is not.
        assertEquals(emptyList(), problems(edge(1, 2.0, 20.0), edge(2, 30.0, 2.0), edge(3, 58.0, 25.0), edge(4, 30.0, 38.0), edge(5, 0.0, 0.0)))
        for (inside in listOf(edge(7, 2.01, 20.0), edge(7, 30.0, 2.01), edge(7, 57.99, 25.0), edge(7, 30.0, 37.99))) {
            assertEquals(listOf("Entry 7 is an edge entry more than 2 m from the border"), problems(inside))
        }

        // Every bad entry is named at once, the face of a piece counts as inside it, and nothing throws.
        assertEquals(
            listOf(
                "Duplicate entry 5", "Entry 5 is inside cover", "Entry 6 is inside cover", "Entry 5 is outside the map",
                "Entry 8 is outside the map", "Entry 9 is an edge entry more than 2 m from the border", "Entry 9 is inside cover",
            ),
            problems(
                EntryPoint(5, Vec2(12.0, 11.0), EntryKind.DOOR), edge(6, 59.0, 20.0), EntryPoint(5, Vec2(60.5, 20.0), EntryKind.VEHICLE),
                edge(8, Double.NaN, 1.0), edge(9, 11.0, 11.0),
            ),
        )
        assertFailsWith<IllegalArgumentException> { scenario.with(SquadPlan(entries = listOf(edge(9, 30.0, 20.0)))).world(1) }
        assertEquals(good.toList(), Squads.of(scenario.with(SquadPlan(entries = good.toList())).world(1).copy()).entries)
        assertNotEquals(scenario.with(SquadPlan()).world(1).fingerprint(), scenario.with(SquadPlan(entries = good.toList())).world(1).fingerprint())
    }

    @Test
    fun `Squad · a copy and the rules keep the planned squads`() {
        // A copy knows each man's squad, and the rules keep the planned squads for good.
        val planned = men(3, 2, 1).with(SquadPlan(listOf(PlannedSquad(10, listOf(1, 2, 3))))).world(7, Options(autoSidearm = true))
        assertEquals(7, planned.seed)
        assertEquals(Options(autoSidearm = true), planned.options)
        val copied = planned.copy()
        assertEquals(10, Squads.of(copied)[copied.foe(2)!!]?.id)
        val kept = Squads.of(planned)
        Rules.EMPTY.withSquads().step(planned, Input())
        assertSame(kept, Squads.of(planned))
        assertEquals(mapOf(10L to listOf(1L, 2L, 3L)), ids(Squads.of(planned)))
    }

    @Test
    fun `Squad · every kind of entry is checked and counts in the state`() {
        // Every kind of entry is checked against cover, and every fact of an entry counts in the fingerprint.
        val yard = men().copy(cover = listOf(ScenarioCover(CoverKind.CRATE, Shape.Box(10.0, 10.0, 2.0, 2.0))))
        for (kind in EntryKind.entries) {
            assertTrue("Entry 1 is inside cover" in SquadPlan(entries = listOf(EntryPoint(1, Vec2(11.0, 11.0), kind))).problems(yard), "$kind")
        }
        val door = EntryPoint(1, Vec2(30.0, 30.0), EntryKind.DOOR)
        val prints = listOf(door, door.copy(id = 2), door.copy(pos = Vec2(31.0, 30.0)), door.copy(kind = EntryKind.VEHICLE))
            .map { yard.with(SquadPlan(entries = listOf(it))).world(1).fingerprint() }
        assertEquals(4, prints.toSet().size)
    }

    @Test
    fun `Squad · squads follow the men of a level`() {
        val plan = SquadPlan(listOf(PlannedSquad(10, listOf(3, 1, 2)), PlannedSquad(20, listOf(4))), listOf(EntryPoint(1, Vec2(30.0, 30.0), EntryKind.DOOR)))
        assertEquals(plan, plan.withMen(emptySet(), emptyMap()))
        // Man 4 was alone, so his squad is gone with him. Man 5 is in no squad, and so is his copy.
        assertEquals(plan.copy(squads = listOf(PlannedSquad(10, listOf(3, 2)))), plan.withMen(setOf(1, 4), emptyMap()))
        val grown = plan.copy(squads = listOf(PlannedSquad(10, listOf(3, 1, 2, 60, 62)), PlannedSquad(20, listOf(4, 61))))
        assertEquals(grown, plan.withMen(emptySet(), mapOf(62L to 1L, 61L to 4L, 60L to 3L, 63L to 5L)))
        assertEquals(grown, plan.withMen(emptySet(), mapOf(60L to 3L, 61L to 4L, 62L to 1L, 63L to 5L)))

        // With fewer men the scenario still builds, and with more the copy of a mate hears the shout.
        val scenario = walled("level", man(1, 50.0, 60.0), man(2, 74.0, 60.0), man(3, 80.0, 60.0)).with(SquadPlan(listOf(PlannedSquad(1, listOf(1, 2, 3)))))
        val fewer = scenario.copy(foes = scenario.foes.take(2), setups = scenario.setups.map { it.withMen(setOf(3), emptyMap()) }).world(1)
        assertEquals(mapOf(1L to listOf(1L, 2L)), ids(Squads.of(fewer)))
        val more = scenario.copy(foes = scenario.foes + man(4, 72.0, 60.0), setups = scenario.setups.map { it.withMen(emptySet(), mapOf(4L to 2L)) }).world(1)
        assertEquals(mapOf(1L to listOf(1L, 2L, 3L, 4L)), ids(Squads.of(more)))
        assertEquals(listOf(2L, 4L), play(more, 60).only<Told>().map { it.second.receiver })
    }

    @Test
    fun `Squad · reinforcements are checked and count in the state`() {
        val yard = men()
        val door = listOf(EntryPoint(1, Vec2(30.0, 30.0), EntryKind.DOOR))
        val two = Reinforcements(listOf(listOf(FoeKind.DHAAVA), listOf(FoeKind.SARDAR)))
        fun problems(help: Reinforcements, entries: List<EntryPoint> = door) = SquadPlan(entries = entries, reinforcements = help).problems(yard)
        assertEquals(emptyList(), problems(two) + problems(two.copy(cap = 2)))
        assertEquals(listOf("Reinforcements have no entry"), problems(two, entries = emptyList()))
        assertEquals(listOf("Reinforcements have a cap of 3, but 2 squads"), problems(two.copy(cap = 3)))
        assertEquals(listOf("Reinforcements have a cap of 0, but 2 squads"), problems(two.copy(cap = 0)))
        assertEquals(
            listOf("Reinforcements have a squad of 0 men, not 1 to 17", "Reinforcements have a squad of 18 men, not 1 to 17"),
            problems(Reinforcements(listOf(emptyList(), List(18) { FoeKind.DHAAVA }))),
        )
        val prints = listOf(null, two, two.copy(cap = 2), two.copy(optional = false), two.copy(squads = two.squads.reversed()), two.copy(squads = listOf(two.squads.flatten())))
            .map { yard.with(SquadPlan(entries = door, reinforcements = it)).world(1).fingerprint() }
        assertEquals(prints.size, prints.toSet().size)
    }

    @Test
    fun `Squad · a level keeps the help and the entries`() {
        val plan = SquadPlan(listOf(PlannedSquad(1, listOf(1, 2))), doors, help)
        assertEquals(plan.copy(squads = listOf(PlannedSquad(1, listOf(1)))), plan.withMen(setOf(2), emptyMap()))
    }
}

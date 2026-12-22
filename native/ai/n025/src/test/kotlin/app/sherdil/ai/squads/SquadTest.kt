package app.sherdil.ai.squads

import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SquadTest {
    private fun men(vararg ids: Long) = Scenario(
        "men", Size(100.0, 100.0), Vec2(50.0, 95.0),
        foes = ids.map { ScenarioFoe(it, FoeKind.BANDOOKCHI, Vec2(it * 5.0, 10.0)) },
    )

    private fun ids(squads: Squads) = squads.all.associate { squad -> squad.id to squad.members.map { it.id } }

    @Test
    fun `Squad · members are grouped on load`() {
        val scenario = men(8, 7, 6, 5, 4, 3, 2, 1)
        val plan = SquadPlan(squads = listOf(PlannedSquad(20, listOf(7, 4, 6, 5)), PlannedSquad(10, listOf(3, 1, 2))))
        val world = scenario.world(seed = 1, plan = plan)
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
        assertNotEquals(world.fingerprint(), scenario.world(1, SquadPlan(plan.squads.take(1))).fingerprint())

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
        assertFailsWith<IllegalArgumentException> { scenario.world(1, bad) }
    }
}

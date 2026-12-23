package app.sherdil.ai.n027

import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.ai.squads.Squads
import app.sherdil.rules.Difficulty
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Options
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SquadLevelDirectorTest {
    /** Two squads of five on opposite sides, one loner and one pair, all of them riflemen. */
    private val plan = SquadPlan(listOf(PlannedSquad(1, (1L..5L).toList()), PlannedSquad(2, (6L..10L).toList()), PlannedSquad(3, listOf(12L, 13L))))
    private val scenario = Scenario(
        "yard", Size(200.0, 200.0), soldier = Vec2(100.0, 180.0),
        foes = List(13) { ScenarioFoe(1L + it, FoeKind.BANDOOKCHI, Vec2(20.0 + 12 * it, 40.0)) },
        setups = listOf(plan),
    )

    @Test
    fun `Director · squads grow and shrink with the level`() {
        var gone = 0
        for (seed in 1L..40L) for (level in Difficulty.entries) {
            val scaled = scenario.atLevel(seed, level)
            val squads = scaled.setups.single() as SquadPlan
            assertEquals(scenario.copy(setups = emptyList()).atLevel(seed, level).foes, scaled.foes, "The squads never change who is there")
            assertEquals(emptyList(), scaled.problems(), "Seed $seed on $level")
            val world = scaled.world(seed, Options(level))
            // Whoever has no squad gets one of his own.
            assertTrue(Squads.of(world).all.map { it.id }.containsAll(squads.squads.map { it.id }), "The world knows every squad")

            val before = scenario.foes.associateBy { it.id }
            val now = scaled.foes.associateBy { it.id }
            for (squad in squads.squads) {
                val authored = plan.squads.single { it.id == squad.id }.members
                assertEquals(authored.filter { it in now }, squad.members.filter { it in before }, "Seed $seed on $level")
                for (copy in squad.members - before.keys) {
                    val near = authored.minOf { distance(before.getValue(it).pos, now.getValue(copy).pos) }
                    assertEquals(2.0, near, 1e-9, "A copy stands beside a man of his own squad")
                }
            }
            // Whoever is in no squad is the loner or stands beside him.
            for (id in now.keys - squads.squads.flatMap { it.members }.toSet()) {
                assertTrue(distance(now.getValue(id).pos, before.getValue(11).pos) <= 2.0 + 1e-9, "Seed $seed on $level: foe $id lost his squad")
            }
            if (squads.squads.size < plan.squads.size) gone++
        }
        assertTrue(gone > 0, "No seed removed a whole squad, so that case was never seen")
    }
}

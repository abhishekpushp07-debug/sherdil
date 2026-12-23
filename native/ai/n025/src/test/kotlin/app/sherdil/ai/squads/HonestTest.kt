package app.sherdil.ai.squads

import app.sherdil.ai.senses.assertNoCheating
import app.sherdil.rules.Rules
import kotlin.test.Test

class HonestTest {
    @Test
    fun `Squad · nobody knows more of a hidden soldier than he has seen or heard`() {
        val squad = SquadPlan(listOf(PlannedSquad(1, (1L..8L).toList())))
        assertNoCheating(Rules.BASE.withSquads(), notesOnHim = setOf("n024")) { it.copy(setups = listOf(squad)) }
    }
}

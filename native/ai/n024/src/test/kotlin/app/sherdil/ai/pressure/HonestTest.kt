package app.sherdil.ai.pressure

import app.sherdil.ai.senses.assertNoCheating
import app.sherdil.rules.Rules
import kotlin.test.Test

class HonestTest {
    @Test
    fun `Flank · nobody acts on a soldier he does not see`() {
        // This part counts how long the soldier stays ducked, which no foe knows.
        assertNoCheating(Rules.BASE.withPressure(), notesOnHim = setOf("n024"))
    }
}

package app.sherdil.rules

import app.sherdil.rules.tools.goldenProblems
import kotlin.test.Test
import kotlin.test.assertTrue

/** A merge may leave two results for the same scenario, pilot and seed. */
class N002ReplayKeyProbeTest {
    private val key = "sight random 3"
    private val correct = listOf("$key 39df7d78fcd1069f")
    private val conflicting = listOf("$key 39df7d78fcd1069e") + correct

    @Test
    fun conflictingReferenceCannotBeHiddenByALaterRow() {
        assertTrue(goldenProblems(conflicting, correct).any { key in it }, "Missing diagnostic for $key")
    }

    @Test
    fun conflictingRunCannotBeHiddenByALaterRow() {
        assertTrue(goldenProblems(correct, conflicting).any { key in it }, "Missing diagnostic for $key")
    }
}

package app.sherdil.firstnight

import app.sherdil.rules.Vec2
import com.google.gson.JsonParser
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ObjectivesTest {
    private fun chain(length: Int) = List(length) { Step.Planned("step$it", StepKind.KILL) }

    @Test
    fun `Objectives · chain takes 3 to 6 steps`() {
        for (length in 0..8) {
            val expected = if (length in 3..6) emptyList() else listOf("A mission has 3 to 6 steps, not $length")
            assertEquals(expected, Mission(Yard.SCENARIO, chain(length)).problems())
        }
        assertEquals(emptyList(), Yard.mission.problems())
    }

    @Test
    fun `Objectives · a step is one of 12 kinds`() {
        assertEquals(12, StepKind.entries.size)
        assertEquals("Unknown step kind dance", assertFailsWith<IllegalArgumentException> { StepKind.of("dance") }.message)
        val authored = JsonParser.parseString(File(System.getProperty("repo"), "design2/missions.json").readText()).asJsonArray
        val used = authored.flatMap { it.asJsonObject["steps"].asJsonArray }.map { StepKind.of(it.asJsonArray[0].asString) }
        assertEquals(StepKind.entries.toSet(), used.toSet())
    }

    @Test
    fun `Objectives · a mistake in a chain is named`() {
        fun problems(step: Step) = Mission(Yard.SCENARIO, Yard.STEPS.map { if (it.kind == step.kind) step else it }).problems()
        assertContains(problems(Step.Mark("mark", Yard.RADIO, Yard.FIRE_AT)), "Duplicate id 3")
        assertContains(problems(Step.Mark("reach", Yard.FIRE, Yard.FIRE_AT)), "Step reach is there twice")
        assertContains(problems(Step.Reach("reach", Vec2(-1.0, 50.0))), "Step reach is outside the map")
        assertContains(problems(Step.Collect("collect", Yard.RADIO, scout = 99)), "Nobody has the scout's id 99")
        assertContains(problems(Step.Plant("plant", emptyList(), 60)), "Step plant has no spots")
    }
}

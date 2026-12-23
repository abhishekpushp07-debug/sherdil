package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertTrue

class SetupTest {
    /** Counts the ticks, and starts with how many foes it found. */
    private class Tally(var count: Int) : Part {
        override fun copy() = Tally(count)
        override fun digest(into: Digest) = into.add(count)
    }

    private data class TallySetup(val extra: Int, override val name: String = "tally") : Setup {
        override fun problems(scenario: Scenario) = if (extra < 0) listOf("Tally of ${scenario.id} starts below 0") else emptyList()
        override fun make(world: World) = Tally(world.foes.size + extra)
    }

    private val plain = Scenario("plain", Size(60.0, 60.0), Vec2(30.0, 30.0), foes = listOf(ScenarioFoe(1, FoeKind.PEHREDAR, Vec2(10.0, 10.0))))
    private val counted = plain.copy(setups = listOf(TallySetup(extra = 5)))
    private val rules = Rules.BASE.with(Stage.END) { (it.parts["tally"] as Tally?)?.let { tally -> tally.count++ } }
    private fun World.tally() = (parts.getValue("tally") as Tally).count

    @Test
    fun `Scenario · every way to play it brings its setups`() {
        assertEquals(6, counted.world(3).tally())
        val pilot = script(2L to Input(mx = 1.0))
        val ran = counted.run(seed = 3, rules, pilot, maxTicks = 20)
        assertEquals(26, ran.world.tally())
        val log = InputLog("plain", seed = 3)
        val live = counted.world(3)
        repeat(20) {
            val input = pilot(live)
            log.record(live, input)
            rules.step(live, input)
        }
        assertEquals(ran.fingerprint, live.fingerprint())
        assertEquals(ran.fingerprint, log.play(counted, rules).fingerprint())
        for ((change, other) in mapOf("no setup" to plain, "another number" to plain.copy(setups = listOf(TallySetup(extra = 6))))) {
            val problem = assertFailsWith<IllegalArgumentException>(change) { log.play(other, rules) }
            assertTrue("another start" in problem.message.orEmpty(), "$change: ${problem.message}")
        }

        // The setup is known in a copy too, and a part that a phase made by itself before the first tick is still no other start.
        val copied = counted.world(3).also { it.parts["other"] = Tally(0) }.copy()
        assertEquals(log.start, InputLog("plain", seed = 3).also { it.record(copied, Input()) }.start)
    }

    @Test
    fun `Scenario · two worlds share nothing that a setup made`() {
        val first = counted.world(3)
        val second = counted.world(3)
        assertNotSame(first.parts["tally"], second.parts["tally"])
        rules.step(first, Input())
        assertEquals(7 to 6, first.tally() to second.tally())
    }

    @Test
    fun `Scenario · setups run in order and their mistakes are named`() {
        val order = mutableListOf<String>()
        fun setup(id: String) = object : Setup {
            override val name = id
            override fun make(world: World) = Tally(0).also { order += "$id after ${world.parts.keys}" }
        }
        plain.copy(setups = listOf(setup("b"), setup("a"))).world(1)
        assertEquals(listOf("b after []", "a after [b]"), order)

        val wrong = plain.copy(setups = listOf(TallySetup(1), TallySetup(-1)))
        assertEquals(listOf("Duplicate setup tally", "Tally of plain starts below 0"), wrong.problems())
        assertFailsWith<IllegalArgumentException> { wrong.world(1) }
        assertEquals(emptyList(), counted.problems())
        assertEquals(emptyMap(), plain.world(1).parts)
    }
}

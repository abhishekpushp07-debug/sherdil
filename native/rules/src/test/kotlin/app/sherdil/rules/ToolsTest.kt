package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import app.sherdil.rules.scenarios.range
import app.sherdil.rules.tools.BENCH_RULES
import app.sherdil.rules.tools.SAMPLES
import app.sherdil.rules.tools.WARM_UP
import app.sherdil.rules.tools.coverPilot
import app.sherdil.rules.tools.goldenProblems
import app.sherdil.rules.tools.limitOf
import app.sherdil.rules.tools.p99
import app.sherdil.rules.tools.parseSeeds
import app.sherdil.rules.tools.playRows
import app.sherdil.rules.tools.nightRange
import app.sherdil.rules.tools.shortFight
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ToolsTest {
    @Test
    fun `The scenario runner · a seed or a range is read`() {
        assertEquals(listOf(3L), parseSeeds("3").toList())
        assertEquals((1L..10L).toList(), parseSeeds("1-10").toList())
        assertEquals(listOf(4L), parseSeeds("4-4").toList())
        for (bad in listOf("", " ", "x", "-1", "1-", "-", "10-1", "1-2-3", "1.5", "1 - 2", "+3", "99999999999999999999", "1–3")) {
            assertFailsWith<IllegalArgumentException>("'$bad'") { parseSeeds(bad) }
        }
    }

    @Test
    fun `The scenario runner · one row for each seed`() {
        val rows = playRows("range", parseSeeds("1-3"), "random", maxTicks = 60)
        assertEquals(3, rows.size)
        rows.forEachIndexed { index, row ->
            assertTrue(Regex("range seed ${index + 1}: playing, 60 ticks, fingerprint [0-9a-f]{16}, kills \\d+ hp 100").matches(row), row)
        }
        assertEquals(3, rows.map { it.substringAfter("fingerprint ") }.toSet().size)
        val fought = playRows("range", parseSeeds("1"), "idle", maxTicks = 1800).single()
        assertTrue(fought.endsWith(", kills 2 hp 100"), fought)
        assertEquals(rows, playRows("range", parseSeeds("1-3"), "random", maxTicks = 60))
        assertFailsWith<IllegalArgumentException> { playRows("nowhere", parseSeeds("1"), "random", maxTicks = 60) }
        assertFailsWith<IllegalArgumentException> { playRows("range", parseSeeds("1"), "nobody", maxTicks = 60) }
    }

    @Test
    fun `Golden · one altered result names its seed`() {
        val right = listOf("range random 1 aa", "range random 2 bb", "range random 3 cc")
        assertEquals(emptyList(), goldenProblems(right, right))
        assertEquals(listOf("range random 2: expected bb, got b0"), goldenProblems(right, right.toMutableList().also { it[1] = "range random 2 b0" }))
        assertEquals(listOf("range random 3: expected cc, got nothing"), goldenProblems(right, right.dropLast(1)))
        assertEquals(listOf("range random 3: expected nothing, got cc"), goldenProblems(right.dropLast(1), right))
    }

    @Test
    fun `Golden · two results for one run never hide each other`() {
        val right = listOf("range random 1 aa", "range random 2 bb")
        val both = listOf("range random 2 b0") + right
        assertEquals(listOf("range random 2: expected b0 and bb, got bb"), goldenProblems(both, right))
        assertEquals(listOf("range random 2: expected bb, got b0 and bb"), goldenProblems(right, both))
        assertEquals(listOf("range random 2: expected b0 and bb, got b0 and bb"), goldenProblems(both, both))
    }

    @Test
    fun `Bench · the crowd has 200 foes and 400 items`() {
        val crowd = SCENARIOS.getValue("crowd")()
        assertEquals(200 to 400, crowd.foes.size to crowd.items.size)
        assertEquals(emptyList(), crowd.problems())
        assertEquals(crowd, SCENARIOS.getValue("crowd")())
        assertTrue(crowd.foes.map { it.kind }.toSet().size == FoeKind.entries.size)
    }

    @Test
    fun `Bench · p99 is the slowest of the fastest ninety nine in a hundred`() {
        assertEquals(99, p99(LongArray(100) { 100L - it }))
        assertEquals(990, p99(LongArray(1000) { it + 1L }))
        assertEquals(5, p99(longArrayOf(5)))
    }

    @Test
    fun `Bench · the runner meets cover and shoots while he is timed`() {
        val world = SCENARIOS.getValue("crowd")().world(seed = 1)
        val pilot = coverPilot(1)
        val bumps = mutableSetOf<Boolean>()
        val gaits = mutableSetOf<Gait>()
        var shooting = 0
        repeat(WARM_UP + SAMPLES) { tick ->
            val input = pilot(world)
            BENCH_RULES.step(world, input)
            if (tick < WARM_UP) return@repeat
            assertNotNull(world.soldier.gun, "His hands are empty on tick $tick")
            gaits += world.soldier.gait
            if (world.soldier.bumped) bumps += input.sprint
            if (world.events.any { it is Event.Shot }) shooting++
        }
        assertEquals(Status.PLAYING, world.status)
        assertEquals(setOf(true, false), bumps)
        assertTrue(gaits.containsAll(listOf(Gait.RUN, Gait.SPRINT)))
        // Fewer than one tick in a hundred would never show in the p99.
        assertTrue(shooting > SAMPLES / 100, "He fires on only $shooting timed ticks")
    }

    @Test
    fun `Tools · every golden fight loads the rifle and ends with the pistol`() {
        for (seed in 1L..5L) {
            val events = mutableListOf<Event>()
            val world = shortFight(seed) { events += it.events }
            assertTrue(Event.ReloadDone(Weapon.INSAS) in events, "Seed $seed never loads the rifle")
            assertEquals(7, events.count { it is Event.Shot && it.weapon == Weapon.INSAS }, "Seed $seed")
            assertTrue(events.any { it is Event.Shot && it.weapon == Weapon.PISTOL }, "Seed $seed never fires the pistol")
            assertEquals(Slot.SIDE, world.soldier.hand)
        }
    }

    @Test
    fun `Tools · darkness and the lamp both change the golden night`() {
        /** Metres to each target when he first fires at it. */
        fun reach(scenario: Scenario, seed: Long) = mutableMapOf<Long, Double>().also { reach ->
            shortFight(seed, scenario) { world ->
                val at = world.soldier.aim.target ?: return@shortFight
                if (world.events.any { it is Event.Shot }) reach.putIfAbsent(at, distance(world.soldier.pos, checkNotNull(world.foe(at)).pos))
            }
        }
        val far = 6L
        val early = (1L..5L).filter { seed -> reach(nightRange(), seed).getValue(far) > 40.0 }
        assertTrue(early.isNotEmpty(), "Under the lamp he fires at the second target from afar on some seed")
        for (seed in early) assertTrue((reach(nightRange().copy(lamps = emptyList()), seed)[far] ?: 0.0) < 40.0, "Seed $seed fires as far without the lamp")
    }

    @Test
    fun `Bench · a limit that nothing can break is refused`() {
        assertEquals(4.0, limitOf(emptyArray()))
        assertEquals(0.5, limitOf(arrayOf("0.5")))
        for (wrong in listOf("NaN", "Infinity", "0", "-1", "four")) assertFailsWith<IllegalArgumentException>(wrong) { limitOf(arrayOf(wrong)) }
    }
}

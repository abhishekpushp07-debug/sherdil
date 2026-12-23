package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import app.sherdil.rules.tools.coverPilot
import app.sherdil.rules.tools.goldenProblems
import app.sherdil.rules.tools.p99
import app.sherdil.rules.tools.parseSeeds
import app.sherdil.rules.tools.playRows
import app.sherdil.rules.tools.shortFight
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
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
    fun `Bench · the runner meets cover while he runs and while he sprints`() {
        val world = SCENARIOS.getValue("crowd")().world(seed = 1)
        val pilot = coverPilot(1)
        val bumps = mutableListOf<Boolean>()
        val gaits = mutableSetOf<Gait>()
        repeat(1200) {
            val input = pilot(world)
            Rules.BASE.step(world, input)
            gaits += world.soldier.gait
            if (world.soldier.bumped) bumps += input.sprint
        }
        assertEquals(setOf(true, false), bumps.toSet())
        assertTrue(gaits.containsAll(listOf(Gait.RUN, Gait.SPRINT)))
    }
}

package app.sherdil.ai.minds

import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** docs/v2/AI.md is the promise, and the rules are what really happens. */
class StateTableTest {
    private data class Row(val from: String, val whenever: String, val to: String, val reasons: String)

    private val spot = Vec2(20.0, 20.0)
    private val states = listOf(State.Routine, State.Suspicious(spot), State.Alert(spot), State.Combat(spot), State.Lost(spot))
        .associateBy { it.javaClass.simpleName }

    private val Changed.pair get() = from.javaClass.simpleName to to.javaClass.simpleName

    private val rows: List<Row> by lazy {
        File(System.getProperty("repo"), "docs/v2/AI.md").takeIf { it.exists() }?.readLines().orEmpty()
            .filter { it.startsWith("| ") }.drop(1)
            .map { line -> line.split("|").map { it.trim() } }.map { Row(it[1], it[2], it[3], it[4]) }
    }

    /** Brings about what each condition in the table says. */
    private val causes = mapOf<String, (World) -> Unit>(
        "awareness reaches 35" to { it.notice(35.0) },
        "awareness reaches 70" to { it.notice(70.0) },
        "awareness reaches 100 and he sees him" to { it.notice(100.0, now = true) },
        "he has looked for 8 to 12 s and nobody is there" to {},
        "he has not seen him for 1 s" to {},
        "he sees him again" to { it.notice(0.0, now = true) },
        "another 6 s pass" to {},
        "30 to 45 s pass without a sight or a sound" to {},
    )

    private fun World.notice(aware: Double, now: Boolean = false) {
        sense().aware = aware
        if (now) sense().see(this, spot, now = true) else sense().hear(this, spot)
    }

    /** The first change that the rules make of this beginning and this cause. */
    private fun played(from: String, whenever: String): Changed? {
        val world = field(Vec2(21.0, 20.0))
        world.mind().enter(states.getValue(from))
        causes.getValue(whenever)(world)
        repeat(1400) { world.play().firstNotNullOfOrNull { it as? Changed }?.let { return it } }
        return null
    }

    /** Every change that the rules make in long and eventful lives. */
    private val lived: Set<Pair<String, String>> by lazy {
        (1L..30L).flatMap { seed ->
            val world = field(Vec2(21.0, 20.0), seed = seed)
            List(40) {
                when (world.rng.below(5)) {
                    0 -> world.notice(35.0)
                    1 -> world.notice(70.0)
                    2 -> world.notice(100.0, now = true)
                    3 -> world.notice(50.0, now = true)
                    else -> world.sense().aware = 0.0
                }
                val first = world.play()
                world.sense().see(world, spot, tick = 0, now = false)
                first + world.play(world.rng.below(1400))
            }.flatten().filterIsInstance<Changed>().map { it.pair }
        }.toSet()
    }

    @Test
    fun `States · the doc table matches the code`() {
        assertEquals(11, rows.size, "Rows in docs/v2/AI.md")
        assertEquals(rows.size, rows.map { it.from to it.whenever }.toSet().size, "One row is written twice")
        for (row in rows) {
            val change = played(row.from, row.whenever)
            assertEquals(row.from to row.to, change?.pair, "$row")
            assertTrue("${change?.why}" in row.reasons.split(" or "), "$row, but the code says ${change?.why}")
        }
        assertEquals(rows.map { it.from to it.to }.toSet(), lived, "The changes in the table and those that really happen")
        assertEquals(Why.entries.map { it.name }.toSet(), rows.flatMap { it.reasons.split(" or ") }.toSet(), "The reasons")
    }

    @Test
    fun `States · a wrong or a missing row would be noticed`() {
        assertTrue(rows.isNotEmpty())
        for (row in rows) for (to in states.keys - row.to) assertNotEquals(to, played(row.from, row.whenever)?.pair?.second)
        for (row in rows) assertTrue(row.from to row.to in lived, "$row never happens")
    }
}

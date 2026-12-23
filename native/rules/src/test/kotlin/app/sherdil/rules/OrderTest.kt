package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class OrderTest {
    @Test
    fun `Order · ORDER,md lists the stages in step order`() {
        val written = Regex("""^\d+\. `(\w+)`""", RegexOption.MULTILINE)
            .findAll(Design.text("docs/v2/ORDER.md")).map { it.groupValues[1] }.toList()
        assertEquals(13, written.size)
        assertEquals(written, Stage.entries.map { it.name.lowercase() })
    }

    /** What each stage reads that an earlier stage of the same tick wrote, from the lines of ORDER.md. */
    private val reads = mapOf(
        Stage.STANCE to setOf(Stage.INPUT),
        Stage.MOVE to setOf(Stage.INPUT, Stage.STANCE),
        Stage.STAMINA to setOf(Stage.MOVE),
        Stage.NOISE to setOf(Stage.MOVE),
        Stage.SENSES to setOf(Stage.MOVE, Stage.NOISE),
        Stage.AI to setOf(Stage.SENSES),
        Stage.AIM to setOf(Stage.INPUT, Stage.AI),
        Stage.FIRE to setOf(Stage.INPUT, Stage.AIM),
        Stage.DAMAGE to setOf(Stage.FIRE),
        Stage.ITEMS to setOf(Stage.INPUT, Stage.DAMAGE),
        Stage.OBJECTIVES to setOf(Stage.DAMAGE, Stage.ITEMS),
        Stage.END to setOf(Stage.DAMAGE, Stage.OBJECTIVES),
    )

    /** Each stage folds what it reads into its own value, so reading a stale value changes the result. */
    private fun trace(order: List<Stage>): Map<Stage, Long> {
        val values = Stage.entries.associateWithTo(mutableMapOf()) { 1L }
        var rules = Rules.EMPTY
        for (stage in Stage.entries) rules = rules.with(stage) {
            values[stage] = reads[stage].orEmpty().fold(values.getValue(stage) * 31 + stage.ordinal) { sum, other ->
                sum * 31 + values.getValue(other)
            }
        }
        val world = World(seed = 1, size = Size(9.0, 9.0), soldier = Soldier(0, Vec2(4.0, 4.0), 100.0), nextId = 1)
        repeat(2) { rules.step(world, Input(), order) }
        assertEquals(2, world.tick)
        return values
    }

    @Test
    fun `Order · swapping any two dependent stages is caught`() {
        val right = trace(Stage.entries)
        var dependent = 0
        for ((reader, sources) in reads) for (source in sources) {
            val swapped = Stage.entries.toMutableList().apply {
                this[reader.ordinal] = source
                this[source.ordinal] = reader
            }
            assertNotEquals(right, trace(swapped), "$source and $reader")
            dependent++
        }
        assertEquals(19, dependent)
    }

    @Test
    fun `Order · a stage runs every rule added to it, oldest first`() {
        val seen = mutableListOf<String>()
        val rules = Rules.EMPTY.with(Stage.AI) { seen += "first" }.with(Stage.AI) { seen += "second" }.with(Stage.INPUT) { seen += "input" }
        val world = World(seed = 1, size = Size(9.0, 9.0), soldier = Soldier(0, Vec2(4.0, 4.0), 100.0), nextId = 1)
        rules.step(world, Input())
        assertEquals(listOf("input", "first", "second"), seen)
        Rules.EMPTY.step(world, Input())
        assertEquals(3, seen.size)
    }
}

package app.sherdil.save

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Options
import app.sherdil.rules.Slot
import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

/**
 * Records that were written once and are never written again. When a test here fails after a change to the layout,
 * add a step to MIGRATIONS and freeze one record of the new format beside the old ones.
 */
class FrozenTest {
    private fun frozen(format: Int): ByteArray {
        val bytes = checkNotNull(javaClass.getResource("/format$format.save")).readBytes()
        assertEquals(format, bytes.intAt(FORMAT_AT))
        // An edit to the range is not a change of layout, so the record gets the content of today's range.
        val content = HEADER_AT + 4 + 4 + "range".length
        val today = range().content
        return bytes.withInt(content, (today shr 32).toInt()).withInt(content + 4, today.toInt()).resealed()
    }

    @Test
    fun `Frozen · a save from the first format opens as the same run today, every time`() {
        val old = frozen(format = 1)
        val kept = old.copyOf()
        // He never drew his pistol by himself before the option existed.
        val expected = fullWorld(Options(Difficulty.COMMANDO, autoReload = true, autoSidearm = false))

        repeat(2) {
            val opened = records().opened(old)
            assertSameWorld(expected, opened.world)
            assertEquals(1, opened.header.format)
            assertEquals(37, opened.world.soldier[Slot.LONG1]?.rounds)
            assertContentEquals(kept, old)
        }
    }

    @Test
    fun `Frozen · today's format has not moved a single byte`() {
        val frozen = frozen(format = 2)

        assertContentEquals(frozen, records().save(fullWorld()))
        assertSameWorld(fullWorld(), records().opened(frozen).world)
    }
}

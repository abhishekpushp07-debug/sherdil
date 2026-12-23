package app.sherdil.save

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Options
import app.sherdil.rules.Slot
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

/**
 * Records exactly as a player's phone would hold them. Until N034.30 the freeze task may write them again, because no
 * player has one yet. After that they are never written again, and when one stops opening, players lose their saves.
 * A change to the layout then needs a step in MIGRATIONS and one more frozen record beside the old ones.
 */
class FrozenTest {
    private fun frozen(format: Int) = checkNotNull(javaClass.getResource("/format$format.save")).readBytes()

    @Test
    fun `Frozen · a save from the first format opens as the same run today, every time`() {
        val old = frozen(format = 1)
        val kept = old.copyOf()
        // He never drew his pistol by himself before the option existed.
        val expected = fullWorld(Options(Difficulty.COMMANDO, autoReload = false, autoSidearm = false))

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

        assertContentEquals(frozen, records().saveFull(fullWorld()))
        val opened = records().opened(frozen)
        assertSameWorld(fullWorld(), opened.world)
        assertEquals(mapOf(1L to 2.0), (opened.sitting as Memory).lastSeen)
    }
}

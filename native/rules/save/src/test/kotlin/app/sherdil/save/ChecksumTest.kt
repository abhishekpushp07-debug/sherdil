package app.sherdil.save

import app.sherdil.rules.Calibre
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.fail

class ChecksumTest {
    private val live = fullWorld()
    private val saved = records().save(live)

    @Test
    fun `Checksum · one changed byte anywhere is damage, and the gear in play stays as it was`() {
        val before = live.copy()
        val untouched = Records(RULES, { fail("A world was started") })
        for (at in saved.indices) for (bit in 0..7) {
            val bytes = saved.copyOf().also { it[at] = (it[at].toInt() xor (1 shl bit)).toByte() }
            val kept = bytes.copyOf()
            val reading = untouched.read(bytes)
            if (reading !is Reading.Damaged) fail("Bit $bit of byte $at gave $reading")
            assertContentEquals(kept, bytes)
        }
        assertSameWorld(before, live)
    }

    @Test
    fun `Checksum · without it, a changed count of rounds would open as other rounds`() {
        val at = String(saved, Charsets.ISO_8859_1).indexOf("MM762") + "MM762".length
        assertEquals(61, saved.intAt(at))
        val changed = saved.withInt(at, 63)

        assertIs<Reading.Damaged>(records().read(changed))
        assertEquals(63, records().opened(changed.resealed()).world.soldier.ammo[Calibre.MM762])
    }
}

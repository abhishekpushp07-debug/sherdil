package app.sherdil.save

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertContentEquals
import kotlin.test.assertIs
import kotlin.test.fail

class FormatTest {
    private val saved = records().save(played(ticks = 3))
    private val format = saved.intAt(FORMAT_AT)
    private val untouched = Records(RULES, { fail("A world was started") })

    @Test
    fun `Format · a save from a newer game is called too new and keeps its bytes`() {
        val newer = saved.withInt(FORMAT_AT, format + 1).resealed()
        val kept = newer.copyOf()

        assertContains(assertIs<Reading.TooNew>(untouched.read(newer)).reason, "${format + 1}")
        assertContentEquals(kept, newer)
    }

    @Test
    fun `Format · a newer game may change everything inside, its header too`() {
        val strange = saved.copyOf().also { it.fill(0x5a, HEADER_AT, it.size) }.withInt(FORMAT_AT, Int.MAX_VALUE).resealed()
        assertIs<Reading.TooNew>(untouched.read(strange))
    }

    @Test
    fun `Format · a damaged format number is damage, or no save could ever replace it`() {
        assertIs<Reading.Damaged>(untouched.read(saved.withInt(FORMAT_AT, format + 1)))
        for (never in listOf(0, -1, Int.MIN_VALUE)) assertIs<Reading.Unsupported>(untouched.read(saved.withInt(FORMAT_AT, never).resealed()))
    }
}

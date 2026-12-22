package app.sherdil.save

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertIs
import kotlin.test.fail

class SizeTest {
    private val saved = records().save(played(ticks = 3))

    /** No world can begin without its place, so nobody may even ask for one. */
    private val untouched = Records(RULES, { fail("A world was started") })

    private fun assertDamaged(bytes: ByteArray, what: String) {
        val reading = untouched.read(bytes)
        if (reading !is Reading.Damaged) fail("$what gave $reading")
    }

    @Test
    fun `Size · a save cut short at any byte is refused before a world is started`() {
        for (length in saved.indices) assertDamaged(saved.copyOf(length), "$length of ${saved.size} bytes")
    }

    @Test
    fun `Size · a length that does not match the file is refused before it can claim memory`() {
        for (at in listOf(HEADER_SIZE_AT, PAYLOAD_SIZE_AT)) {
            val right = saved.intAt(at)
            for (wrong in listOf(Int.MIN_VALUE, -1, 0, right - 1, right + 1, Int.MAX_VALUE)) {
                assertDamaged(saved.withInt(at, wrong).resealed(), "Length $wrong instead of $right")
            }
        }
        assertDamaged((saved + 0).resealed(), "One byte too many")
        // Together these two overflow back to the right sum.
        val header = saved.intAt(HEADER_SIZE_AT)
        val payload = saved.intAt(PAYLOAD_SIZE_AT)
        assertDamaged(saved.withInt(HEADER_SIZE_AT, header + Int.MIN_VALUE).withInt(PAYLOAD_SIZE_AT, payload + Int.MIN_VALUE).resealed(), "Two wrong lengths")
    }

    @Test
    fun `Size · a huge count inside the header is refused before it can claim memory`() {
        val scenarioLength = HEADER_AT + 4
        assertDamaged(saved.withInt(scenarioLength, Int.MAX_VALUE).resealed(), "A scenario name of two gigabytes")
    }

    @Test
    fun `Size · bytes that nobody reads are refused in the header and in the payload`() {
        val magic = saved.intAt(0)
        val whole = Envelope.open(magic, saved)
        for (padded in listOf(Envelope(whole.format, whole.header + 0, whole.payload), Envelope(whole.format, whole.header, whole.payload + 0))) {
            assertContains(assertIs<Reading.Damaged>(records().read(padded.seal(magic))).reason, "1 bytes too many")
        }
    }

    @Test
    fun `Size · a save larger than the limit is refused although its lengths match`() {
        val extra = Records.MAX_BYTES + 1 - saved.size
        val huge = saved.copyOf(Records.MAX_BYTES + 1).withInt(PAYLOAD_SIZE_AT, saved.intAt(PAYLOAD_SIZE_AT) + extra).resealed()
        val reading = untouched.read(huge)
        assertContains(assertIs<Reading.Damaged>(reading).reason, "too large")
    }
}

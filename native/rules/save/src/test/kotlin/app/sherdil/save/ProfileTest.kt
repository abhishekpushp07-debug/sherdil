package app.sherdil.save

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class ProfileTest {
    private val profile = Profile(Language.HINDI, setOf(Claim(attempt = 2, "step 3"), Claim(attempt = 1, "step 3")), izzat = 64, counted = setOf(1, 5_000_000_007))

    @Test
    fun `Profile · language, claimed results and izzat come back from the file`() = assertEquals(profile, Profile.read(profile.write()))

    @Test
    fun `Profile · a damaged or newer profile is not read, and neither is a checkpoint`() {
        val bytes = profile.write()
        for (at in bytes.indices) assertNull(Profile.read(bytes.copyOf().also { it[at] = (it[at] + 1).toByte() }), "Byte $at")
        val newer = bytes.withInt(FORMAT_AT, 2).resealed()
        assertNull(Profile.read(newer))
        for ((file, isNewer) in listOf(newer to true, bytes to false, bytes.withInt(FORMAT_AT, 2) to false, records().save(played(ticks = 1)) to false)) {
            assertEquals(isNewer, Profile.isNewer(file))
        }
        assertNull(Profile.read(records().save(played(ticks = 1))))
        assertNull(Profile.read(ByteArray(0)))
    }

    @Test
    fun `Profile · an attempt number above 32 bits comes back whole`() {
        val profile = Profile(Language.ENGLISH, setOf(Claim(attempt = 5_000_000_007, "step 3")))
        assertEquals(profile, Profile.read(profile.write()))
    }

    @Test
    fun `Profile · the attempt that began last is still the last one after loading, whatever its number`() {
        assertEquals(listOf(8L, 3L, 5L), Profile.read(Profile(attempts = setOf(8, 3, 5)).write())!!.attempts.toList())
    }

    @Test
    fun `Profile · izzat outside its range is refused`() {
        for (izzat in listOf(-1, 101)) assertFailsWith<IllegalArgumentException> { Profile(izzat = izzat) }
        val bytes = Profile(izzat = 64).write()
        // After it come the counted attempts, the chosen level, the wins and the checksum.
        val at = bytes.size - Int.SIZE_BYTES * 5 - "JAWAN".length
        assertEquals(64, bytes.intAt(at))
        assertNull(Profile.read(bytes.withInt(at, 101).resealed()))
    }

    @Test
    fun `Profile · bytes that nobody reads are refused, and its first bytes are not those of a checkpoint`() {
        val magic = profile.write().intAt(0)
        val whole = Envelope.open(magic, profile.write())
        assertNull(Profile.read(Envelope(whole.format, whole.header, whole.payload + 0).seal(magic)))
        assertNotEquals(records().save(played(ticks = 1)).intAt(0), magic)
    }
}

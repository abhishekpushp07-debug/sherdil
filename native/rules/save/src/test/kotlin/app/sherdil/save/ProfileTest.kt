package app.sherdil.save

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProfileTest {
    private val profile = Profile(Language.HINDI, setOf(Claim(attempt = 2, "step 3"), Claim(attempt = 1, "step 3")))

    @Test
    fun `Profile · language and claimed results come back from the file`() = assertEquals(profile, Profile.read(profile.write()))

    @Test
    fun `Profile · a damaged or newer profile is not read, and neither is a checkpoint`() {
        val bytes = profile.write()
        for (at in bytes.indices) assertNull(Profile.read(bytes.copyOf().also { it[at] = (it[at] + 1).toByte() }), "Byte $at")
        assertNull(Profile.read(bytes.withInt(FORMAT_AT, 2).resealed()))
        assertNull(Profile.read(records().save(played(ticks = 1))))
        assertNull(Profile.read(ByteArray(0)))
    }
}

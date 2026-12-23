package app.sherdil.ai.n027

import app.sherdil.save.assertPartIsSaved
import kotlin.test.Test
import kotlin.test.assertEquals

class SaveTest {
    /** The guard changes one field at a time and names each one that does not come back. */
    @Test
    fun `Director · a save keeps everything it remembers`() {
        assertEquals("n027" to 1, DirectorCodec.name to DirectorCodec.version)
        assertPartIsSaved(DirectorCodec, Director().apply {
            intensity = 42.5
            lastFight = 7
            easedAt = 5
            lived += mapOf(1L to 3L, 2L to 4L)
            wounded += listOf(1L, 2L)
        })
    }
}

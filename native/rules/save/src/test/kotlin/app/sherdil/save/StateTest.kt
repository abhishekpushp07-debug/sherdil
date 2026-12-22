package app.sherdil.save

import app.sherdil.rules.Calibre
import app.sherdil.rules.Slot
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals

class StateTest {
    @Test
    fun `State · a world comes back exactly as it was saved`() {
        val world = busyWorld()
        val opened = records().opened(records().save(world)).world

        assertSameWorld(world, opened)
        assertEquals(world.fingerprint(), opened.fingerprint())
        assertEquals(37, opened.soldier[Slot.LONG1]?.rounds)
        assertEquals(61, opened.soldier.ammo[Calibre.MM762])
    }
}

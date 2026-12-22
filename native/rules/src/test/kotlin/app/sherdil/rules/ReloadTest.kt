package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals

class ReloadTest {
    @Test
    fun `Reload · firing empties the magazine`() {
        val world = duel()
        val gun = world.soldier.gun!!
        world.soldier.ammo.take(Calibre.MM556, 90)
        var shots = 0
        var dry = 0
        repeat(20 * TICKS_PER_SECOND) {
            val events = world.play()
            val fired = events.count { it is Event.Shot }
            shots += fired
            assertEquals(20 - shots, gun.rounds, "Tick ${world.tick}")
            val ranOut = events.count { it is Event.Dry }
            assertEquals(if (fired > 0 && gun.rounds == 0) 1 else 0, ranOut, "Tick ${world.tick}")
            dry += ranOut
        }
        assertEquals(20, shots)
        assertEquals(1, dry)
        assertEquals(1, world.visible.size, "The foe is still there to be shot at")
    }
}

package app.sherdil.firstnight

import app.sherdil.rules.Input
import app.sherdil.rules.SUPPRESSOR
import app.sherdil.rules.Slot
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SuppressorCacheTest {
    @Test
    fun `Cache · it yields one suppressor, which goes onto his pistol and makes it quiet`() {
        val night = Played()
        val pistol = night.world.newGun(Weapon.PISTOL)
        night.man[Slot.SIDE] = pistol
        val hidden = checkNotNull(chowki7().cache)
        night.walk(Vec2(112.5, 138.0), Vec2(112.5, 119.4))
        assertEquals(1, night.world.items.count { it.itemId == SUPPRESSOR })
        night.take(hidden)
        night.take(hidden)
        assertTrue(night.night.cacheFound)
        assertEquals(listOf(SUPPRESSOR), pistol.attachments)
        assertEquals(0, night.world.items.count { it.itemId == SUPPRESSOR } + night.man.bag.count { it.itemId == SUPPRESSOR })
        assertEquals(11.25, pistol.noise)
        night.step(Input())
        assertEquals(listOf(SUPPRESSOR), night.world.copy().soldier[Slot.SIDE]?.attachments)
    }
}

package app.sherdil.game.night

import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class FieldReadoutTest {
    @Test fun roundsFollowTheGunAndDoNotCountASecondCalibreAsReserve() {
        val man = NightSession().world.soldier
        val first = man.readAmmo(0)
        assertEquals(20, first.rounds)
        assertEquals(40, first.spare)
        assertEquals("5.56", first.calibre)
        assertEquals("Ball", first.kind)
        man[Slot.LONG1] = Gun(501L, Weapon.AK, 13).also { it.ammoType = "tracer" }
        man.hand = Slot.LONG1
        val second = man.readAmmo(0)
        assertEquals("7.62", second.calibre)
        assertEquals("Tracer", second.kind)
        assertEquals(13, second.rounds)
        assertEquals(0, second.spare)
        assertFalse(second.low)
        man[Slot.LONG1] = null
        assertEquals(0, man.readAmmo(0).rounds)
        assertFalse(man.readAmmo(0).pulse)
    }

    @Test fun aQuarterStartsASlowWarningAndReloadCancelsIt() {
        val man = NightSession().world.soldier
        val gun = requireNotNull(man.gun)
        gun.rounds = 6
        assertFalse(man.readAmmo(1).low)
        gun.rounds = 5
        assertTrue(man.readAmmo(0).pulse)
        assertFalse(man.readAmmo(16).pulse)
        assertTrue(man.readAmmo(16).low)
        assertTrue(man.readAmmo(30).pulse)
        gun.rounds = gun.weapon.magazine
        assertFalse(man.readAmmo(31).pulse)
    }
}

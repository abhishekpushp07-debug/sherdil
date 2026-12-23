package app.sherdil.game.night

import app.sherdil.rules.*
import kotlin.math.pow
import org.junit.Assert.*
import org.junit.Test

class LowCountTest {
    @Test fun theLowCountReadsWithoutColourThroughoutBothPulseHalves() {
        val man = NightSession().world.soldier
        for (weapon in Weapon.entries) {
            val cal = weapon.calibre ?: continue
            man.hand = if (weapon == Weapon.PISTOL) Slot.SIDE else Slot.LONG0
            val gun = Gun(700L, weapon)
            man[man.hand] = gun
            man.ammo.add(cal, cal.carry)
            val low = weapon.magazine / 4
            for (rounds in listOf(0, low, low + 1, weapon.magazine)) {
                gun.rounds = rounds
                val count = "$rounds / ${cal.carry}"
                val expected = if (rounds <= low) "! $count" else count
                for (time in listOf(0L, 15L, 30L)) {
                    val ammo = man.readAmmo(time)
                    assertEquals(weapon.id, expected, ammo.countLabel)
                    assertEquals(weapon.id, rounds <= low, ammo.warningStrip != 0)
                }
            }
        }
        man.hand = Slot.KHUKRI
        assertEquals(0, man.readAmmo(0).warningStrip)
        assertEquals("", man.readAmmo(0).countLabel)
    }

    @Test fun aDrySingleShotWeaponShowsASteadyStripWithoutALowMagazinePulse() {
        val man = NightSession().world.soldier
        for (weapon in listOf(Weapon.UBGL, Weapon.ROCKET)) {
            val gun = Gun(701L, weapon, 0)
            man[Slot.LONG0] = gun
            val empty = man.readAmmo(0L)
            assertFalse(empty.low)
            assertFalse(empty.pulse)
            assertNotEquals(0, empty.warningStrip)
            assertEquals(empty.warningStrip, man.readAmmo(15L).warningStrip)
            gun.rounds = 1
            assertEquals(0, man.readAmmo(30L).warningStrip)
        }
    }

    @Test fun theLargestMagazineAndThreeDigitReserveFitWithAndWithoutAWarning() = with(AmmoText) {
        // Roboto Medium 28. "! 25 / 150" advances 119.07 and "100 / 150" advances 120.50.
        val man = NightSession().world.soldier
        man[Slot.LONG0] = Gun(701L, Weapon.LMG)
        man.ammo.add(Calibre.MM762, 150)
        assertEquals("100 / 150", man.readAmmo(0L).countLabel)
        assertTrue(121f * roundsSize / 28f + 16f < divider)
        requireNotNull(man.gun).rounds = 25
        assertEquals("! 25 / 150", man.readAmmo(0L).countLabel)
        assertTrue(120f * roundsSize / 28f + 12f < divider - 2 * warningInset)
        assertTrue(titleY + 5f < warningTop)
        assertTrue(warningTop < warningBaseline - 21f)
        assertTrue(warningBaseline + 2f < warningBottom)
        assertTrue(warningBottom < detailY - 18f)
    }

    @Test fun bothWarningFillsContrastWithTheDigitsEvenInGreyscale() {
        fun luminance(rgb: Int): Double {
            fun component(shift: Int): Double {
                val s = (rgb.ushr(shift) and 255) / 255.0
                return if (s <= .04045) s / 12.92 else ((s + .055) / 1.055).pow(2.4)
            }
            return .2126 * component(16) + .7152 * component(8) + .0722 * component(0)
        }
        val man = NightSession().world.soldier
        requireNotNull(man.gun).rounds = 0
        val bright = man.readAmmo(0L).warningStrip
        val dim = man.readAmmo(15L).warningStrip
        assertEquals(bright, man.readAmmo(30L).warningStrip)
        for (strip in listOf(bright, dim)) {
            assertEquals(255, strip.ushr(24))
            assertTrue((luminance(strip) + .05) / (luminance(AmmoText.warningInk) + .05) >= 7.0)
        }
        assertTrue((luminance(bright) + .05) / (luminance(dim) + .05) > 1.4)
    }
}

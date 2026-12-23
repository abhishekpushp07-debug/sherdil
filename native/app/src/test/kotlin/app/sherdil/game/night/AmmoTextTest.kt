package app.sherdil.game.night

import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class AmmoTextTest {
    @Test fun theWeaponAndFireLinesFitAtTheSmallScreenMinimum() = with(AmmoText) {
        assertTrue(titleSize >= 24f && detailSize >= 24f && modeSize >= 24f && swapSize >= 24f)
        // Roboto Medium extrema at 24, with the rounds and slash at 28.
        assertTrue(titleY - 18f * titleSize / 24f >= 3f)
        assertTrue(titleY + 5f * titleSize / 24f < roundsY - 21f * roundsSize / 28f)
        assertTrue(roundsY + 2f * roundsSize / 28f < detailY - 18f * detailSize / 24f)
        assertTrue(detailY + 5.2f * detailSize / 24f <= 82f - 2f)
        assertTrue(121f * roundsSize / 28f + 16f <= divider) // 100 / 150
        assertTrue(63f * modeSize / 24f + 16f <= 256f - divider) // AUTO
        assertEquals(1f, fit(0f), 0f)
        assertEquals(1f, fit(138f), 0f)
        assertTrue(fit(139f) < 1f)
    }

    @Test fun everyWeaponKeepsADistinctRecognisableNameWithinSwitch() {
        // Rounded-up Roboto Medium advances at 24 units, keyed by the authored weapon IDs.
        val labels = mapOf(
            "khukri" to ("Khukri" to 69f), "pistol" to ("9 mm Pistol" to 129f),
            "smg" to ("Carbine 9 mm" to 151f), "shotgun" to ("12-bore Pump" to 153f),
            "insas" to ("INSAS 5.56" to 123f), "ak" to ("AK 7.62" to 85f),
            "carbine" to ("Commando" to 125f), "lmg" to ("MMG 7.62" to 112f),
            "dmr" to ("Nishanchi" to 108f), "sniper" to ("Sher Nazar" to 119f),
            "ubgl" to ("UBGL 40 mm" to 142f), "rocket" to ("84mm Rocket" to 150f),
        )
        assertEquals(labels.keys, Weapon.entries.map { it.id }.toSet())
        assertEquals(labels.size, Weapon.entries.map { it.fieldName }.toSet().size)
        // The full catalogue title "Commando Carbine 5.56" cannot fit legibly.
        assertTrue(AmmoText.fit(268f) < .85f)
        for (weapon in Weapon.entries) {
            val (name, advance) = labels.getValue(weapon.id)
            assertEquals(weapon.id, name, weapon.fieldName)
            for (size in listOf(AmmoText.titleSize, AmmoText.swapSize)) {
                val width = advance * size / 24f
                assertTrue(weapon.id, AmmoText.fit(width) in .85f..1f)
                assertTrue(weapon.id, width * AmmoText.fit(width) + 16f <= 155f)
            }
        }
    }

    @Test fun everyRoundKeepsItsCalibreAndTypeFromTheFullIdOrShortCode() {
        val labels = mapOf(
            "ammo_9mm_ball" to ("9mm Ball" to 102f), "ammo_9mm_subsonic" to ("9mm Subsonic" to 161f),
            "ammo_5.56_ball" to ("5.56 Ball" to 94f), "ammo_5.56_ap" to ("5.56 AP" to 85f),
            "ammo_5.56_tracer" to ("5.56 Tracer" to 124f), "ammo_7.62_ball" to ("7.62 Ball" to 94f),
            "ammo_7.62_ap" to ("7.62 AP" to 85f), "ammo_7.62_subsonic" to ("7.62 Subsonic" to 154f),
            "ammo_7.62_tracer" to ("7.62 Tracer" to 124f), "ammo_12b_ball" to ("12b Ball" to 88f),
            "ammo_12b_incendiary" to ("12b Incendiary" to 159f), "ammo_12b_slug" to ("12b Slug" to 95f),
            "ammo_.338_ball" to (".338 Ball" to 94f), "ammo_.338_ap" to (".338 AP" to 85f),
            "ammo_40mm_ball" to ("40mm Ball" to 116f), "ammo_84mm_ball" to ("84mm Ball" to 116f),
        )
        val items = ITEM_ROWS.filter { it.kind == ItemKind.AMMO }
        assertEquals(labels.keys, items.map { it.id }.toSet())
        val man = NightSession().world.soldier
        for (row in items) {
            val weapon = Weapon.entries.first { it.calibre == row.calibre }
            man.hand = if (weapon == Weapon.PISTOL) Slot.SIDE else Slot.LONG0
            val gun = Gun(500L, weapon)
            man[man.hand] = gun
            val (label, advance) = labels.getValue(row.id)
            for (id in listOf(row.id, row.id.substringAfterLast('_'))) {
                gun.ammoType = id
                assertEquals(id, label, man.readAmmo(0L).detail)
            }
            if (row.id.endsWith("_ball")) {
                gun.ammoType = null
                assertEquals(label, man.readAmmo(0L).detail)
            }
            val width = advance * AmmoText.detailSize / 24f
            val scale = AmmoText.fit(width)
            assertTrue(row.id, scale in .85f..1f)
            assertTrue(row.id, width * scale + 14f <= AmmoText.divider)
        }
        man.hand = Slot.KHUKRI
        assertEquals("", man.readAmmo(0L).detail)
    }
}

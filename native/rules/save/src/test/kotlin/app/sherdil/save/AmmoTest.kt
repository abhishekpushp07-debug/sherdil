package app.sherdil.save

import app.sherdil.rules.Calibre
import app.sherdil.rules.FireMode
import app.sherdil.rules.Gun
import app.sherdil.rules.Slot
import app.sherdil.rules.Weapon
import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertEquals

class AmmoTest {
    private fun Gun?.facts() = this?.run { listOf(serial, weapon, rounds, mode, bloom, bloomIdleTicks, cooldown, burstShots) }

    @Test
    fun `Ammo · a round in the chamber, half a belt and every loose round come back unchanged`() {
        val world = range().world(seed = 7)
        val soldier = world.soldier
        soldier.gun!!.rounds = 21
        soldier.gun!!.mode = FireMode.SINGLE
        soldier.gun!!.cooldown = 0.25
        soldier[Slot.LONG1] = world.newGun(Weapon.LMG, rounds = 37).also {
            it.bloom = 0.5
            it.bloomIdleTicks = 2
        }
        world.addItem("ak", soldier.pos, gun = world.newGun(Weapon.AK, rounds = 0).also { it.burstShots = 1 })
        listOf(7, 11, 13, 17, 19, 3, 2).zip(Calibre.entries) { count, calibre ->
            soldier.ammo.take(calibre, 150)
            soldier.ammo.add(calibre, count)
        }

        val loaded = records().opened(records().save(world)).world
        assertEquals(listOf(8L, Weapon.INSAS, 21, FireMode.SINGLE, 0.0, 0, 0.25, 0), loaded.soldier[Slot.LONG0].facts())
        assertEquals(listOf(10L, Weapon.LMG, 37, FireMode.BURST, 0.5, 2, 0.0, 0), loaded.soldier[Slot.LONG1].facts())
        assertEquals(listOf(9L, Weapon.PISTOL, 13, FireMode.SINGLE, 0.0, 0, 0.0, 0), loaded.soldier[Slot.SIDE].facts())
        assertEquals(listOf(11L, Weapon.AK, 0, FireMode.BURST, 0.0, 0, 0.0, 1), loaded.items.last().gun.facts())
        assertEquals(listOf(7, 11, 13, 17, 19, 3, 2), Calibre.entries.map { loaded.soldier.ammo[it] })
    }
}

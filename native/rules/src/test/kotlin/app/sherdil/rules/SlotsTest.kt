package app.sherdil.rules

import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SlotsTest {
    private fun World.carried() = Slot.entries.map { soldier[it]?.weapon }

    @Test
    fun `Slots · two long, one sidearm, one khukri`() {
        val world = range().world(seed = 7)
        val soldier = world.soldier
        assertEquals(Slot.LONG0, soldier.hand)
        assertEquals(listOf(Weapon.INSAS, null, Weapon.PISTOL, null), world.carried())
        assertEquals(listOf(20, 13), listOf(Slot.LONG0, Slot.SIDE).map { soldier[it]?.rounds })
        assertFalse(soldier.heavyGun)

        assertFalse(putGun(soldier, world.newGun(Weapon.PISTOL)), "A second pistol has no place, even beside an empty long one")
        assertFalse(putGun(soldier, soldier.gun!!), "The gun he holds cannot be in two places")
        val machineGun = world.newGun(Weapon.LMG, rounds = 7)
        assertTrue(putGun(soldier, machineGun))
        assertSame(machineGun, soldier[Slot.LONG1])
        assertEquals(7, machineGun.rounds)
        assertTrue(soldier.heavyGun, "A machine gun is heavy on his back too")
        assertFalse(putGun(soldier, world.newGun(Weapon.AK)), "A third long gun is refused")
        assertEquals(listOf(Weapon.INSAS, Weapon.LMG, Weapon.PISTOL, null), world.carried())

        repeat(swapTicks(Weapon.KHUKRI)) { Rules.BASE.step(world, Input(swap = Slot.KHUKRI)) }
        assertEquals(Slot.KHUKRI, soldier.hand)
        assertNull(soldier.gun)
        assertEquals(listOf(Weapon.INSAS, Weapon.LMG, Weapon.PISTOL, null), world.carried())
    }

    @Test
    fun `Slots · every weapon goes only where it fits`() {
        val authored = Design.table("weapons").asJsonArray.associate { it.asJsonObject.need("id").asString to it.asJsonObject.need("cls").asString }
        for (weapon in Weapon.entries - Weapon.KHUKRI) {
            val places = if (authored[weapon.id] == "pistol") listOf(Slot.SIDE) else listOf(Slot.LONG0, Slot.LONG1)
            for (slot in Slot.entries) {
                val world = range().world(seed = 7)
                val put = { world.soldier[slot] = world.newGun(weapon) }
                if (slot in places) put() else assertFailsWith<IllegalArgumentException>("${weapon.id} in $slot") { put() }
            }

            val empty = range().world(seed = 7).also { for (slot in listOf(Slot.LONG0, Slot.SIDE)) it.soldier[slot] = null }
            assertTrue(putGun(empty.soldier, empty.newGun(weapon)))
            assertEquals(weapon, empty.soldier[places.first()]?.weapon)

            val finder = range().world(seed = 7)
            val found = finder.newGun(weapon, rounds = 0)
            val item = finder.addItem(weapon.id, finder.soldier.pos, gun = found)
            assertTrue(takeGun(finder, finder.items.first { it.id == item }))
            assertSame(found, finder.soldier[places.last()], "The ground obeys the same places")
        }
    }
}

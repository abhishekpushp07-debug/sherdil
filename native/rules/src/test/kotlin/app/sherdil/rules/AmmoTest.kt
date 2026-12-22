package app.sherdil.rules

import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AmmoTest {
    @Test
    fun `Ammo · seven calibres match the table`() {
        val table = Design.table("ammo").asJsonObject.need("calibres").asJsonObject.entrySet().associate { (id, row) ->
            id to (row.asJsonObject.number("weight") to row.asJsonObject.number("carry"))
        }
        assertEquals(7, table.size)
        assertEquals(table, Calibre.entries.associate { it.id to (it.weight to it.carry.toDouble()) })
    }

    @Test
    fun `Ammo · a weapon takes only its calibre`() {
        val authored = Design.table("weapons").asJsonArray.associate { row ->
            val calibre = row.asJsonObject.need("cal")
            row.asJsonObject.need("id").asString to if (calibre.isJsonNull) emptyList() else listOf(calibre.asString)
        }
        assertEquals(12, authored.size)
        assertEquals(emptyList(), authored["khukri"])
        assertEquals(authored, Weapon.entries.associate { gun -> gun.id to Calibre.entries.filter(gun::accepts).map { it.id } })
    }

    private fun Reserve.all() = Calibre.entries.associateWith { this[it] }

    @Test
    fun `Ammo · reserve stops at the carry limit`() {
        val ammo = range().world(seed = 7).soldier.ammo
        val start = Calibre.entries.associateWith { 0 } + mapOf(Calibre.MM556 to 90, Calibre.MM9 to 26)
        assertEquals(start, ammo.all())

        assertEquals(0, ammo.add(Calibre.MM556, 10))
        assertEquals(150, ammo.add(Calibre.MM556, 200), "What does not fit comes back")
        assertEquals(start + (Calibre.MM556 to 150), ammo.all(), "The other calibres stay as they were")
        assertEquals(start, range().world(seed = 7).soldier.ammo.all(), "Another soldier has his own rounds")

        for (calibre in Calibre.entries) {
            val pocket = Reserve(calibre to calibre.carry - 1)
            assertEquals(1, pocket.add(calibre, 2))
            assertEquals(1, pocket.add(calibre, 1), "Full")
            assertEquals(calibre.carry, pocket[calibre])
            assertEquals(calibre.carry, pocket.take(calibre, calibre.carry + 5), "Only what is there comes out")
            assertEquals(0, pocket[calibre])
        }
        assertFailsWith<IllegalArgumentException> { ammo.add(Calibre.MM556, -1) }
        assertFailsWith<IllegalArgumentException> { ammo.take(Calibre.MM556, -1) }
    }
}

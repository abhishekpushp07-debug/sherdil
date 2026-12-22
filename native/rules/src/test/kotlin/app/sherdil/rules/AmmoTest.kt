package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals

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
}

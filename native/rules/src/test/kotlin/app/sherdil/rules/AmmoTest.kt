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
}

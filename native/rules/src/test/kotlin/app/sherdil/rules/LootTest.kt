package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LootTest {
    @Test
    fun `Loot · every design item has a row`() {
        val design = Design.table("items").asJsonArray.map { it.asJsonObject }.map { row ->
            val words = listOf("id", "kind", "tier").map { row.need(it).asString }
            words to listOf(row.number("weight"), row.number("stack"))
        }
        assertEquals(77, design.size)
        assertEquals(design, ITEM_ROWS.map { listOf(it.id, it.kind.id, it.tier.id) to listOf(it.weight, it.stack.toDouble()) })
        for (row in ITEM_ROWS) assertEquals(row, itemRow(row.id), "${row.id} is found by its id")
    }

    @Test
    fun `Loot · papers and keys weigh nothing and a wrong id has no row`() {
        for ((id, kind) in listOf("intel" to ItemKind.INTEL, "key" to ItemKind.KEY)) {
            val row = itemRow(id)
            assertEquals(listOf(kind, 0.0, 1), listOf(row?.kind, row?.weight, row?.stack))
        }
        for (id in listOf("banana", "", "Bandage", "ammo_5.56", "ammo_9mm_ap")) assertNull(itemRow(id), id)
    }

    @Test
    fun `Loot · every round knows its calibre and nothing else has one`() {
        for (row in ITEM_ROWS) {
            assertEquals(row.id.takeIf { row.kind == ItemKind.AMMO }?.split("_")?.get(1), row.calibre?.id, row.id)
        }
    }
}

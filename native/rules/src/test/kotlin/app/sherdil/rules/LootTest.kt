package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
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
            assertEquals(listOf(kind, 0.0, Tier.AAM, 1), listOf(row?.kind, row?.weight, row?.tier, row?.stack))
        }
        for (id in listOf("banana", "", "Bandage", "ammo_5.56", "ammo_9mm_ap")) assertNull(itemRow(id), id)
    }

    @Test
    fun `Loot · every round knows its calibre and nothing else has one`() {
        for (row in ITEM_ROWS) {
            assertEquals(row.id.takeIf { row.kind == ItemKind.AMMO }?.split("_")?.get(1), row.calibre?.id, row.id)
        }
    }

    private val range = SCENARIOS.getValue("range")()

    private fun problems(vararg items: ScenarioItem) = range.copy(items = items.toList()).problems()

    @Test
    fun `Loot · a scenario with an unknown item is refused`() {
        val here = Vec2(31.0, 110.0)
        assertEquals(emptyList(), range.problems())
        assertEquals(
            listOf("Item 3 has the unknown id banana", "Item 4 needs a count of 1 or more"),
            problems(ScenarioItem(3, "banana", here), ScenarioItem(4, "bandage", here, count = 0)),
        )
        assertEquals(1, problems(ScenarioItem(3, "bandage", here, count = -1)).size)
        assertEquals(emptyList(), problems(ScenarioItem(3, "intel", here), ScenarioItem(4, "ammo_5.56_ball", here, count = 200)))
    }

    @Test
    fun `Loot · one scenario item is never two guns`() {
        val here = Vec2(31.0, 110.0)
        assertEquals(emptyList(), problems(ScenarioItem(3, "ak", here)))
        assertEquals(listOf("Item 3 is a weapon, so its count must be 1"), problems(ScenarioItem(3, "ak", here, count = 2)))
    }
}

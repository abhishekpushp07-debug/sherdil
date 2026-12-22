package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals

class CoverTest {
    private val table = Design.table("cover").asJsonObject

    @Test
    fun `Cover · 15 kinds match the table`() {
        val authored = table.need("kinds").asJsonArray.map { it.asJsonObject }.associate {
            it.need("id").asString to Triple(it.need("height").asString, it.need("material").asString, it.number("hp"))
        }
        assertEquals(15, authored.size)
        assertEquals(15, CoverKind.entries.size)
        assertEquals(authored, CoverKind.entries.associate { it.id to Triple(it.height.name.lowercase(), it.material.name.lowercase(), it.hp) })
    }
}

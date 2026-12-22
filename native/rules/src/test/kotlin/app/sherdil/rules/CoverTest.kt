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

    @Test
    fun `Cover · penetration follows the material table`() {
        val authored = table.need("materials").asJsonObject.entrySet().associate { (name, stops) -> name to stops.asInt }
        assertEquals(authored.keys, CoverMaterial.entries.map { it.name.lowercase() }.toSet())
        // Weapons reach class 3, and armour-piercing rounds one more.
        for (material in CoverMaterial.entries) for (penetration in 0..4) {
            val wanted = penetration >= authored.getValue(material.name.lowercase())
            assertEquals(wanted, material.lets(penetration), "$material against class $penetration")
        }
    }
}

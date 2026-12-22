package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals

class WeaponLabelTest {
    @Test
    fun `Weapons · names, tiers and attachment places equal the table`() {
        val authored = Design.table("weapons").asJsonArray.map { it.asJsonObject }.associate { row ->
            row.need("id").asString to listOf(row.need("name").asString, row.need("tier").asString, row.need("slots").asJsonArray.map { it.asString })
        }
        assertEquals(12, authored.size)
        assertEquals(authored, Weapon.entries.associate { gun -> gun.id to listOf(gun.title, gun.tier.id, gun.attachments.map { it.id }) })
    }
}

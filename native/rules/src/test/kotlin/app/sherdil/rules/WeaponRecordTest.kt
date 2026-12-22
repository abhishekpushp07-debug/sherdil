package app.sherdil.rules

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class WeaponRecordTest {
    private val table = Design.table("weapons").asJsonArray.map { it.asJsonObject }

    /** Prose, and three fields that no Kotlin rule carries yet. They must still be there. */
    private val notCompared = setOf("feel", "role", "name", "tier", "slots")

    /** The Kotlin record written the way design2/weapons.json writes it. */
    private fun authored(weapon: Weapon) = JsonObject().apply {
        addProperty("id", weapon.id)
        addProperty("cls", weapon.type.name.lowercase())
        addProperty("cal", weapon.calibre?.id)
        addProperty("mag", weapon.magazine)
        addProperty("dmg", weapon.damage)
        addProperty("rpm", weapon.rpm)
        add("burst", JsonArray().apply { add(weapon.burstRounds); add(weapon.burstPause) })
        addProperty("acc", weapon.accuracy)
        addProperty("r_opt", weapon.bestRange)
        addProperty("r_max", weapon.maxRange)
        addProperty("settle", weapon.settle)
        addProperty("reload", weapon.reload)
        addProperty("bloom", weapon.bloom)
        addProperty("recover", weapon.bloomRecovery)
        addProperty("move", weapon.moving)
        addProperty("fire_at", weapon.fireAt)
        addProperty("noise", weapon.noise)
        addProperty("weight", weapon.weight)
        addProperty("head", weapon.headChance)
        addProperty("pen", weapon.penetration)
        add("modes", JsonArray().apply { weapon.selector.forEach { add(it.name.lowercase()) } })
        addProperty("sight", weapon.sight.id)
    }

    private fun compared(row: JsonObject) = row.deepCopy().apply { notCompared.forEach { need(it); remove(it) } }

    @Test
    fun `Weapons · twelve records equal the table`() {
        assertEquals(12, table.size)
        assertEquals(table.map(::compared), Weapon.entries.map(::authored))
    }

    @Test
    fun `Weapons · a changed, missing or extra field is noticed`() {
        for ((row, weapon) in table.zip(Weapon.entries)) {
            val record = authored(weapon)
            for (field in record.keySet()) {
                val changed = compared(row).apply { add(field, nudged(need(field))) }
                assertNotEquals(changed, record, "${weapon.id} with another $field")
                val missing = compared(row).apply { remove(field) }
                assertNotEquals(missing, record, "${weapon.id} without $field")
            }
            val extra = compared(row).apply { addProperty("extra", 0) }
            assertNotEquals(extra, record, "${weapon.id} with a field Kotlin does not know")
        }
    }

    /** The smallest change an author could make by mistake. */
    private fun nudged(value: JsonElement) = when {
        value.isJsonArray -> value.asJsonArray.deepCopy().apply { add(1) }
        value.isJsonPrimitive && value.asJsonPrimitive.isNumber -> JsonPrimitive(value.asDouble + 0.001)
        else -> JsonPrimitive("other")
    }
}

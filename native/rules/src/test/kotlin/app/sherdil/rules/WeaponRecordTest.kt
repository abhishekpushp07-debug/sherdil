package app.sherdil.rules

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class WeaponRecordTest {
    private val table = Design.table("weapons").asJsonArray.map { it.asJsonObject }

    /** Words for people, then two fields that Weapon does not carry yet. They must still be there. */
    private val notCompared = setOf("name", "feel", "role", "tier", "slots")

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

    @Test
    fun `Weapons · modes and defaults`() {
        val single = listOf(FireMode.SINGLE)
        val all = listOf(FireMode.SINGLE, FireMode.BURST, FireMode.AUTO)
        val expected = mapOf(
            Weapon.KHUKRI to (emptyList<FireMode>() to null),
            Weapon.PISTOL to (single to FireMode.SINGLE),
            Weapon.SMG to (all to FireMode.BURST),
            Weapon.SHOTGUN to (single to FireMode.SINGLE),
            Weapon.INSAS to (listOf(FireMode.SINGLE, FireMode.BURST) to FireMode.BURST),
            Weapon.AK to (all to FireMode.BURST),
            Weapon.CARBINE to (all to FireMode.BURST),
            Weapon.LMG to (listOf(FireMode.BURST, FireMode.AUTO) to FireMode.BURST),
            Weapon.DMR to (single to FireMode.SINGLE),
            Weapon.SNIPER to (single to FireMode.SINGLE),
            Weapon.UBGL to (single to FireMode.SINGLE),
            Weapon.ROCKET to (single to FireMode.SINGLE),
        )
        assertEquals(expected, Weapon.entries.associateWith { it.modes to it.firstMode })
        assertEquals(3 to 0.4, Weapon.AK.burstRounds to Weapon.AK.burstPause)
    }

    @Test
    fun `Weapons · a new gun starts in its default mode and a blade is no gun`() {
        for (weapon in Weapon.entries - Weapon.KHUKRI) assertEquals(weapon.firstMode, Gun(1, weapon).mode, weapon.id)
        assertFailsWith<IllegalArgumentException> { Gun(1, Weapon.KHUKRI) }
    }

    /** The smallest change an author could make by mistake. */
    private fun nudged(value: JsonElement) = when {
        value.isJsonArray -> value.asJsonArray.deepCopy().apply { add(1) }
        value.isJsonPrimitive && value.asJsonPrimitive.isNumber -> JsonPrimitive(value.asDouble + 0.001)
        else -> JsonPrimitive("other")
    }
}

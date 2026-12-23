package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ItemNamesTest {
    private fun Char.isDevanagari() = this in '\u0900'..'\u097F'

    @Test
    fun `Loot · every item has a name in three languages`() {
        val ids = ITEM_ROWS.map { it.id } + "intel" + "key"
        val names = ids.map { assertNotNull(itemName(it), it) }
        val reasons = Refusal.entries.map { assertNotNull(refusalText(it), it.name) }
        assertEquals(79 to 2, names.size to reasons.size)
        for (words in names + reasons) {
            for (text in listOf(words.hinglish, words.hindi, words.english)) assertTrue(text.isNotBlank() && text == text.trim(), "$words")
            assertTrue(words.hindi.any { it.isDevanagari() } && words.hindi.none { it in 'a'..'z' || it in 'A'..'Z' }, "$words")
            assertTrue((words.hinglish + words.english).none { it.isDevanagari() }, "$words")
        }
        for (language in listOf(Words::hinglish, Words::hindi, Words::english)) {
            val same = names.groupBy { language.get(it).lowercase() }.filterValues { it.size > 1 }
            assertEquals(emptySet(), same.keys, "Two things with one name in ${language.name}")
        }
    }

    @Test
    fun `Loot · names say what the thing is and a wrong id has none`() {
        for ((id, name) in mapOf(
            "intel" to "Khufia kaagaz", "key" to "Chaabi", "ammo_40mm_ball" to "40 mm gola", "ammo_84mm_ball" to "84 mm gola",
            "bandage" to "Patti", "pack3" to "Jhola 3", "ammo_5.56_ap" to "5.56 kavach-bhedi goli",
        )) assertEquals(name, itemName(id)?.hinglish)
        for (id in listOf("", "banana", "Bandage", "ammo_9mm_ap")) assertNull(itemName(id), id)
    }

    @Test
    fun `Loot · Hinglish names are the names of the design tables`() {
        val gear = Design.table("gear").asJsonObject
        val rows = Design.table("weapons").asJsonArray + Design.table("throwables").asJsonArray + gear.need("gear").asJsonArray + gear.need("health").asJsonArray
        val names = rows.map { it.asJsonObject }.filter { itemRow(it.need("id").asString) != null }
        assertEquals(12 + 9 + 18 + 7, names.size)
        for (row in names) assertEquals(row.need("name").asString.lowercase(), itemName(row.need("id").asString)?.hinglish?.lowercase())
    }

    @Test
    fun `Loot · a calibre is written with a space`() {
        for (row in ITEM_ROWS) assertTrue(!Regex("[0-9]mm").containsMatchIn(checkNotNull(itemName(row.id)).toString()), row.id)
    }

    @Test
    fun `Loot · names carry the right number and calibre in every language`() {
        val sizes = mapOf("12b" to "12", "40mm" to "40", "84mm" to "84", "9mm" to "9")
        for (row in ITEM_ROWS) {
            val words = checkNotNull(itemName(row.id))
            val calibre = row.calibre ?: continue
            for (text in listOf(words.hinglish, words.hindi, words.english)) assertEquals(sizes[calibre.id] ?: calibre.id, text.substringBefore(' ').trimEnd('m').substringBefore('-'), "${row.id}: $text")
        }
    }

    @Test
    fun `Loot · a refusal says what stopped him`() {
        assertEquals("No room in the pack", refusalText(Refusal.HEAVY).english)
        assertEquals("You can't carry any more of these", refusalText(Refusal.LIMIT).english)
    }
}

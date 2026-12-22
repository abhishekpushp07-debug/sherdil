package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals

class DamageTest {
    /** The gear table keeps its numbers inside sentences, such as "absorbs 40%; durability 170". */
    private fun numberAfter(word: String, sentence: String) =
        checkNotNull(Regex("$word (\\d+)").find(sentence)) { "No $word in: $sentence" }.groupValues[1].toDouble()

    @Test
    fun `Damage · armour numbers match the gear table`() {
        val table = Design.table("gear").asJsonObject.need("gear").asJsonArray.map { it.asJsonObject }
            .filter { it.need("id").asString.matches(Regex("(vest|helmet)\\d+")) }
            .associate { row ->
                val effect = row.need("effect").asString
                row.need("id").asString to (numberAfter("absorbs", effect) / 100 to numberAfter("durability", effect))
            }
        val ours = ArmourLevel.entries.flatMap { level ->
            val number = level.ordinal + 1
            listOf(
                "vest$number" to (level.share to level.newVest().left),
                "helmet$number" to (level.share to level.newHelmet().left),
            )
        }.toMap()
        assertEquals(table, ours)
    }
}

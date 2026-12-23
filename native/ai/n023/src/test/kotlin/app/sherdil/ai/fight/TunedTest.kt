package app.sherdil.ai.fight

import app.sherdil.rules.Difficulty
import app.sherdil.rules.FoeKind
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class TunedTest {
    private fun rows(file: String) = JsonParser.parseString(File(System.getProperty("repo"), "design2/$file.json").readText())
        .asJsonArray.map { it.asJsonObject }

    private fun JsonObject.number(name: String) = get(name).asDouble

    @Test
    fun `Difficulty · one table equals the design`() {
        val levels = rows("difficulty")
        assertEquals(Difficulty.entries.map { it.name.lowercase() }, levels.map { it["id"].asString })
        val kinds = rows("enemies").associateBy { it["id"].asString }
        for ((difficulty, level) in Difficulty.entries.zip(levels)) {
            assertEquals(level.number("enemy_damage"), difficulty.damage)
            assertEquals(level.number("numbers"), difficulty.row.numbers)
            assertEquals("eases off" in level["note"].asString, difficulty.row.eases)
            for (kind in FoeKind.entries) {
                val row = kinds.getValue(kind.id)
                val tuned = tuned(kind, difficulty)
                assertEquals(row.number("react") * level.number("reaction"), tuned.reaction, 1e-12)
                assertEquals(row.number("skill") * level.number("skill"), tuned.skill, 1e-12)
            }
        }
    }
}

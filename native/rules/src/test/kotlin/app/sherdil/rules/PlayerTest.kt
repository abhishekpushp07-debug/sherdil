package app.sherdil.rules

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PlayerTest {
    private val table = Design.table("player").asJsonObject

    /** Maps every number in the table to the Kotlin value that must equal it. */
    private fun rows(json: JsonObject): List<Pair<Double, Double>> {
        fun list(name: String, size: Int): JsonArray =
            json.need(name).asJsonArray.also { require(it.size() == size) { "$name needs $size numbers" } }
        val roll = list("roll", 3)
        val swap = list("swap", 2)
        return listOf(
            json.number("hp") to Player.HP,
            json.number("walk") to Player.WALK,
            json.number("run") to Player.RUN,
            json.number("sprint") to Player.SPRINT,
            json.number("crouch") to Player.CROUCH,
            json.number("prone") to Player.PRONE,
            json.number("stamina") to Player.STAMINA,
            json.number("sprint_cost") to Player.SPRINT_COST,
            json.number("roll_cost") to Player.ROLL_COST,
            json.number("refill") to Player.REFILL,
            roll[0].asDouble to Player.ROLL_METRES,
            roll[1].asDouble to Player.ROLL_SECONDS,
            roll[2].asDouble to Player.ROLL_PAUSE_SECONDS,
            swap[0].asDouble to Player.SWAP_FASTEST_SECONDS,
            swap[1].asDouble to Player.SWAP_SLOWEST_SECONDS,
        )
    }

    @Test
    fun `Data · soldier numbers match the table`() {
        for ((index, row) in rows(table).withIndex()) assertEquals(row.first, row.second, "row $index")
        val numeric = table.keySet() - "slots"
        assertEquals(12, numeric.size, "A new field in player.json needs a Kotlin value and a row here")
    }

    @Test
    fun `Data · a missing or short field fails`() {
        for (field in table.keySet() - "slots") {
            val broken = table.deepCopy().apply { remove(field) }
            assertFailsWith<IllegalArgumentException>(field) { rows(broken) }
        }
        for (field in listOf("roll", "swap")) {
            val broken = table.deepCopy().apply { getAsJsonArray(field).remove(0) }
            assertFailsWith<IllegalArgumentException>(field) { rows(broken) }
        }
    }
}

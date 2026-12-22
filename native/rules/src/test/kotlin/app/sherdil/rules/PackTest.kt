package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PackTest {
    private fun world() = SCENARIOS.getValue("range")().world(seed = 7)

    @Test
    fun `Pack · capacity is 75, 150, 200, 270`() {
        assertEquals(listOf(75, 150, 200, 270), (0..3).map(::packCapacity))
        val soldier = world().soldier
        assertEquals(0 to emptyList<Stack>(), soldier.pack to soldier.bag)
    }

    @Test
    fun `Pack · the design table agrees and no other level exists`() {
        val effects = Design.table("gear").asJsonObject.need("gear").asJsonArray.map { it.asJsonObject }
            .associate { it.need("id").asString to it.need("effect").asString }
        for (level in 1..3) assertEquals("capacity ${packCapacity(level)}", effects.getValue("pack$level").substringBefore(" ("))
        assertEquals("(${packCapacity(0)} without a pack)", effects.getValue("pack1").substringAfter("150 "))
        for (level in listOf(-1, 4)) assertFailsWith<IllegalArgumentException> { world().soldier.pack = level }
    }
}

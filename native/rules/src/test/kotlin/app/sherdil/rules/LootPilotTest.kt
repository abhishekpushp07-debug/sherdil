package app.sherdil.rules

import app.sherdil.rules.scenarios.loot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LootPilotTest {
    private val quick = setOf(Calibre.MM556, Calibre.MM9)

    @Test
    fun `Loot · the test player clears the loot range`() {
        for (seed in 1L..5) {
            val world = loot().world(seed)
            val pilot = lootPilot()
            val piles = world.items.filter { itemRow(it.itemId)?.calibre in quick }
            val near = mutableMapOf<Long, Long>()
            val waits = mutableMapOf<Long, Long>()
            repeat(900) {
                val counts = piles.map { it.count }
                Rules.BASE.step(world, pilot(world))
                assertTrue(world.soldier.carriedWeight <= packCapacity(world.soldier.pack), "Too heavy at tick ${world.tick}")
                for ((pile, before) in piles.zip(counts)) {
                    if (distance(pile.pos, world.soldier.pos) <= 1.0) near.putIfAbsent(pile.id, world.tick)
                    if (pile.count < before) waits.putIfAbsent(pile.id, world.tick - near.getValue(pile.id))
                }
            }
            val soldier = world.soldier
            assertEquals(Weapon.AK, soldier.gun?.weapon)
            assertEquals(3, soldier.pack)
            assertEquals(ArmourLevel.TWO to ArmourLevel.THREE, soldier.vest?.level to soldier.helmet?.level)
            for ((calibre, start) in listOf(Calibre.MM556 to 90, Calibre.MM9 to 26, Calibre.MM762 to 0)) assertTrue(soldier.ammo[calibre] > start, calibre.id)
            assertEquals(5, waits.size, "Every pile of 5.56 and 9mm was measured")
            assertTrue(waits.values.all { it <= 9 }, "$waits")
            assertTrue(soldier.bag.any { it.itemId == "painkiller" }, "He stopped before the end of the line")
        }
    }

    @Test
    fun `Loot · a thing he cannot take does not stop him`() {
        val far = Vec2(20.0, 6.0)
        val start = loot().copy(items = listOf(ScenarioItem(1, "dhaal", Vec2(8.0, 6.0)), ScenarioItem(2, "khukri", Vec2(10.0, 6.0)), ScenarioItem(3, "bandage", far)))
        val world = start.world(seed = 1)
        val pilot = lootPilot()
        repeat(200) { Rules.BASE.step(world, pilot(world)) }
        assertEquals(listOf("bandage"), world.soldier.bag.map { it.itemId })
        assertEquals(listOf(1L, 2L), world.items.map { it.id })
    }
}

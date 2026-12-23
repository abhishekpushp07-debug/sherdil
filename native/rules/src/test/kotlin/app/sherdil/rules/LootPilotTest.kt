package app.sherdil.rules

import app.sherdil.rules.scenarios.loot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LootPilotTest {
    private val quick = setOf(Calibre.MM556, Calibre.MM9)

    @Test
    fun `Loot · the test player clears the loot range`() {
        // The run draws no random numbers, so only another start makes another run.
        for (start in listOf(loot().soldier, Vec2(0.5, 0.5), Vec2(0.5, 11.5), Vec2(6.3, 7.4), Vec2(4.0, 5.2))) {
            val world = loot().copy(soldier = start).world(seed = 1)
            val pilot = lootPilot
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
        val pilot = lootPilot
        repeat(200) { Rules.BASE.step(world, pilot(world)) }
        assertEquals(listOf("bandage"), world.soldier.bag.map { it.itemId })
        assertEquals(listOf(1L, 2L), world.items.map { it.id })
    }

    /** What the test player has in his bag at the end, and how often the pack refused him. */
    private fun looted(ticks: Int, vararg things: Pair<String, Vec2>): Pair<Set<String>, Int> {
        val items = things.mapIndexed { index, (id, at) -> ScenarioItem(1L + index, id, at) }
        val world = loot().copy(items = items).world(seed = 1)
        val pilot = lootPilot
        var refused = 0
        repeat(ticks) {
            Rules.BASE.step(world, pilot(world))
            refused += world.events.count { it is Event.PackRefused }
        }
        return world.soldier.bag.map { it.itemId }.toSet() to refused
    }

    @Test
    fun `Loot · he takes everything from a crowded spot and on both sides of him`() {
        val near = listOf("intel", "key", "radio", "smoke", "decoy", "cutter")
        val heap = near.mapIndexed { index, id -> id to Vec2(9.0 + index * 0.1, 6.0) }
        assertEquals(near.toSet() to 0, looted(200, *heap.toTypedArray()))
        // The next thing lies behind him, so he may not turn before the first is in his hands.
        for (step in 0..13) {
            val ahead = Vec2(8.0 + step * 0.01, 6.0)
            assertEquals(setOf("intel", "key") to 0, looted(200, "intel" to ahead, "key" to Vec2(1.8, 6.0)), "$ahead")
        }
    }

    @Test
    fun `Loot · he goes on past a thing that hides another and never asks for what is too heavy`() {
        val here = Vec2(8.0, 6.0)
        val (bag, refused) = looted(300, "dhaal" to here, "bandage" to here, "intel" to Vec2(12.0, 6.0))
        assertTrue("intel" in bag, "He stood still over a hidden thing")
        assertEquals(0, refused)
    }

    @Test
    fun `Loot · he gets the best pack and every mission item from any start and any order of things`() {
        val rng = Rng(5)
        val stalls = mutableListOf<String>()
        for (run in 1..60) {
            val base = loot()
            val spots = base.items.map { it.pos }.toMutableList()
            for (i in spots.indices.reversed()) { val j = (rng.next() * (i + 1)).toInt(); val t = spots[i]; spots[i] = spots[j]; spots[j] = t }
            val start = if (run <= 4) listOf(Vec2(0.5, 0.5), Vec2(89.5, 11.5), Vec2(45.0, 6.0), Vec2(89.5, 0.5))[run - 1] else Vec2(rng.next() * 89 + 0.5, rng.next() * 11 + 0.5)
            val items = if (run <= 4) base.items else base.items.zip(spots).map { (item, spot) -> item.copy(pos = Vec2(spot.x, 1.0 + rng.next() * 10)) }
            val world = base.copy(soldier = start, items = items).world(seed = 1)
            val pilot = lootPilot
            repeat(2500) { Rules.BASE.step(world, pilot(world)) }
            if (world.soldier.velocity != Vec2(0.0, 0.0)) stalls += "run $run still moves at ${world.soldier.pos}"
            if (world.soldier.pack != 3) stalls += "run $run pack ${world.soldier.pack}"
            if (listOf("intel", "key", "radio").any { id -> world.soldier.bag.none { it.itemId == id } }) stalls += "run $run missed a mission item: ${world.items.map { it.itemId }}"
        }
        assertEquals("", stalls.joinToString("; ") { it.take(90) })
    }

    @Test
    fun `Loot · he goes on past worn gear that hides a bandage`() {
        val here = Vec2(12.0, 6.0)
        val world = loot().copy(items = listOf(ScenarioItem(1, "vest3", Vec2(7.0, 6.0)), ScenarioItem(2, "vest1", here), ScenarioItem(3, "bandage", here), ScenarioItem(4, "intel", Vec2(17.0, 6.0)))).world(seed = 1)
        repeat(300) { Rules.BASE.step(world, lootPilot(world)) }
        assertEquals(setOf("bandage", "intel"), world.soldier.bag.map { it.itemId }.toSet(), "at ${world.soldier.pos}")
    }

    @Test
    fun `Loot · the test player leaves what he put down`() {
        val world = loot().copy(items = emptyList()).world(seed = 1)
        world.soldier.bag += Stack("bandage", 2)
        Rules.BASE.step(world, Input(dropPack = DropPack("bandage", 1)))
        repeat(5) { Rules.BASE.step(world, lootPilot(world)) }
        assertEquals(1, world.items.single().count)
        assertEquals(1, world.soldier.bag.single().count)
    }
}

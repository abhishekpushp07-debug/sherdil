package app.sherdil.game.bake

import app.sherdil.firstnight.Night
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NightLootTest {
    @Test fun onlyAvailablePickupsHaveGeometryAtTheirRulePosition() {
        val world = chowki7().withArmouryDoor().start(7L)
        val hidden = requireNotNull(Night.of(world).mission.cache)
        assertTrue(world.items.any { it.id == hidden })
        val loot = nightLoot(world)
        assertEquals(world.items.map { it.id }.toSet() - hidden, loot.keys)
        assertTrue(loot.keys.none { id -> world.cover.any { it.id == id } })
        var triangles = 0
        for ((id, mesh) in loot) {
            val item = world.items.single { it.id == id }
            val base = nightLevel(item.pos.y) + item.raised
            val data = ByteBuffer.wrap(mesh.encode()).order(ByteOrder.LITTLE_ENDIAN)
            val vertices = data.int
            val indices = data.int
            var low = Float.POSITIVE_INFINITY
            var high = Float.NEGATIVE_INFINITY
            repeat(vertices) {
                assertTrue(abs(data.float - item.pos.x) < .6)
                val y = data.float
                assertTrue(abs(data.float - item.pos.y) < .6)
                low = minOf(low, y)
                high = maxOf(high, y)
                assertEquals(205, data.int ushr 24)
                assertEquals(0, data.int)
            }
            assertEquals(base, low.toDouble(), .021)
            assertTrue("Pickup $id sits on the ground", high - low in 0.025f..0.5f)
            assertEquals(0, indices % 3)
            repeat(indices) { assertTrue((data.short.toInt() and 65535) < vertices) }
            assertEquals(0, data.remaining())
            triangles += indices / 3
        }
        assertTrue(triangles in 1..3000)
    }

    @Test fun aTakenItemDisappearsAndADroppedItemFollowsItsFloor() {
        val world = chowki7().start(1L)
        val taken = world.items.first { it.itemId == "vest1" }
        val dropped = world.items.first { it.itemId == "firstaid" }
        world.items.remove(taken)
        world.items.retainAll(listOf(dropped))
        dropped.raised = 3.0
        dropped.held = true // A freshly dropped item stays visible while automatic pickup is disabled.
        val loot = nightLoot(world)
        assertFalse(taken.id in loot)
        val bounds = loot.getValue(dropped.id).bounds()
        assertEquals(nightLevel(dropped.pos.y) + 3.0, (bounds[1] - bounds[4]).toDouble(), .021)
    }
}

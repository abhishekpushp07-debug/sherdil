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
    private data class Point(val x: Double, val y: Double, val z: Double, val red: Int, val green: Int, val blue: Int)

    private fun armoury(id: Long): List<List<Point>> {
        val world = chowki7().withArmouryDoor().start(7L)
        val item = world.items.single { it.id == id }
        val data = ByteBuffer.wrap(nightLoot(world).getValue(id).encode()).order(ByteOrder.LITTLE_ENDIAN)
        val count = data.int
        val indices = data.int
        val points = List(count) {
            val x = data.float - item.pos.x
            val y = data.float - 4.015
            val z = data.float - item.pos.y
            val rgb = data.int
            data.int
            Point(x, y, z, rgb and 255, rgb shr 8 and 255, rgb shr 16 and 255)
        }
        assertEquals("Item $id touches the timber deck", 0.0, points.minOf { it.y }, .001)
        return List(indices / 3) { List(3) { points[data.short.toInt() and 65535] } }
    }

    /** Check for a clear gap through the model as seen from the north door. */
    private fun List<List<Point>>.openAt(y: Double) = none { tri ->
        tri.minOf { it.x } <= .04 && tri.maxOf { it.x } >= -.04 &&
            tri.minOf { it.y } <= y && tri.maxOf { it.y } >= y
    }

    @Test fun vestHasSeparateShouldersOverChestPouchesAndHelmetHasAWideRim() {
        val vest = armoury(301)
        for (side in listOf(-1, 1)) {
            assertTrue("Raised shoulder", vest.flatten().any { it.x * side > .09 && it.y > .41 })
            assertTrue("Pouch faces the door", vest.flatten().any { it.x * side > .08 && it.z < -.15 && it.y > .07 })
        }
        assertTrue("Open collar", vest.openAt(.395))
        val helmet = armoury(302).flatten()
        assertTrue("Overhanging brim", helmet.any { abs(it.x) > .17 && it.y < .11 })
        assertTrue("Rounded crown", helmet.any { abs(it.x) < .09 && it.y > .215 })
    }

    @Test fun bothMissionCasesHaveAHandleOpeningAndFrontFacingAmberPanel() {
        for (id in listOf(303L, 304L)) {
            val case = armoury(id)
            val points = case.flatten()
            assertTrue("Raised carrying bar", points.any { it.y > .35 && abs(it.x) < .15 })
            assertTrue("Space under carrying bar", case.openAt(.312))
            assertTrue("Warm panel below the lid", points.any {
                it.z < -.10 && it.y in .07.. .215 && it.red > 205 && it.green in 95..200 && it.blue < 90
            })
        }
    }

    @Test fun ammunitionTinsHavePairedClaspsAndABrassStripOnTop() {
        for (id in 307L..309L) {
            val points = armoury(id).flatten()
            for (side in listOf(-1, 1)) assertTrue("Front clasps on tin $id", points.any {
                it.x * side > .10 && it.z < -.12 && it.y in .12.. .22
            })
            val brass = points.filter { it.y > .24 && it.red > 185 && it.green > 106 && it.blue < 100 }
            assertTrue("Multiple exposed cartridges", brass.map { it.x }.distinct().size >= 5)
        }
    }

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

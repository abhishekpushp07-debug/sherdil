package app.sherdil.game.campaign

import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sin
import org.junit.Assert.*
import org.junit.Test

class RouteSceneryTest {
    @Test fun indexedSceneryFitsTheBatchAndKeepsTheRoadClear() {
        for (operation in 2..4) {
            val batch = routeScenery(operation, routeTerrain(operation))
            assertTrue(batch.count in 2_000 until 58_000)
            assertEquals(batch.count * 20, batch.vertices.remaining())
            assertEquals(batch.indexCount * 2, batch.indices.remaining())
            assertEquals(0, batch.indexCount % 3)
            val indices = batch.indices.duplicate().order(ByteOrder.nativeOrder()).asShortBuffer()
            val used = BooleanArray(batch.count)
            repeat(batch.indexCount / 3) {
                val a = indices.get().toInt() and 0xffff
                val b = indices.get().toInt() and 0xffff
                val c = indices.get().toInt() and 0xffff
                assertTrue(a in used.indices && b in used.indices && c in used.indices)
                assertTrue(a != b && b != c && a != c)
                used[a] = true
                used[b] = true
                used[c] = true
            }
            assertTrue(used.all { it })

            val vertices = batch.vertices.duplicate().order(ByteOrder.nativeOrder())
            val tags = mutableSetOf<Int>()
            val colors = mutableSetOf<Int>()
            val grassSections = mutableSetOf<Int>()
            repeat(batch.count) {
                val position = FloatArray(3) { vertices.getFloat() }
                val x = position[0] - 80.0
                val y = position[1]
                val north = 430.0 - position[2]
                val color = (0..2).fold(0) { rgb, _ -> rgb shl 8 or (vertices.get().toInt() and 255) }
                val tag = vertices.get().toInt() and 255
                val u = vertices.getShort().toInt() and 0xffff
                val v = vertices.getShort().toInt() and 0xffff
                tags += tag
                colors += color
                assertTrue(position.indices.all { axis ->
                    abs(position[axis] - batch.bounds[axis]) <= batch.bounds[axis + 3] + .001f
                })
                val trail = when (operation) {
                    2 -> 1.6 * sin(north * .21)
                    3 -> 2.8 * sin(north / 15.0)
                    else -> {
                        val t = ((abs(north - 60.5) - 2.8) / (14.0 - 2.8)).coerceIn(.0, 1.0)
                        4.2 * sin(north * .14) * (3*t*t - 2*t*t*t)
                    }
                }
                if (y < 2.2f) assertTrue("Scenery enters the road at $x, $north", abs(x - trail) > 1.45)
                if (tag == 120) {
                    assertTrue(u in 128..65407 && v in 128..65407)
                    grassSections += (north / 10).toInt()
                }
            }
            assertTrue(setOf(40, 80, 120).all { it in tags })
            assertEquals(operation == 2, 10 in tags)
            assertTrue(colors.size > 24)
            assertTrue(grassSections.size >= 7)
        }
    }

    @Test fun placementIsRepeatableAndUsesDifferentPalettesAndRegions() {
        val village = routeScenery(2)
        assertEquals(village.vertices, routeScenery(2).vertices)
        assertEquals(village.indices, routeScenery(2).indices)
        val creek = routeScenery(3)
        val ridge = routeScenery(4)
        assertNotEquals(village.vertices, creek.vertices)
        assertNotEquals(creek.vertices, ridge.vertices)
        assertTrue(ridge.bounds[5] > creek.bounds[5] && creek.bounds[5] > village.bounds[5])
    }
}

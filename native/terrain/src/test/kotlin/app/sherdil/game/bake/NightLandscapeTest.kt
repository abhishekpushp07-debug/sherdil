package app.sherdil.game.bake

import app.sherdil.firstnight.chowki7
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NightLandscapeTest {
    private val world = chowki7().start(1)
    private val night = nightLandscape(world)

    private data class Point(val x: Double, val y: Double, val z: Double)

    private fun read(batch: Geometry, layer: Int, inspect: (Point, Point, Point) -> Unit) {
        val data = ByteBuffer.wrap(batch.encode()).order(ByteOrder.LITTLE_ENDIAN)
        val count = data.int
        val indices = data.int
        val p = Array(count) {
            val point = Point(data.float.toDouble(), data.float.toDouble(), data.float.toDouble())
            assertEquals(layer, data.int ushr 24)
            data.int
            point
        }
        fun next() = p[data.short.toInt() and 65535]
        repeat(indices / 3) { inspect(next(), next(), next()) }
        assertEquals(0, data.remaining())
    }

    @Test fun everyTreadMatchesTheMissionAndEveryLipHasAVerticalFace() {
        val drops = sortedSetOf<Double>()
        var area = 0.0
        read(night.land, 155) { a, b, c ->
            val x = (a.x + b.x + c.x) / 3
            val z = (a.z + b.z + c.z) / 3
            if (x <= 0 || x >= 160 || z <= 0 || z >= 220) return@read
            val up = (b.z - a.z) * (c.x - a.x) - (b.x - a.x) * (c.z - a.z)
            if (up == 0.0) {
                assertEquals(a.z, b.z, 0.0)
                assertEquals(a.z, c.z, 0.0)
                assertEquals(0.5, maxOf(a.y, b.y, c.y) - minOf(a.y, b.y, c.y), 0.0)
                drops.add(a.z)
            } else {
                assertTrue(up > 0.0)
                area += up * 0.5
                assertEquals(world.terrain.height(Vec2(x, z)), a.y, 0.0)
                assertEquals(a.y, b.y, 0.0)
                assertEquals(a.y, c.y, 0.0)
            }
        }
        assertEquals(160.0 * 220.0, area, 0.0)
        assertEquals((120..141 step 3).map { it.toDouble() }, drops.toList())
        for (z in 0..220 step 2) for (x in 0..160 step 2) {
            val at = Vec2(x.toDouble(), z.toDouble())
            assertEquals(world.terrain.height(at), night.ground.floor(at.x, at.y)!!.up, 0.0)
        }
    }

    @Test fun thePassHasTwoRaisedShouldersAndEveryPlayableTrunkMatchesLiveCover() {
        var west = 0.0
        var east = 0.0
        var notch = 0.0
        read(night.land, 155) { a, _, _ ->
            if (a.z < 0) when (a.x) {
                in 18.0..58.0 -> west = maxOf(west, a.y)
                in 114.0..150.0 -> east = maxOf(east, a.y)
                in 80.0..88.0 -> notch = maxOf(notch, a.y)
            }
        }
        assertTrue(west > notch + 12.0 && east > notch + 12.0)
        val tree = world.cover.single { it.kind == CoverKind.TREE }.shape as Shape.Circle
        var rooted = false
        var outside = false
        for (grove in night.forest) read(grove, 255) { a, _, _ ->
            if (a.x !in 0.0..160.0 || a.z !in 0.0..220.0) {
                outside = true
            } else {
                val distance = hypot(a.x - tree.x, a.z - tree.y)
                assertTrue("Bough in the courtyard or approach", distance < 6.0)
                if (a.y <= world.terrain.height(Vec2(a.x, a.z))) {
                    assertTrue(distance <= tree.r)
                    rooted = true
                }
            }
        }
        assertTrue(rooted && outside)
    }
}

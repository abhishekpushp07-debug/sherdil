package app.sherdil.game.bake

import app.sherdil.firstnight.chowki7
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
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

    @Test fun theRenderedSlopeCrossesEveryTreadMidpointAndLeavesCameraClearance() {
        var area = 0.0
        var steepest = 0.0
        val sampled = mutableSetOf<Double>()
        fun expected(z: Double) = ((142.5 - z) / 6).coerceIn(0.0, 4.0)
        fun checkPoint(p: Point) {
            assertTrue(p.x in -64.0..224.0 && p.z in -64.0..284.0)
            if (p.x in -8.0..168.0 && p.z in -8.0..228.0) assertEquals(expected(p.z), p.y, 1e-6)
            if (p.x == 80.0 && p.z in 118.5..142.5 && (p.z - 118.5) % 3 == 0.0) {
                sampled.add(p.z)
                assertEquals(world.terrain.height(Vec2(p.x, p.z)), p.y, 1e-6)
            }
        }
        read(night.land, 155) { a, b, c ->
            checkPoint(a)
            checkPoint(b)
            checkPoint(c)
            val x = (a.x + b.x + c.x) / 3
            val z = (a.z + b.z + c.z) / 3
            if (x <= 0 || x >= 160 || z <= 0 || z >= 220) return@read
            val up = (b.z - a.z) * (c.x - a.x) - (b.x - a.x) * (c.z - a.z)
            assertTrue("No vertical faces in play", up > 0.0)
            area += up * .5
            val rise = maxOf(a.y, b.y, c.y) - minOf(a.y, b.y, c.y)
            val run = maxOf(a.z, b.z, c.z) - minOf(a.z, b.z, c.z)
            steepest = maxOf(steepest, abs(rise / run))
            assertEquals(expected(z), (a.y + b.y + c.y) / 3, 1e-6)
        }
        assertEquals(160.0 * 220.0, area, 0.0)
        assertEquals(1.0 / 6, steepest, 1e-6)
        assertEquals((0..8).map { 118.5 + 3 * it }.toSet(), sampled)
        // The independent rules grid remains exact, including the half-open upper step.
        for (z in 0..220 step 2) for (x in 0..160 step 2) {
            val at = Vec2(x.toDouble(), z.toDouble())
            assertEquals(world.terrain.height(at), night.ground.floor(at.x, at.y)!!.up, 0.0)
        }
    }

    @Test fun distantTimberIsBatchedAndAllOfItStaysOutsideGameplay() {
        val cards = night.forest.drop(5)
        assertTrue(cards.size in 1..14)
        var trees = 0
        for (grove in cards) {
            assertTrue(grove.size > 0 && grove.size % 4 == 0)
            trees += grove.size / 4
            read(grove, 232) { a, b, c ->
                for (p in listOf(a, b, c)) {
                    assertTrue(p.x !in 0.0..160.0 || p.z !in 0.0..220.0)
                    assertTrue(p.x in -64.0..224.0 && p.z in -64.0..284.0)
                }
            }
        }
        assertTrue(trees in 2000..6500)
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
        for (grove in night.forest.take(5)) read(grove, 255) { a, _, _ ->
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

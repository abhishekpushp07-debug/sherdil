package app.sherdil.game.bake

import app.sherdil.firstnight.chowki7
import app.sherdil.game.terrain.HeightField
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
        assertEquals(8, cards.size)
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

    @Test fun northernSpursRiseInStagesEitherSideOfAnOpenDrainageCut() {
        val land = ByteBuffer.wrap(night.land.encode()).order(ByteOrder.LITTLE_ENDIAN)
        val samples = Array(29) { DoubleArray(145) }
        var snow = 0
        var earth = 0
        for (row in samples.indices) for (col in samples[row].indices) {
            val offset = 8 + (row * 145 + col) * 20
            samples[row][col] = land.getFloat(offset + 4).toDouble()
            val x = land.getFloat(offset)
            val z = land.getFloat(offset + 8)
            if (z in -42f..-14f && x in 26f..136f) {
                val red = land.get(offset + 12).toInt() and 255
                val blue = land.get(offset + 14).toInt() and 255
                if (blue - red > 48) snow++
                if (red - blue > 18) earth++
            }
        }
        assertTrue("Frost in cuts and exposed gravel on brows", snow > 24 && earth > 30)
        val floor = HeightField(145, 29, 2.0) { x, z -> samples[z.toInt() / 2][x.toInt() / 2] }
        fun floorAt(x: Double, z: Double) = floor.floor(x + 64, z + 64)!!.up
        assertTrue(floorAt(56.0, -22.0) > 9.0 && floorAt(108.0, -26.0) > 10.0)
        assertTrue(floorAt(60.0, -40.0) > 17.0 && floorAt(114.0, -40.0) > 17.0)
        assertTrue(floorAt(82.0, -30.0) < 7.0)
        var young = 0
        var upland = 0
        for (grove in night.forest.drop(5).take(2)) {
            val data = ByteBuffer.wrap(grove.encode()).order(ByteOrder.LITTLE_ENDIAN)
            repeat(grove.size / 4) { i ->
                val start = 8 + i * 80
                val x = (data.getFloat(start).toDouble() + data.getFloat(start + 20)) / 2
                val z = (data.getFloat(start + 8).toDouble() + data.getFloat(start + 28)) / 2
                val base = data.getFloat(start + 4).toDouble()
                val height = data.getFloat(start + 44) - base
                val ground = floorAt(x, z)
                assertTrue("Crown gap behind signal hut", abs(x - 83) > 9.0)
                assertTrue("Buried below first low boughs", (ground - base) / height in 0.22..0.34)
                if (x in 28.0..136.0 && z > -18 && height < 5.5) young++
                if (ground > 17 && height > 7) upland++
            }
        }
        assertTrue("Low broken edge and taller upslope stands", young > 10 && upland > 30)
    }

    @Test fun driftBanksBraidAroundExposedGravelAndStopShortOfTheHutPaths() {
        val land = ByteBuffer.wrap(night.land.encode()).order(ByteOrder.LITTLE_ENDIAN)
        val rows = mutableMapOf<Int, MutableList<Int>>()
        repeat(land.getInt(0)) { i ->
            val start = 8 + 20 * i
            val x = land.getFloat(start)
            val z = land.getFloat(start + 8)
            if (x in 48f..120f && z in 0f..96f) {
                val red = land.get(start + 12).toInt() and 255
                val blue = land.get(start + 14).toInt() and 255
                rows.getOrPut(z.toInt()) { mutableListOf() }.add(blue - red)
            }
        }
        val branches = (0..72 step 2).map { z ->
            val row = rows.getValue(z)
            val frost = row.indices.filter { row[it] > 48 }
            assertTrue("Lost the pass at z=$z", frost.size in 2..16)
            frost
        }
        val split = branches.withIndex().count { (i, bank) ->
            rows.getValue(2 * i).subList(bank.first(), bank.last()).any { it < -18 }
        }
        assertTrue("Only $split cross-sections keep a dark channel", split >= 24)
        val course = branches.map { it.average() }
        assertTrue("Parallel stripes", course.max() - course.min() >= 6)
        for (z in 88..96 step 2) assertTrue(rows.getValue(z).all { it < -18 })
    }

    @Test fun westernSnowTongueMeandersFromTheMoraineAndSplitsAroundDampTill() {
        val land = ByteBuffer.wrap(night.land.encode()).order(ByteOrder.LITTLE_ENDIAN)
        val ice = mutableMapOf<Int, MutableList<Int>>()
        val till = mutableMapOf<Int, MutableList<Int>>()
        repeat(land.getInt(0)) { i ->
            val start = 8 + i * 20
            val x = land.getFloat(start).toInt()
            val z = land.getFloat(start + 8).toInt()
            if (x !in 24..52 || z !in -12..84) return@repeat
            val red = land.get(start + 12).toInt() and 255
            val green = land.get(start + 13).toInt() and 255
            val blue = land.get(start + 14).toInt() and 255
            if (blue - red > 48) ice.getOrPut(z) { mutableListOf() }.add(x)
            if (blue - red < -16 && green < 87) till.getOrPut(z) { mutableListOf() }.add(x)
        }
        val bends = (-10..40 step 2).map { z ->
            val bank = ice[z].orEmpty()
            assertTrue("Missing or solid sheet at z=$z", bank.size in 2..8)
            bank.average()
        }
        assertTrue("Straight edge", bends.max() - bends.min() > 6)
        val bars = (44..60 step 2).count { z ->
            val bank = ice[z].orEmpty()
            bank.size >= 2 && till[z].orEmpty().any { it > bank.first() && it < bank.last() }
        }
        assertTrue("Only $bars split bars with a wet channel", bars >= 5)
        assertTrue("Snow reached the yard", ice.keys.none { it >= 76 })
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

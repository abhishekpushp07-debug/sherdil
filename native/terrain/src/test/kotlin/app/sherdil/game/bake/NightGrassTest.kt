package app.sherdil.game.bake

import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.contains
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NightGrassTest {
    private fun trail(z: Double): Double {
        fun blend(start: Int, end: Int): Double {
            val t = ((z - start) / (end - start)).coerceIn(0.0, 1.0)
            return t * t * (3 - 2 * t)
        }
        return 78.65 + 1.86 * blend(116, 130) + 1.43 * sin((z - 136) * .132) * blend(136, 146) -
            .95 * (1 - blend(102, 115))
    }

    @Test fun leePocketsFrameBothBuildingsWithoutCoveringLampsDoorsLootOrStairs() {
        val scene = chowki7().withArmouryDoor().scenario
        val access = scene.items.map { it.pos } + scene.lamps
        val data = ByteBuffer.wrap(nightGrass().single().encode()).order(ByteOrder.LITTLE_ENDIAN)
        val count = data.int / 4
        assertTrue(count <= 2047)
        val north = IntArray(2)
        val south = IntArray(2)
        val side = IntArray(2)
        val silver = IntArray(2)
        val stalks = IntArray(2)
        val farther = IntArray(2)
        val eastPockets = IntArray(4)
        repeat(count) { card ->
            val from = 8 + card * 80
            fun axis(offset: Int) = List(4) { data.getFloat(from + it * 20 + offset).toDouble() }
            val xs = axis(0)
            val zs = axis(8)
            val west = xs.min()
            val east = xs.max()
            val top = zs.min()
            val bottom = zs.max()
            if (bottom < 88.0) {
                farther[if (east < 77.7) 0 else 1]++
                assertTrue("No tall silhouettes in the distance", axis(4).max() < 4.30)
                return@repeat
            }
            if (east > 88.5 && west < 105 && top < 110.0) {
                assertTrue("Keep the stair approach open", west > 92 || bottom < 96.6 || top > 99.6)
                assertTrue("Low growth along the dry approach", axis(4).max() in 4.12..4.30)
                for (p in access) assertTrue("Clear access to $p", hypot(p.x - p.x.coerceIn(west, east),
                    p.y - p.y.coerceIn(top, bottom)) >= .55)
                when {
                    east < 95 && bottom < 92 -> eastPockets[0]++
                    east < 92 && top > 94 && bottom < 96.6 -> eastPockets[1]++
                    east < 93 && top > 99.6 && bottom < 103 -> eastPockets[2]++
                    west > 100 && east < 104 && top > 106.4 -> eastPockets[3]++
                }
            }
            val index = when {
                west < 59.5 && east > 48.5 && bottom > 91.0 && top < 101.0 -> 0
                west < 88.5 && east > 80.0 && bottom > 92.0 && top < 100.0 -> 1
                else -> return@repeat
            }
            fun misses(x0: Double, z0: Double, x1: Double, z1: Double) =
                east < x0 || west > x1 || bottom < z0 || top > z1
            assertTrue("Outside the stone foundations", misses(49.42, 91.92, 58.58, 100.08) &&
                misses(80.92, 92.92, 87.08, 99.08))
            assertTrue("Both thresholds and stair landing", misses(52.7, 90.0, 55.9, 92.0) &&
                misses(80.6, 91.0, 83.3, 93.0) && misses(86.5, 96.6, 89.2, 99.6))
            for (p in access) assertTrue("Lamp or pickup at $p", hypot(p.x - p.x.coerceIn(west, east),
                p.y - p.y.coerceIn(top, bottom)) >= .55)
            assertTrue("Keep low against the stonework", axis(4).max() in 4.12..4.30)
            assertTrue("Visible anchors", axis(4).min() in 3.95..3.99)
            when {
                bottom < 92 + index -> north[index]++
                top > 100 - index -> south[index]++
                else -> side[index]++
            }
            val blue = data.get(from + 14).toInt() and 255
            val atlas = data.getShort(from + 16).toInt() and 65535
            if (atlas == 0 && blue >= 95) silver[index]++
            if (atlas == 32768 && blue < 90) stalks[index]++
        }
        for (i in 0..1) {
            assertTrue("Broken front, back and side tufts", minOf(north[i], south[i], side[i]) >= 8)
            assertTrue("Seed stalks within silver grass", silver[i] > 20 && stalks[i] >= 3)
            assertTrue("Patchy distant field on either bank", farther[i] >= 24)
        }
        assertTrue("Broken sedge on both sides of the stairs and below the east rock", eastPockets.all { it >= 6 })
    }

    @Test fun theFirstSnowbanksCarrySilverSedgeWithVisibleAnchorsInsteadOfLooseSeedHeads() {
        val data = ByteBuffer.wrap(nightGrass().single().encode()).order(ByteOrder.LITTLE_ENDIAN)
        val cards = data.int / 4
        assertTrue("Stay within the original batch", cards <= 2047)
        val banks = IntArray(2)
        repeat(cards) { card ->
            val i = 8 + card * 80
            fun coordinate(offset: Int) = data.getFloat(i + offset).toDouble()
            val x = coordinate(40)
            val z = coordinate(48)
            val side = x - trail(z)
            if (z !in 127.0..141.0 || abs(side) > 5.0) return@repeat
            banks[if (side < 0) 0 else 1]++
            val root = ((142.5 - z) / 6).coerceIn(0.0, 4.0) - coordinate(44)
            val silver = data.get(i + 14).toInt() and 255
            val base = data.get(i + 54).toInt() and 255
            assertTrue("Keep the dark root in the snow", root in .01.. .031)
            assertTrue("Light catches the tip", silver >= 100 && silver - base > 40)
            assertTrue("Breeze", coordinate(0) - x in .025.. .14)
            assertEquals("Use the continuous blade coverage", 0, data.getShort(i + 16).toInt())
        }
        assertTrue("Two sides of the opening track", banks.all { it >= 45 })
    }

    @Test fun winterGrassIsOneBoundedRepeatableBatchWithGroundedRootsAndClearTreads() {
        val encoded = nightGrass().single().encode()
        assertArrayEquals(encoded, nightGrass().single().encode())
        val data = ByteBuffer.wrap(encoded).order(ByteOrder.LITTLE_ENDIAN)
        val vertices = data.int
        val indices = data.int
        val cards = vertices / 4
        assertTrue(cards in 500..2400)
        assertEquals(4 * cards, vertices)
        assertEquals(6 * cards, indices)
        val gaps = BooleanArray(30)
        var left = 0
        var right = 0
        var sheltered = 0
        var reeds = 0
        val walls = chowki7().withArmouryDoor().scenario.cover.map { it.shape }.filterIsInstance<Shape.Box>()
        val pockets = IntArray(3)
        var crowns = 0
        repeat(cards) {
            var start = 0
            var tipX = 0.0
            var tipZ = 0.0
            var tipHeight = 0.0
            repeat(4) { corner ->
                val x = data.float.toDouble()
                val y = data.float.toDouble()
                val z = data.float.toDouble()
                val rgba = data.int
                val u = data.short.toInt() and 65535
                val v = data.short.toInt() and 65535
                assertEquals(176, rgba ushr 24)
                val ground = ((142.5 - z) / 6).coerceIn(0.0, 4.0)
                if (corner < 2) assertTrue(y - ground in 0.05..0.65)
                else assertTrue(ground - y in 0.01..0.15)
                assertTrue("Winding track", abs(x - trail(z)) > 1.25)
                assertTrue("Armoury fork", hypot(x - x.coerceIn(54.0, 84.0), z - 90.55) > 1.25)
                assertTrue("Alley", hypot(x - x.coerceIn(59.9, 77.7), z - 101.45) > 1.25)
                assertTrue("Turn", hypot(x - 59.9, z - z.coerceIn(90.55, 101.45)) > 1.25)
                val point = Vec2(x, z)
                assertTrue("Clear of cover at $point", walls.none { point in it })
                assertTrue("Player spawn", hypot(x - 80, z - 138) >= 1.2)
                assertTrue("Camera", hypot(x - 83.35, z - 143.4) > 1.0)
                if (corner == 0) {
                    tipX = x
                    tipZ = z
                    tipHeight = y - ground
                    start = u
                    assertTrue(start == 0 || start == 32768)
                    if (start == 32768) reeds++
                    val offset = x - trail(z)
                    if (z in 127.0..141.0 && abs(offset) <= 5) {
                        if (offset < 0) left++ else right++
                    }
                    if (hypot(x - 78, z - 131) in 1.0..1.9) sheltered++
                    if (z >= 120 && z < 150 && abs(offset) < 3) gaps[z.toInt() - 120] = true
                }
                if (corner == 2 && tipX > x + .016 && tipZ > z) {
                    assertTrue("Ankle-high sedge", tipHeight in 0.12..0.30)
                    if (z in 115.8..117.3) {
                        for (i in pockets.indices) if (x in 70.0 + 10.5 * i..77.0 + 10.5 * i) pockets[i]++
                    }
                    if (z in 118.5..123.4 && abs(x - trail(z)) < 5) crowns++
                }
                assertEquals(if (corner < 2) 0 else 65535, v)
                assertEquals(if (corner % 2 == 0) start else minOf(65535, start + 32768), u)
            }
        }
        assertTrue("Both sides at the approach", minOf(left, right) >= 45)
        assertTrue("Anchor boulder", sheltered > 12)
        assertTrue("Sparse taller seed heads", reeds in 10..cards / 4)
        assertTrue("Breaks in verge", gaps.any { !it })
        assertTrue("Broken grass against all three sandbag walls", pockets.all { it >= 12 })
        assertTrue("Low, windblown verge at the crest", crowns >= 30)
        repeat(cards) { card ->
            repeat(6) { assertEquals(card, (data.short.toInt() and 65535) / 4) }
        }
        assertEquals(0, data.remaining())
    }
}

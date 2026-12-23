package app.sherdil.game.bake

import app.sherdil.game.terrain.Chowki7
import app.sherdil.game.terrain.HeightField
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MeadowTest {
    @Test fun meadowIsStableAndUsesBothHalvesOfTheAtlasInOneBatch() {
        val ground = Chowki7.create()
        val encoded = meadow(ground).encode()
        assertArrayEquals(encoded, meadow(ground).encode())
        val buffer = ByteBuffer.wrap(encoded).order(ByteOrder.LITTLE_ENDIAN)
        val vertices = buffer.int
        val indices = buffer.int
        val cards = vertices / 4
        assertTrue(cards in 1..5000)
        assertEquals(cards * 4, vertices)
        assertEquals(cards * 6, indices)
        var flowers = 0
        var upper = 0
        var east = 0
        var west = 0
        var lower = 0
        repeat(cards) {
            var start = 0
            repeat(4) { corner ->
                val x = buffer.float.toDouble()
                val y = buffer.float
                val z = buffer.float.toDouble()
                val color = buffer.int
                val u = buffer.short.toInt() and 65535
                val v = buffer.short.toInt() and 65535
                assertEquals(176, color ushr 24)
                if (corner == 0) {
                    start = u
                    assertTrue(start == 0 || start == 32768)
                    if (start == 32768) {
                        flowers++
                        assertTrue("Violet petal tips", (color ushr 16 and 255) > (color ushr 8 and 255))
                    }
                    if (z in 35.0..70.0) upper++
                    if (z in 70.0..122.0) lower++
                    if (z in 40.0..59.0 && abs(x - trailCenter(z)) < 4.5) {
                        if (x > trailCenter(z)) east++ else west++
                    }
                }
                assertEquals(if (corner % 2 == 0) start else minOf(65535, start + 32768), u)
                assertEquals(if (corner < 2) 0 else 65535, v)
                val h = y - ground.floor(x, z)!!.up
                if (corner < 2) assertTrue(h in 0.08..0.42) else assertTrue(h in -0.03..0.0)
                assertTrue("Card reaches tread", abs(x - trailCenter(z)) >= 1.17)
            }
        }
        assertTrue(upper > cards * 2 / 3 && lower > 200)
        assertTrue(minOf(east, west) > 200)
        assertTrue(flowers in 30..cards / 20)
        repeat(cards) { card ->
            repeat(6) { assertEquals(card, (buffer.short.toInt() and 65535) / 4) }
        }
        assertEquals(0, buffer.remaining())
    }

    @Test fun individualCardsStayUprightWithBothRootsEmbeddedOnSlopingGround() {
        val hill = HeightField(81, 111, 2.0) { x, z -> .3 * x - .23 * z }
        val data = ByteBuffer.wrap(meadow(hill).encode()).order(ByteOrder.LITTLE_ENDIAN)
        val cards = data.int / 4
        repeat(cards) { card ->
            val base = 8 + card * 80
            val width = hypot(
                data.getFloat(base) - data.getFloat(base + 20),
                data.getFloat(base + 8) - data.getFloat(base + 28),
            )
            for (i in base..base + 20 step 20) {
                val x = data.getFloat(i)
                val z = data.getFloat(i + 8)
                val y = data.getFloat(i + 44)
                val height = data.getFloat(i + 4) - y
                assertTrue(width / height in 1.49f..2.01f)
                assertEquals(x, data.getFloat(i + 40), 0f)
                assertEquals(z, data.getFloat(i + 48), 0f)
                assertTrue(y - hill.floor(x.toDouble(), z.toDouble())!!.up in -.03..0.0)
                val top = data.getInt(i + 12)
                val bottom = data.getInt(i + 52)
                assertTrue((top and 255) > (bottom and 255))
            }
        }
    }
}

package app.sherdil.game.bake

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
            18.15 * (1 - blend(94, 113))
    }

    @Test fun winterGrassIsOneBoundedRepeatableBatchWithGroundedRootsAndClearTreads() {
        val encoded = nightGrass().single().encode()
        assertArrayEquals(encoded, nightGrass().single().encode())
        val data = ByteBuffer.wrap(encoded).order(ByteOrder.LITTLE_ENDIAN)
        val vertices = data.int
        val indices = data.int
        val cards = vertices / 4
        assertTrue(cards in 500..4000)
        assertEquals(4 * cards, vertices)
        assertEquals(6 * cards, indices)
        val gaps = BooleanArray(30)
        var left = 0
        var right = 0
        var sheltered = 0
        var reeds = 0
        repeat(cards) {
            var start = 0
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
                assertTrue("Player spawn", hypot(x - 80, z - 138) >= 1.2)
                assertTrue("Camera", hypot(x - 83.35, z - 143.4) > 1.0)
                if (corner == 0) {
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
                assertEquals(if (corner < 2) 0 else 65535, v)
                assertEquals(if (corner % 2 == 0) start else minOf(65535, start + 32768), u)
            }
        }
        assertTrue("Both sides at the approach", minOf(left, right) >= 45)
        assertTrue("Anchor boulder", sheltered > 12)
        assertTrue("Sparse taller seed heads", reeds in 10..cards / 4)
        assertTrue("Breaks in verge", gaps.any { !it })
        repeat(cards) { card ->
            repeat(6) { assertEquals(card, (data.short.toInt() and 65535) / 4) }
        }
        assertEquals(0, data.remaining())
    }
}

package app.sherdil.game.bake

import app.sherdil.game.ridges.KashmirRidges
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.floor
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TreelineTest {
    @Test fun oneRepeatableBatchHasGapsAndBuriedRootsOnActualWoodlandFaces() {
        val hills = KashmirRidges.build().first()
        val encoded = treeline(hills).encode()
        assertArrayEquals(encoded, treeline(hills).encode())
        val buffer = ByteBuffer.wrap(encoded).order(ByteOrder.LITTLE_ENDIAN)
        val vertices = buffer.int
        val indices = buffer.int
        assertTrue(vertices / 4 in 2500..4500)
        assertEquals(6 * (vertices / 4), indices)
        val density = IntArray(64)
        val positions = hills.positions
        val columns = hills.indices[2].toInt() and 65535
        val crest = positions.size / (3 * columns) - 2

        fun restsOnFace(x: Float, y: Float, z: Float, face: Int): Boolean {
            fun vertex(i: Int) = 3 * (hills.indices[face + i].toInt() and 65535)
            val a = vertex(0)
            val b = vertex(1)
            val c = vertex(2)
            fun area(i: Int, j: Int) = (positions[i] - x) * (positions[j + 2] - z) -
                (positions[i + 2] - z) * (positions[j] - x)
            val total = area(a, b) + area(b, c) + area(c, a)
            val u = area(b, c) / total
            val v = area(c, a) / total
            val w = area(a, b) / total
            if (minOf(u, v, w) < -.001f) return false
            val ground = u * positions[a + 1] + v * positions[b + 1] + w * positions[c + 1]
            return ground - y in 0.3f..1.5f
        }

        var lowerSlope = 0
        repeat(vertices / 4) {
            val offset = buffer.position()
            val x = (buffer.getFloat(offset) + buffer.getFloat(offset + 20)) * .5f
            val y = buffer.getFloat(offset + 4)
            val z = (buffer.getFloat(offset + 8) + buffer.getFloat(offset + 28)) * .5f
            val bearing = atan2(x - 80.0, 110.0 - z) / (2 * PI)
            val column = ((bearing - floor(bearing)) * columns).toInt().coerceAtMost(columns - 1)
            density[column * density.size / columns]++
            val ring = (crest / 4 until crest).firstOrNull { row ->
                val first = 6 * (row * columns + column)
                restsOnFace(x, y, z, first) || restsOnFace(x, y, z, first + 3)
            } ?: error("No buried root on the rising slope at ($x, $z)")
            if (ring * 2 < crest) lowerSlope++
            repeat(4) { corner ->
                buffer.position(offset + 20 * corner + 12)
                assertEquals(232, buffer.int ushr 24)
                assertTrue(buffer.short.toInt() in -1..0)
                assertEquals(if (corner < 2) -1 else 0, buffer.short.toInt())
            }
        }
        assertTrue("Scattered firs below the main belt", lowerSlope in 1..(vertices / 12))
        assertTrue("Broken treeline", density.max() > 2 * density.min())
        repeat(indices) { assertTrue((buffer.short.toInt() and 65535) < vertices) }
        assertEquals(0, buffer.remaining())
    }
}

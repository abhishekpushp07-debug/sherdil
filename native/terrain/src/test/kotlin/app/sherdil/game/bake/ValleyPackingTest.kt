package app.sherdil.game.bake

import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class ValleyPackingTest {
    @Test fun recordsUseLittleEndianAndKeepUnsignedIndices() {
        val geometry = Geometry(layer = 85)
        repeat(32769) { i -> geometry.vertex(i.toFloat(), -4f, 0f, 0x82afee, 0.25f, 1f) }
        geometry.face(0, 1, 32768)
        val bytes = ByteBuffer.wrap(geometry.encode()).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(32769, bytes.int)
        assertEquals(3, bytes.int)
        assertEquals(-4f, bytes.getFloat(12), 0f)
        assertEquals(0x82, bytes[20].toInt() and 255)
        assertEquals(85, bytes[23].toInt())
        assertEquals(16384, bytes.getShort(24).toInt() and 65535)
        assertEquals(65535, bytes.getShort(26).toInt() and 65535)
        assertEquals(32768, bytes.getShort(bytes.limit() - 2).toInt() and 65535)
    }

    @Test fun cullingBoundsHaveMarginOnEveryAxisEvenForFlatPatches() {
        val mesh = Geometry(85)
        assertThrows(IllegalArgumentException::class.java) { mesh.bounds() }
        mesh.vertex(-82.75f, 6f, -91f, 0)
        mesh.vertex(-90f, 6f, 115.375f, 0)
        mesh.vertex(-79f, 6f, 22f, 0)
        val box = mesh.bounds()
        assertEquals(6, box.size)
        assertArrayEquals(floatArrayOf(-84.5f, 6f, 12.1875f), box.copyOf(3), .0001f)
        val radius = floatArrayOf(5.5f, 0f, 103.1875f)
        for (i in 0..2) assertTrue(box[i + 3] - radius[i] in .009f..0.011f)
    }

    @Test fun invalidGeometryNeverShips() {
        val mesh = Geometry(85)
        assertThrows(IllegalArgumentException::class.java) { mesh.vertex(0f, Float.NaN, 0f, 0) }
        repeat(3) { mesh.vertex(it.toFloat(), it.toFloat(), 0f, 0) }
        assertThrows(IllegalArgumentException::class.java) { mesh.face(0, 1, 3) }
        assertThrows(IllegalArgumentException::class.java) { mesh.face(0, 1, -1) }
    }
}

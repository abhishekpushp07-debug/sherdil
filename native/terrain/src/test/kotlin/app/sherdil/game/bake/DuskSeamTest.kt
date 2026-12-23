package app.sherdil.game.bake

import app.sherdil.game.ridges.KashmirRidges
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class DuskSeamTest {
    // Compare all 20 bytes, including the exposure and surface direction packed for dusk.
    private data class Vertex(val x: Int, val y: Int, val z: Int, val color: Int, val uv: Int)
    private data class Edge(val a: Vertex, val b: Vertex)

    private fun exposed(pieces: List<ByteArray>): Int {
        require(pieces.isNotEmpty())
        val border = HashSet<Edge>()
        for (bytes in pieces) {
            val data = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val count = data.int
            val size = data.int
            require(count >= 3 && size > 0 && size % 3 == 0)
            val points = Array(count) { Vertex(data.int, data.int, data.int, data.int, data.int) }
            fun next() = points[data.short.toInt() and 65535]
            fun match(a: Vertex, b: Vertex) {
                if (!border.remove(Edge(b, a))) check(border.add(Edge(a, b)))
            }
            repeat(size / 3) {
                val a = next()
                val b = next()
                val c = next()
                match(a, b)
                match(b, c)
                match(c, a)
            }
            assertFalse(data.hasRemaining())
        }
        return border.count { Float.fromBits(it.a.y) >= 0f || Float.fromBits(it.b.y) >= 0f }
    }

    @Test fun eachBakedDuskBeltClosesAtNorthAndAtEverySectorJoin() {
        val belts = duskShadows(KashmirRidges.build(dusk = true))
        assertEquals(3, belts.size)
        for (belt in belts) {
            val packed = ridgeSectors(belt).map { it.encode() }
            assertEquals(8, packed.size)
            assertTrue("Dropping the sector west of north should expose the cut", exposed(packed.dropLast(1)) > 0)
            assertEquals("Visible seam between packed ridge sectors", 0, exposed(packed))
        }
    }
}

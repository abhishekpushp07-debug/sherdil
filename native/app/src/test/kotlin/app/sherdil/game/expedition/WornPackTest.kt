package app.sherdil.game.expedition

import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class WornPackTest {
    private fun piece(seed: Int, count: Int = 3, last: Int = 2): PatrolMesh {
        val data = ByteBuffer.allocateDirect(count * 28).put(0, seed.toByte())
        val ids = ByteBuffer.allocateDirect(6).order(ByteOrder.nativeOrder())
        ids.putShort(0).putShort(1).putShort(last.toShort()).flip()
        return PatrolMesh(count, 3, data, ids)
    }

    @Test fun upgradesAndRetriesSelectOnlyWornPartsInOneBodyDraw() {
        val parts = (0..3).map { piece(it) }
        val body = withFieldPack(parts.first(), parts.drop(1))
        assertEquals(12, body.count)
        assertTrue(body.indices.isDirect && body.vertices.isDirect)
        assertEquals(listOf(3, 6, 9, 12, 3, 9), listOf(0, 1, 2, 3, 0, 2).map(body::indicesFor))
        assertEquals((0..11).toList(), List(12) { body.indices.getShort(it * 2).toInt() and 65535 })
        for (level in parts.indices) {
            assertEquals(level, body.vertices.get(84 * level).toInt())
            assertEquals(0, parts[level].indices.position())
            assertEquals(0, parts[level].vertices.position())
        }
        assertThrows(IllegalArgumentException::class.java) { body.indicesFor(4) }
    }

    @Test fun indicesAreUnsignedAndEveryPartMustReferenceItsOwnVertices() {
        val large = piece(0, 32768)
        val pack = (1..3).map { piece(it) }
        val combined = withFieldPack(large, pack)
        assertEquals(32770, combined.indices.getShort(10).toInt() and 65535)
        assertThrows(IllegalArgumentException::class.java) { withFieldPack(large, listOf(piece(1, last = 3)) + pack.drop(1)) }
        assertThrows(IllegalArgumentException::class.java) { withFieldPack(piece(0, 65534), pack) }
        assertThrows(IllegalArgumentException::class.java) { withFieldPack(large, pack.drop(1)) }
    }
}

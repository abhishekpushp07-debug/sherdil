package app.sherdil.game.bake

import app.sherdil.game.ridges.KashmirRidges
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RidgeSectorsTest {
    private data class PositionBits(val x: Int, val y: Int, val z: Int)

    private fun face(a: Int, b: Int, c: Int) =
        (a.toLong() shl 32) or (b.toLong() shl 16) or c.toLong()

    private fun encoded(batch: Geometry) = ByteBuffer.wrap(batch.encode()).order(ByteOrder.LITTLE_ENDIAN)

    @Test fun everyTriangleRetainsItsCoordinatesWindingAndPackedDisplayColour() {
        for (ridge in KashmirRidges.build()) {
            val positions = ridge.positions
            val source = (positions.indices step 3).associate { i ->
                PositionBits(
                    positions[i].toRawBits(), positions[i + 1].toRawBits(), positions[i + 2].toRawBits(),
                ) to i / 3
            }
            assertEquals(positions.size / 3, source.size)
            val remaining = HashSet<Long>()
            fun index(i: Int) = ridge.indices[i].toInt() and 65535
            for (i in ridge.indices.indices step 3) {
                assertTrue(remaining.add(face(index(i), index(i + 1), index(i + 2))))
            }

            val pieces = ridgeSectors(ridge)
            assertEquals(8, pieces.size)
            for (piece in pieces) {
                val bytes = encoded(piece)
                val count = bytes.int
                val indices = bytes.int
                val original = IntArray(count) {
                    val id = source.getValue(PositionBits(bytes.int, bytes.int, bytes.int))
                    for (channel in 0..2) {
                        val linear = ridge.colors[id * 3 + channel].toDouble()
                        val srgb = if (linear < .0031308) 12.92 * linear else 1.055 * linear.pow(1 / 2.4) - .055
                        assertEquals((255 * srgb).roundToInt().coerceIn(0, 255), bytes.get().toInt() and 255)
                    }
                    assertEquals(85, bytes.get().toInt())
                    assertEquals(0, bytes.int) // Both UV components.
                    id
                }
                fun next() = original[bytes.short.toInt() and 65535]
                repeat(indices / 3) {
                    assertTrue("Extra or reordered face", remaining.remove(face(next(), next(), next())))
                }
                assertEquals(0, bytes.remaining())
            }
            assertTrue("Missing faces", remaining.isEmpty())
        }
    }

    @Test fun horizontalFrustumPlanesAloneCullAtLeastAThirdOfVerticesAtEightHeadings() {
        val ridges = KashmirRidges.build()
        val original = ridges.sumOf { it.positions.size / 3 }
        val boxes = ridges.flatMap(::ridgeSectors).map { batch ->
            val bytes = encoded(batch)
            val xs = List(batch.size) { bytes.getFloat(8 + it * 20).toDouble() - 80.0 }
            val zs = List(batch.size) { bytes.getFloat(16 + it * 20).toDouble() - 46.0 }
            Box(batch.size, xs.min(), xs.max(), zs.min(), zs.max())
        }
        assertTrue("Only seam vertices should be duplicated", boxes.sumOf { it.count } < original * 1.01)
        for (turn in 0 until 8) {
            val heading = (350 + turn * 45) % 360
            val drawn = boxes.filter { it.visible(heading) }.sumOf { it.count }
            assertTrue("Heading $heading drew $drawn of $original", drawn in 1..(2 * original / 3))
        }
    }

    // Eye at the initial approach, level, 46° vertical FOV, 16:9. Ignore all other clip planes.
    private class Box(val count: Int, val west: Double, val east: Double, val north: Double, val south: Double) {
        fun visible(heading: Int): Boolean {
            fun overlaps(nx: Double, nz: Double) =
                maxOf(nx * west, nx * east) + maxOf(nz * north, nz * south) >= 0.0
            val yaw = Math.toRadians(heading.toDouble())
            val x = sin(yaw)
            val z = -cos(yaw)
            val side = tan(Math.toRadians(23.0)) * 16 / 9
            return overlaps(side * x - z, side * z + x) && overlaps(side * x + z, side * z - x)
        }
    }
}

package app.sherdil.game.bake

import app.sherdil.game.ridges.KashmirRidges
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RidgeSectorsTest {
    private data class PositionBits(val x: Int, val y: Int, val z: Int)

    private fun face(a: Int, b: Int, c: Int) =
        (a.toLong() shl 32) or (b.toLong() shl 16) or c.toLong()

    private fun encoded(batch: Geometry) = ByteBuffer.wrap(batch.encode()).order(ByteOrder.LITTLE_ENDIAN)

    @Test fun duskPacksShelteredNorthwestLightAndSlopeWithoutMovingTheRidges() {
        val sunLength = sqrt(.88 * .88 + .43 * .43 + .20 * .20)
        var hollow = 0
        for ((day, dusk) in KashmirRidges.build().zip(KashmirRidges.build(dusk = true))) {
            assertArrayEquals(day.positions, dusk.positions, 0f)
            assertArrayEquals(day.indices, dusk.indices)
            assertTrue(day.colors.indices.count { day.colors[it] != dusk.colors[it] } > 1000)
            val p = dusk.positions
            val source = (p.indices step 3).associate { i ->
                PositionBits(p[i].toRawBits(), p[i + 1].toRawBits(), p[i + 2].toRawBits()) to i
            }
            val stride = (dusk.indices[2].toInt() and 65535) * 3
            var lit = 0
            var shade = 0
            val sectors = ridgeSectors(dusk)
            assertEquals(8, sectors.size)
            for (sector in sectors) {
                val data = encoded(sector)
                val count = data.int
                data.int
                repeat(count) {
                    val i = source.getValue(PositionBits(data.int, data.int, data.int))
                    data.int
                    val light = (data.short.toInt() and 65535) / 65535.0
                    val up = (data.short.toInt() and 65535) / 65535.0
                    if (i < stride || i >= p.size - 2 * stride) return@repeat
                    // Reconstruct the face direction from the final neighbouring world vertices.
                    val left = if (i % stride == 0) i + stride - 3 else i - 3
                    val right = if ((i + 3) % stride == 0) i + 3 - stride else i + 3
                    fun along(axis: Int) = p[right + axis].toDouble() - p[left + axis]
                    fun across(axis: Int) = p[i + stride + axis].toDouble() - p[i - stride + axis]
                    fun cross(a: Int, b: Int) = along(a) * across(b) - along(b) * across(a)
                    val x = cross(1, 2)
                    val y = cross(2, 0)
                    val z = cross(0, 1)
                    val length = sqrt(x * x + y * y + z * z)
                    val direct = maxOf(0.0, (-.88 * x + .43 * y - .20 * z) / (sunLength * length))
                    val recess = ((.5 * (p[left + 1] + p[right + 1]) - p[i + 1]) * .65).coerceIn(0.0, 1.0)
                    val expected = direct * (1 - .55 * recess * recess * (3 - 2 * recess))
                    assertEquals(expected, light, .0001)
                    assertEquals((y / length).coerceIn(0.0, 1.0), up, .0001)
                    if (light > .65) lit++
                    if (light < .10) shade++
                    if (direct - light > .01) hollow++
                }
            }
            assertTrue("Lit and shaded faces", lit > 30 && shade > 30)
        }
        assertTrue("Rock and ice recesses attenuate sunlight", hollow > 200)
    }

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
            val xs = List(batch.size) { bytes.getFloat(8 + it * 20).toDouble() - 79.1 }
            val zs = List(batch.size) { bytes.getFloat(16 + it * 20).toDouble() - 53.0 }
            Box(batch.size, xs.min(), xs.max(), zs.min(), zs.max())
        }
        assertTrue("Only seam vertices should be duplicated", boxes.sumOf { it.count } < original * 1.01)
        for (turn in 0 until 8) {
            val heading = (316 + turn * 45) % 360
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

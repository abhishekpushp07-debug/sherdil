package app.sherdil.game.bake

import app.sherdil.game.terrain.Chowki7
import app.sherdil.game.terrain.HeightField
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sin
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreeTest {
    @Test fun rockAndGrassFrameBothSidesOfTheActualTrailWithoutCoveringTheTread() {
        val ground = Chowki7.create()
        val encoded = scree(ground).encode()
        assertArrayEquals(encoded, scree(ground).encode())
        val batch = ByteBuffer.wrap(encoded).order(ByteOrder.LITTLE_ENDIAN)
        val vertices = batch.int
        val indices = batch.int
        assertTrue(vertices in 1 until 65535)
        assertEquals(8 + 20 * vertices + 2 * indices, encoded.size)
        assertTrue(indices / 3 in 15000..22000)
        assertEquals(0, indices % 3)
        var roots = 0
        var outcrops = 0
        var left = 0
        var right = 0
        repeat(vertices) {
            val x = batch.float.toDouble()
            val y = batch.float
            val z = batch.float.toDouble()
            assertEquals(205, batch.int ushr 24)
            assertEquals("Solid material has no UV offset", 0, batch.int)
            val center = 80.0 + 6.4 * sin((z - 54.0) * .091) + 1.7 * sin((z - 54.0) * .173)
            val offset = x - center
            assertTrue("Rock or blade crosses the trail at $x, $z", abs(offset) >= 1.2)
            val height = y - ground.floor(x, z)!!.up
            if (height < 0.0) roots++
            if (height > .65) outcrops++
            if (z in 40.0..54.0 && abs(offset) < 2.4 && height > 0.0) {
                if (offset < 0.0) left++ else right++
            }
        }
        assertTrue(roots > 1000 && outcrops > 12)
        assertTrue("Both path edges in the foreground", minOf(left, right) > 100)
        repeat(indices) { assertTrue((batch.short.toInt() and 65535) < vertices) }
        assertEquals(0, batch.remaining())
    }

    @Test fun scatterFollowsTheSampledGradeEvenAtBladeAndFlareVertices() {
        fun plane(grade: Double): ByteBuffer {
            val field = HeightField(81, 111, 2.0) { x, z -> (x - z) * grade }
            return ByteBuffer.wrap(scree(field).encode()).order(ByteOrder.LITTLE_ENDIAN)
        }
        val flat = plane(0.0)
        val slope = plane(.25)
        val vertices = flat.int
        assertEquals(vertices, slope.int)
        assertEquals(flat.int, slope.int)
        repeat(vertices) {
            val x = flat.float
            val y = flat.float
            val z = flat.float
            assertEquals(x, slope.float, 0f)
            assertEquals(y + (x - z) * .25f, slope.float, .00001f)
            assertEquals(z, slope.float, 0f)
            assertEquals("Vertex colour and layer", flat.int, slope.int)
            assertEquals("Packed UV", flat.int, slope.int)
        }
    }
}

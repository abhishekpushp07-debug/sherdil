package app.sherdil.game.bake

import app.sherdil.game.terrain.Chowki7
import app.sherdil.game.terrain.HeightField
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeodarsTest {
    @Test fun oneRepeatableWoodlandBatchLeavesTheTrailsYardAndWestViewClear() {
        val encoded = deodars(Chowki7.create()).single().encode()
        assertArrayEquals(encoded, deodars(Chowki7.create()).single().encode())
        val buffer = ByteBuffer.wrap(encoded).order(ByteOrder.LITTLE_ENDIAN)
        val vertices = buffer.int
        val indices = buffer.int
        assertTrue(vertices in 1..65535)
        assertEquals(8 + 20 * vertices + 2 * indices, encoded.size)
        assertTrue(indices / 3 in 1..30000)
        assertEquals(0, indices % 3)
        var left = false
        var right = false
        repeat(vertices) {
            val x = buffer.float
            val y = buffer.float
            val z = buffer.float
            assertEquals(255, buffer.int ushr 24)
            buffer.int // Normalized unsigned short UV pair
            assertTrue(x in 0f..160f && z in 0f..220f && y.isFinite())
            assertTrue("Central ascent and return", abs(x - 80f) >= 5f)
            assertTrue("West corridor", x > 112f || z !in 100f..121f)
            assertTrue("Post and trench", x !in 40f..112f || z !in 100f..138f)
            if (z in 20f..36f && y > 20f) {
                if (x in 56f..66f) left = true
                if (x in 87f..96f) right = true
            }
        }
        assertTrue("Both sides of the upper viewpoint", left && right)
        repeat(indices) { assertTrue((buffer.short.toInt() and 65535) < vertices) }
        assertEquals(0, buffer.remaining())
    }

    @Test fun onlyTheBoughsUseNeedleCoverageAndEachFaceHasASingleMaterial() {
        val buffer = ByteBuffer.wrap(deodars(Chowki7.create()).single().encode()).order(ByteOrder.LITTLE_ENDIAN)
        val size = buffer.int
        val indices = buffer.int
        val uv = IntArray(size) {
            buffer.position(buffer.position() + 16)
            buffer.int
        }
        fun nextUv() = uv[buffer.short.toInt() and 65535]
        fun u(p: Int) = (p and 65535) / 65535f
        fun v(p: Int) = (p ushr 16) / 65535f
        var bark = 0
        repeat(indices / 3) {
            val a = nextUv()
            val b = nextUv()
            val c = nextUv()
            if (a == 0 && b == 0 && c == 0) {
                bark++
            } else {
                assertTrue(minOf(v(a), v(b), v(c)) in 0.001f..0.01f)
                assertTrue(maxOf(v(a), v(b), v(c)) in 0.99f..0.999f)
                val area = (u(b) - u(a)) * (v(c) - v(a)) - (v(b) - v(a)) * (u(c) - u(a))
                assertTrue("Each spray crosses the stem", abs(area) > .30f)
            }
        }
        assertEquals(8 * (8 * 8 + 12 * 6 + 34 * 5), bark)
        assertTrue(indices / 3 > bark)
    }

    @Test fun everyRootFollowsASteepPlaneWithOutwardFacingSides() {
        fun slope(x: Double, z: Double) = .46 * x - .35 * z
        val ground = HeightField(81, 111, 2.0, heightAt = ::slope)
        val buffer = ByteBuffer.wrap(deodars(ground).single().encode()).order(ByteOrder.LITTLE_ENDIAN)
        val size = buffer.int
        val indices = buffer.int
        val x = FloatArray(size)
        val h = FloatArray(size)
        val z = FloatArray(size)
        for (i in 0 until size) {
            x[i] = buffer.float
            val y = buffer.float
            z[i] = buffer.float
            buffer.int
            buffer.int
            h[i] = y - slope(x[i].toDouble(), z[i].toDouble()).toFloat()
        }
        // Each side touching the soil must cross it, with the outside of the
        // triangle facing away from the vertical axis of its individual trunk.
        var rootFaces = 0
        fun index() = buffer.short.toInt() and 65535
        repeat(indices / 3) {
            val a = index()
            val b = index()
            val c = index()
            if (minOf(h[a], h[b], h[c]) >= 0f || maxOf(h[a], h[b], h[c]) <= 0f) return@repeat
            assertTrue(minOf(h[a], h[b], h[c]) < -.08f)
            assertTrue(maxOf(h[a], h[b], h[c]) > .08f)
            val nx = (h[b] - h[a]) * (z[c] - z[a]) - (z[b] - z[a]) * (h[c] - h[a])
            val nz = (x[b] - x[a]) * (h[c] - h[a]) - (h[b] - h[a]) * (x[c] - x[a])
            val mx = (x[a] + x[b] + x[c]) / 3f
            val mz = (z[a] + z[b] + z[c]) / 3f
            assertTrue("Root winding", nx * (mx - Math.round(mx)) + nz * (mz - Math.round(mz)) > 0f)
            rootFaces++
        }
        // Every authored site contributes two crossing triangles per side of its root flare.
        assertEquals(2 * (8 * 8 + 12 * 6 + 34 * 5), rootFaces)
    }
}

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
        assertTrue(indices / 3 in 1..30000)
        assertEquals(0, indices % 3)
        var left = false
        var right = false
        repeat(vertices) {
            val x = buffer.float
            val y = buffer.float
            val z = buffer.float
            assertEquals(255, buffer.int ushr 24)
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

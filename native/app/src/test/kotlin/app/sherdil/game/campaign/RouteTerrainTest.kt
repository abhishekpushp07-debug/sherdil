package app.sherdil.game.campaign

import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class RouteTerrainTest {
    @Test fun theFootingStaysLevelBeneathAllThreeRoutesAndBothFlanksRise() {
        val fingerprints = mutableSetOf<Int>()
        for (id in 2..4) {
            val a = routeTerrain(id)
            assertTrue(a.count in 5000..65535)
            assertEquals(a.count * 20, a.vertices.remaining())
            assertEquals(a.indexCount * 2, a.indices.remaining())
            assertEquals(0, a.indexCount % 3)
            val v = a.vertices.duplicate().order(ByteOrder.nativeOrder())
            val i = a.indices.duplicate().order(ByteOrder.nativeOrder())
            while (i.hasRemaining()) assertTrue((i.short.toInt() and 65535) < a.count)
            var west = false
            var east = false
            var flat = 0
            while (v.hasRemaining()) {
                val x = v.float - 80f
                val h = v.float
                val y = 430f - v.float
                v.position(v.position() + 8)
                assertTrue(h.isFinite())
                if (abs(x) <= 18 && y in -5f..185f) {
                    if (id == 4 && abs(x) < 5.01 && y in 58.5f..62.5f) {
                        assertTrue(h in -3.5f..0f)
                    } else assertEquals(0f, h, .0001f)
                    flat++
                }
                if (h > 35f && x < -40) west = true
                if (h > 35f && x > 40) east = true
            }
            assertTrue(west && east && flat > 900)
            assertEquals(a.vertices, routeTerrain(id).vertices)
            fingerprints += a.vertices.hashCode()
        }
        assertEquals(3, fingerprints.size)
    }

    @Test fun theRidgeHasOnlyOneWalkableSurfaceOnEitherBankAndNoInvisibleFloorAtTheCut() {
        val mesh = routeTerrain(4)
        val v = mesh.vertices.duplicate().order(ByteOrder.nativeOrder())
        val indices = mesh.indices.duplicate().order(ByteOrder.nativeOrder()).asShortBuffer()
        fun height(east: Double, north: Double): Double {
            var h = Double.NEGATIVE_INFINITY
            indices.rewind()
            while (indices.hasRemaining()) {
                val a = (indices.get().toInt() and 65535) * 20
                val b = (indices.get().toInt() and 65535) * 20
                val c = (indices.get().toInt() and 65535) * 20
                val ax = v.getFloat(a)
                val az = v.getFloat(a + 8)
                val bx = v.getFloat(b) - ax
                val bz = v.getFloat(b + 8) - az
                val cx = v.getFloat(c) - ax
                val cz = v.getFloat(c + 8) - az
                val det = bx * cz - cx * bz
                if (abs(det) < 1e-6) continue
                val u = ((80 + east - ax) * cz - (430 - north - az) * cx) / det
                val w = ((430 - north - az) * bx - (80 + east - ax) * bz) / det
                if (u < -1e-5 || w < -1e-5 || u + w > 1.00001) continue
                h = maxOf(h, v.getFloat(a + 4) * (1 - u - w) + u * v.getFloat(b + 4) + w * v.getFloat(c + 4))
            }
            return h
        }
        for (x in listOf(-4.0, -1.25, .0, 1.25, 4.0)) {
            for (y in listOf(59.0, 60.5, 62.0)) assertTrue(height(x, y) in -3.5..-2.55)
            for (y in listOf(58.4, 62.6)) assertEquals(.0, height(x, y), 1e-5)
        }
        for (x in listOf(-5.1, 5.1)) assertEquals(.0, height(x, 60.5), 1e-5)
    }
}

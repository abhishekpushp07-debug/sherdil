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
                    assertEquals(0f, h, .0001f)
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
}

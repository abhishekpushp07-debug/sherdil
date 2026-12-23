package app.sherdil.game.bake

import app.sherdil.firstnight.chowki7
import app.sherdil.rules.Vec2
import app.sherdil.rules.contains
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class CrustTest {
    @Test fun theBrokenLipsEmergeFromSnowWithoutClosingTheTread() {
        val world = chowki7().start(7L)
        val data = ByteBuffer.wrap(trailCrust().encode()).order(ByteOrder.LITTLE_ENDIAN)
        val n = data.int
        val count = data.int
        assertTrue(count / 3 in 250..1500)
        var left = 0
        var right = 0
        var runs = 0
        val coverage = BooleanArray(24)
        val heights = DoubleArray(n)
        repeat(n) { i ->
            val x = data.float.toDouble()
            val y = data.float.toDouble()
            val z = data.float.toDouble()
            assertEquals(153, data.int ushr 24)
            data.int
            val offset = x - nightRoute(z)
            val point = Vec2(x,z)
            assertTrue(world.cover.none { point in it.shape })
            assertTrue(abs(offset) in 1.03..2.1)
            val h = y - nightLevel(z)
            heights[i] = h
            assertTrue(h in -.05..0.080)
            if (h > .025) {
                if (offset < 0) left++ else right++
                coverage[z.toInt() - 120] = true
            }
        }
        assertTrue(left > 20 && right > 20)
        for (i in 1 until coverage.size) if (coverage[i] && !coverage[i-1]) runs++
        assertTrue("Leave openings between snow deposits", runs >= 3)
        // Boundary edges of an open patch are all buried, including its two ends.
        val edges = mutableMapOf<Pair<Int,Int>,Int>()
        repeat(count/3) {
            val tri = IntArray(3) { data.short.toInt() and 65535 }
            for (i in 0..2) {
                val a = tri[i]
                val b = tri[(i + 1) % 3]
                val key = minOf(a,b) to maxOf(a,b)
                edges[key] = (edges[key] ?: 0) + 1
            }
        }
        assertTrue(edges.values.any { it == 1 })
        for ((pair, uses) in edges) {
            assertTrue(uses in 1..2)
            if (uses == 1) assertTrue("No floating open seam", heights[pair.first] < 0 && heights[pair.second] < 0)
        }
    }
}

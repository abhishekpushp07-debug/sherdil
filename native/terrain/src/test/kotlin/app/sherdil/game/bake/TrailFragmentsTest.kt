package app.sherdil.game.bake

import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.Vec2
import app.sherdil.rules.contains
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrailFragmentsTest {
    @Test fun fragmentsAreGroundedAlongBothBanksClearOfCoverAndWithinBudget() {
        val world = chowki7().withArmouryDoor().start(7L)
        val bytes = trailFragments(world).encode()
        assertArrayEquals(bytes, trailFragments(world).encode())
        val data = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val vertices = data.int
        val indices = data.int
        assertTrue(indices / 3 in 1500..3600)
        val heights = DoubleArray(vertices)
        var left = 0
        var right = 0
        var slabs = 0
        var trench = 0
        var rock = 0
        repeat(vertices) { i ->
            val x = data.float.toDouble()
            val y = data.float.toDouble()
            val z = data.float.toDouble()
            assertEquals(216, data.int ushr 24)
            data.int
            val offset = x - nightRoute(z)
            assertTrue(abs(offset) > 1.25)
            val point = Vec2(x, z)
            assertTrue(world.cover.none { point in it.shape })
            val h = y - nightLevel(z)
            heights[i] = h
            assertTrue(h in -0.15..-0.015 || h in 0.003..0.11)
            if (h > .060) slabs++
            if (h < 0) {
                if (z < 117.5) trench++
                if (hypot(x - 78, z - 131) < 2.1) rock++
                if (offset < 0) left++ else right++
            }
        }
        assertTrue(slabs > 4 && minOf(left, right) > 100)
        assertTrue(rock > 10 && trench > 20)
        val anchored = BooleanArray(vertices)
        repeat(indices / 3) {
            val tri = IntArray(3) { data.short.toInt() and 65535 }
            assertEquals(3, tri.toSet().size)
            if (tri.any { heights[it] < 0 }) tri.forEach { anchored[it] = true }
        }
        assertTrue("Every corner must share a side with a buried root", anchored.all { it })
        assertEquals(0, data.remaining())
    }
}

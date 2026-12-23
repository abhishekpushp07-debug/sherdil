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
        val mission = chowki7().withArmouryDoor()
        val world = mission.start(7L)
        val access = mission.scenario.items.map { it.pos } + mission.scenario.lamps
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
        val eastRoots = IntArray(3)
        val eastSlabs = IntArray(3)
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
            if (x in 87.0..105.0 && z in 88.0..110.0) {
                assertTrue("Stair and landing", x > 92 || z !in 96.6..99.6)
                assertTrue("Keep pickups and lamps clear", access.none { hypot(it.x - x, it.y - z) < .55 })
                val bank = when {
                    x < 92 && z in 94.0..96.6 -> 0
                    x < 93 && z in 99.6..103.0 -> 1
                    x in 100.0..104.0 && z > 106.4 -> 2
                    else -> -1
                }
                if (bank >= 0) {
                    if (h < 0) eastRoots[bank]++
                    if (h > .060) eastSlabs[bank]++
                }
            }
            if (h > .060) slabs++
            if (h < 0) {
                if (z < 117.5) trench++
                if (hypot(x - 78, z - 131) < 2.1) rock++
                if (offset < 0) left++ else right++
            }
        }
        assertTrue(slabs > 4 && minOf(left, right) > 100)
        assertTrue(rock > 10 && trench > 20)
        assertTrue("Three shale fans with raised heads on the east approach",
            eastRoots.all { it >= 35 } && eastSlabs.all { it > 0 })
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

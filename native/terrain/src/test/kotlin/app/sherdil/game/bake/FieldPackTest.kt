package app.sherdil.game.bake

import app.sherdil.actors.rig.Bone
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FieldPackTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun theFieldBagGrowsFromTheTorsoOutWithoutUsingTheRifleJoint() {
        packFieldKit(temp.root)
        val shapes = (1..3).map { level ->
            val part = temp.root.resolve("ruck$level.bin")
            assertTrue("Missing load level $level", part.isFile)
            val buffer = ByteBuffer.wrap(part.readBytes())
            assertEquals(0x53444131, buffer.int)
            assertEquals(69, buffer.int)
            val count = buffer.int
            val indices = buffer.int
            assertTrue(count in 24..900 && indices in 72..2100 && indices % 3 == 0)
            buffer.order(ByteOrder.LITTLE_ENDIAN)
            val points = List(count) {
                val p = List(3) { buffer.float }
                assertTrue(p[0] in -.26f.. .26f && p[1] in .92f..1.51f && p[2] in .068f.. .36f)
                buffer.position(buffer.position() + 3)
                assertEquals(192, buffer.get().toInt() and 255)
                val joints = List(4) { buffer.get().toInt() and 255 }
                val weights = List(4) { buffer.short.toInt() and 65535 }
                assertEquals(65535, weights.sum())
                for (k in joints.indices) if (weights[k] > 0) {
                    assertTrue(joints[k] in Bone.WAIST.ordinal..Bone.CHEST.ordinal)
                }
                p
            }
            assertEquals(count, List(indices) { buffer.short.toInt() and 65535 }.toSet().also {
                assertTrue(it.all { id -> id < count })
            }.size)
            assertFalse(buffer.hasRemaining())
            points
        }
        val base = shapes[0]
        assertTrue("The bag must meet the back", base.minOf { it[2] } < .124f)
        assertTrue("The lid clears the tunic", base.maxOf { it[2] } > .24f)
        val area = shapes.indices.map { level ->
            val points = shapes.take(level + 1).flatten()
            fun extent(k: Int) = points.maxOf { it[k] } - points.minOf { it[k] }
            extent(0) * extent(1)
        }
        assertTrue(area[0] > .075f && area[1] > 1.17 * area[0] && area[2] > 1.17 * area[1])
    }
}

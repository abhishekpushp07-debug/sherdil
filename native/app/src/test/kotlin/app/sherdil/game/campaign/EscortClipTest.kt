package app.sherdil.game.campaign

import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class EscortClipTest {
    @Test fun oneBoundedUploadPerKindReproducesAllMotionAndRestTriangles() {
        assertTrue(escortClips(4).isEmpty())
        for (op in 2..3) {
            val clips = escortClips(op)
            assertEquals(if (op == 2) 6 else 1, clips.size)
            var bytes = 0L
            for ((kind, clip) in clips) {
                val mesh = clip.batch
                assertEquals(op == 3, kind == Feature.MULE)
                assertTrue(mesh.count in 3..65535)
                assertTrue(mesh.indices.isDirect && mesh.vertices.isDirect)
                assertEquals(20 * mesh.count, mesh.vertices.remaining())
                assertEquals(2 * mesh.indexCount, mesh.indices.remaining())
                bytes += mesh.vertices.remaining() + mesh.indices.remaining()
                val order = ByteOrder.nativeOrder()
                val indices = mesh.indices.duplicate().order(order)
                val points = mesh.vertices.duplicate().order(order)
                var next = 0
                val poses = mutableSetOf<Int>()
                repeat(STRIDE_FRAMES + 1) { frame ->
                    val source = escortPose(kind, frame)
                    val faces = source.indices.duplicate().order(order)
                    val vertices = source.vertices.duplicate().order(order)
                    assertEquals(next, clip.start(frame))
                    assertEquals(source.indexCount, clip.length(frame))
                    poses += vertices.hashCode()
                    repeat(source.indexCount) {
                        val original = (faces.short.toInt() and 65535) * 20
                        val target = (indices.short.toInt() and 65535) * 20
                        if (target >= points.limit()) fail("Invalid index on $kind pose $frame")
                        for (offset in 0..16 step 4) {
                            if (vertices.getInt(original + offset) != points.getInt(target + offset))
                                fail("Topology or material changed on $kind pose $frame")
                        }
                    }
                    next += clip.length(frame)
                }
                assertEquals("Frozen poses in $kind", STRIDE_FRAMES + 1, poses.size)
                assertEquals(mesh.indexCount, next)
                repeat(mesh.count) { i ->
                    for (axis in 0..2) {
                        val a = points.getFloat(i * 20 + axis * 4)
                        assertTrue(a.isFinite() && kotlin.math.abs(a - mesh.bounds[axis]) < mesh.bounds[axis + 3] + .0001f)
                    }
                }
            }
            println("Op $op packed bytes $bytes")
            assertTrue("Animation geometry budget", bytes <= if (op == 2) 6_500_000L else 1_000_000L)
        }
    }
}

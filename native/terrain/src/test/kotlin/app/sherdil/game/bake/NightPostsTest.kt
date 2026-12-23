package app.sherdil.game.bake

import app.sherdil.firstnight.ARMOURY_DOOR
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NightPostsTest {
    @Test fun everyBlockerHasItsOwnGroundedMeshAndDoorsRemainPassable() {
        val world = chowki7().withArmouryDoor().start(1L)
        val batches = nightPosts(world)
        assertEquals(world.cover.map { it.id }.toSet() + setOf(-1L, -2L, -3L), batches.keys)
        var triangles = 0
        for ((id, mesh) in batches) {
            val data = ByteBuffer.wrap(mesh.encode()).order(ByteOrder.LITTLE_ENDIAN)
            val n = data.int
            val count = data.int
            assertTrue(n in 3..65535 && count > 0 && count % 3 == 0)
            triangles += count / 3
            val x = FloatArray(n)
            val y = FloatArray(n)
            val z = FloatArray(n)
            for (i in 0 until n) {
                x[i] = data.float
                y[i] = data.float
                z[i] = data.float
                assertEquals(205, data.int ushr 24)
                assertEquals(0, data.int)
            }
            if (id > 0) {
                val cover = world.cover.single { it.id == id }
                val box = when (val s = cover.shape) {
                    is Shape.Box -> s
                    is Shape.Circle -> Shape.Box(s.x - s.r, s.y - s.r, 2 * s.r, 2 * s.r)
                }
                val ground = world.terrain.height(Vec2(box.x, box.y))
                assertTrue("Buried base for $id", y.min() <= ground)
                assertEquals("Cover class for $id", ground + cover.kind.height.metres, y.max().toDouble(), .06)
                assertTrue("East/west footprint for $id", x.all { it >= box.x - .12 && it <= box.x + box.w + .12 })
                assertTrue("North/south footprint for $id", z.all { it >= box.y - .12 && it <= box.y + box.h + .12 })
            }
            fun index() = (data.short.toInt() and 65535).also { assertTrue(it < n) }
            repeat(count / 3) {
                val a = index()
                val b = index()
                val c = index()
                // A lintel or door frame must not leave an invisible obstruction after opening.
                fun spans(axis: FloatArray, value: Float) =
                    value in minOf(axis[a], axis[b], axis[c])..maxOf(axis[a], axis[b], axis[c])
                if (spans(y, 5.6f)) {
                    val north = minOf(z[a], z[b], z[c])
                    val south = maxOf(z[a], z[b], z[c])
                    if (id != ARMOURY_DOOR && north < 92.4f && south > 91.9f) assertTrue(!spans(x, 54.3f))
                    if (north < 93.4f && south > 92.9f) assertTrue(!spans(x, 81.95f))
                }
            }
            assertEquals(0, data.remaining())
        }
        assertTrue("Keep the whole post within budget", triangles < 30000)
    }
}

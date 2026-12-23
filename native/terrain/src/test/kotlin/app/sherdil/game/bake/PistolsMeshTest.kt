package app.sherdil.game.bake

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.JOINTS
import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Weapon
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PistolsMeshTest {
    private val sockets = SOCKETS.getValue(Weapon.PISTOL)

    private data class Vertex(val p: Vec3, val role: Int)

    private fun pistol(): List<List<Vertex>> {
        val data = ByteBuffer.wrap(packPatrol(emptyList(), Weapon.PISTOL))
        assertEquals(0x53444131, data.int)
        assertEquals(JOINTS + 1, data.int)
        val count = data.int
        val indices = data.int
        assertEquals(16 + 28 * count + 2 * indices, data.limit())
        assertTrue(indices % 3 == 0)
        data.order(ByteOrder.LITTLE_ENDIAN)
        val vertices = List(count) {
            val point = Vec3(data.float.toDouble(), data.float.toDouble(), data.float.toDouble())
            assertTrue(point.x.isFinite() && point.y.isFinite() && point.z.isFinite())
            val role = data.int ushr 24
            assertTrue(role == 128 || role == 120)
            assertEquals(JOINTS, data.int)
            assertEquals(65535L, data.long)
            Vertex(point, role)
        }
        return List(indices / 3) {
            List(3) { vertices[data.short.toInt() and 65535] }.also { triangle ->
                assertTrue(triangle.all { it.role == triangle[0].role })
                val (a, b, c) = triangle.map { it.p }
                assertTrue(((b - a) cross (c - a)).length > 1e-8)
            }
        }.also { assertEquals(0, data.remaining()) }
    }

    @Test fun sculptHasARecessedMuzzleAndRegisteredIronSights() {
        val triangles = pistol()
        assertTrue("budget: ${triangles.size}", triangles.size in 180..560)
        val fixed = triangles.filter { it.first().role == 128 }
        val muzzle = sockets.muzzle
        val tip = fixed.flatten().map { it.p }.filter { abs(it.z - muzzle.z) < 1e-6 }.distinct()
        assertTrue("annular rim with twelve sides", tip.size >= 24)
        assertTrue(tip.all { abs(it.y - muzzle.y) <= .0081 && abs(it.x - muzzle.x) <= .0081 })
        assertEquals(muzzle.z, fixed.flatten().minOf { it.p.z }, 1e-6)
        assertTrue("muzzle opening", !crosses(fixed, muzzle + Vec3(0.0, 0.0, -.005), muzzle + Vec3(0.0, 0.0, .002)))
        assertTrue("recessed muzzle floor", crosses(fixed, muzzle + Vec3(0.0, 0.0, -.005), muzzle + Vec3(0.0, 0.0, .007)))
        val (rear, front) = sockets.sight!!
        assertTrue(crosses(fixed, front + Vec3(0.0, .0001, 0.0), front - Vec3.UP * .010))
        assertTrue(!crosses(fixed, rear + Vec3(0.0, 0.0, .015), rear + Vec3.FORWARD * .015))
        for (x in listOf(-.009, .009)) {
            assertTrue(crosses(fixed, rear + Vec3(x, .004, 0.0), rear + Vec3(x, -.010, 0.0)))
        }
    }

    @Test fun theOnlyMovingMagazineFitsTheGripThroughTheVerticalReloadArc() {
        val triangles = pistol()
        val fixed = triangles.filter { it.first().role == 128 }
        val moving = triangles.filter { it.first().role == 120 }
        assertTrue(moving.size in 32..100)
        val mag = moving.flatten().map { it.p }.distinct()
        val feed = sockets.feed!!
        assertTrue(mag.minOf { it.y } in feed.y - .020 .. feed.y - .008)
        assertTrue(mag.maxOf { it.y } in feed.y + .080 .. feed.y + .105)
        assertTrue(mag.all { abs(it.x - feed.x) < .014 })
        assertTrue("empty open well", !crosses(fixed, feed - Vec3.UP * .08, feed + Vec3.UP * .085))
        assertTrue("a side of the grip still exists", crosses(fixed, feed + Vec3(0.0, .03, 0.0), feed + Vec3(.025, .03, 0.0)))
        for (v in mag.filter { it.y > feed.y + .002 }) {
            assertTrue("inner magazine vertex has clear extraction at $v",
                !crosses(fixed, v + Vec3.UP * .0001, v - Vec3.UP * .13))
        }
        assertTrue("base pad is visible below the fixed grip", fixed.flatten().minOf { it.p.y } > mag.minOf { it.y })
    }

    private fun crosses(triangles: List<List<Vertex>>, from: Vec3, to: Vec3): Boolean {
        val ray = to - from
        return triangles.any { t ->
            val (a, b, c) = t.map { it.p }
            val edge1 = b - a
            val edge2 = c - a
            val across = ray cross edge2
            val det = edge1 dot across
            if (abs(det) < 1e-10) return@any false
            val offset = from - a
            val u = (offset dot across) / det
            val v = (ray dot (offset cross edge1)) / det
            val along = (edge2 dot (offset cross edge1)) / det
            u >= -1e-8 && v >= -1e-8 && u + v <= 1.0 + 1e-8 && along in 1e-8..1.0
        }
    }
}

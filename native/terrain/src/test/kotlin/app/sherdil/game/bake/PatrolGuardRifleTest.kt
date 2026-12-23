package app.sherdil.game.bake

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Weapon
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PatrolGuardRifleTest {
    @Test fun theCurvedMagazineAndStockKeepTheGripAndFlashAnchors() {
        val weapon = Weapon.AK
        val s = SOCKETS.getValue(weapon)
        val data = ByteBuffer.wrap(packPatrol(emptyList(), weapon))
        val count = data.getInt(8)
        val triangles = data.getInt(12) / 3
        assertTrue(triangles in 1..1000)
        data.position(16)
        data.order(ByteOrder.LITTLE_ENDIAN)
        val points = List(count) {
            val p = Vec3(data.float.toDouble(), data.float.toDouble(), data.float.toDouble())
            data.position(data.position() + 16)
            p
        }
        fun profile(z: Double) = points.filter { abs(it.z - z) < .00001 }.distinct()
        val butt = s.butt!!
        for (tip in listOf(butt, s.muzzle)) {
            val ring = profile(tip.z)
            assertEquals(8, ring.size)
            assertEquals(tip.x, ring.map { it.x }.average(), .00001)
            assertEquals(tip.y, ring.map { it.y }.average(), .00001)
        }
        assertEquals(butt.z, points.maxOf { it.z }, .00001)
        assertEquals(s.muzzle.z, points.minOf { it.z }, .00001)
        val (rear, front) = s.sight!!
        assertTrue(points.any { (it - front).length < .01 })
        for (side in listOf(-1, 1)) {
            assertTrue(points.any { (it - rear).length < .017 && side * it.x > .004 && it.y > rear.y })
        }
        val feed = s.feed!!
        val leadingEdge = points.filter { it.y < .04 && it.z < -.06 }.groupBy { it.y }
            .mapValues { (_, row) -> row.minOf { it.z } }
        assertTrue(leadingEdge.values.distinct().size >= 4)
        assertTrue(points.any { it.y < -.11 && it.z < feed.z - .076 })
        // A quarter roll rests the prop on its side with 23 mm of grade clearance.
        assertTrue(points.all { abs(it.x) <= .02301 })
        repeat(triangles) {
            fun next() = points[data.short.toInt() and 65535]
            val a = next()
            val b = next()
            val c = next()
            assertTrue(((b - a) cross (c - a)).length > 1e-9)
        }
        assertEquals(0, data.remaining())
    }
}

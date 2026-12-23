package app.sherdil.game.bake

import app.sherdil.actors.hold.BOLT_TRAVEL
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.lidEnds
import app.sherdil.actors.rig.JOINTS
import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Weapon
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PatrolActionGunTest {
    private data class Vertex(val point: Vec3, val role: Int)

    private fun gun(weapon: Weapon): Pair<List<Vec3>, List<Vec3>> {
        val source = ByteBuffer.wrap(packPatrol(emptyList(), weapon))
        assertEquals(0x53444131, source.int)
        assertEquals(JOINTS + 1, source.int)
        val count = source.int
        val indices = source.int
        assertTrue(indices % 3 == 0)
        assertTrue("craft and budget", indices / 3 in 320..1000)
        assertEquals(16 + count * 28 + indices * 2, source.limit())
        source.order(ByteOrder.LITTLE_ENDIAN)
        val vertices = List(count) {
            val point = Vec3(source.float.toDouble(), source.float.toDouble(), source.float.toDouble())
            assertTrue(point.x.isFinite() && point.y.isFinite() && point.z.isFinite())
            val role = source.int ushr 24
            assertTrue(role == 128 || role == 124 || role == 112)
            assertEquals(JOINTS, source.int)
            assertEquals(65535L, source.long)
            Vertex(point, role)
        }
        repeat(indices / 3) {
            val triangle = List(3) { vertices[source.short.toInt() and 65535] }
            assertTrue(triangle.all { it.role == triangle.first().role })
            val (a, b, c) = triangle.map { it.point }
            assertTrue(((b - a) cross (c - a)).length > 1e-8)
        }
        assertEquals(0, source.remaining())
        val (rigid, moving) = vertices.filter { it.role != 112 }.partition { it.role == 128 }
        assertTrue(moving.size in 24..250)
        return rigid.map { it.point } to moving.map { it.point }
    }

    @Test fun sniperBoltHasOnlyTheBakedBoltAndKnobInTheMotionGroup() {
        val weapon = Weapon.SNIPER
        val sockets = SOCKETS.getValue(weapon)
        val (fixed, moving) = gun(weapon)
        val knob = checkNotNull(sockets.bolt)
        val port = checkNotNull(sockets.feed)
        assertEquals(sockets.muzzle.z, fixed.minOf { it.z }, 1e-6)
        assertEquals(checkNotNull(sockets.butt).z, fixed.maxOf { it.z }, 1e-6)
        val grip = moving.filter { it.x > knob.x - .009 }
        assertTrue(grip.size >= 12)
        assertTrue("knob centred on socket", grip.minOf { (it - knob).length } < .012)
        assertTrue("no fixed duplicate at the knob", fixed.none { (it - knob).length < .010 })
        assertTrue(moving.all { it.z in -.17.. .047 && it.y in .05.. .145 })
        assertTrue("recessed loading opening remains clear", fixed.none {
            abs(it.x - port.x) < .014 && abs(it.z - port.z) < .022 && it.y in .112.. .159
        })
        val openGrip = grip.map { it + Vec3(0.0, 0.0, BOLT_TRAVEL) }
        assertTrue(openGrip.minOf { (it - knob - Vec3(0.0, 0.0, BOLT_TRAVEL)).length } < .012)
        assertTrue(fixed.none { v -> openGrip.any { (it - v).length < .004 } })
    }

    @Test fun lmgLidSweepsUpFromTheFrontPivotAndLeavesARecessedTray() {
        val weapon = Weapon.LMG
        val sockets = SOCKETS.getValue(weapon)
        val (fixed, moving) = gun(weapon)
        val (pivot, tail) = lidEnds(checkNotNull(sockets.feed), 0.0)
        assertEquals(sockets.muzzle.z, fixed.minOf { it.z }, 1e-6)
        assertEquals(checkNotNull(sockets.butt).z, fixed.maxOf { it.z }, 1e-6)
        assertEquals(pivot.z, moving.minOf { it.z }, 1e-6)
        assertEquals(tail.z, moving.maxOf { it.z }, 1e-6)
        assertTrue(moving.all { abs(it.x) <= .037 && it.y in .143.. .175 })
        assertTrue("no fixed lid duplicate", fixed.none {
            abs(it.x) < .021 && it.z in pivot.z + .022..tail.z - .022 && it.y in .144.. .177
        })
        val (rearSight, frontSight) = checkNotNull(sockets.sight)
        assertTrue("rear sight joins the receiver", fixed.any {
            abs(it.z - rearSight.z) <= .013 && it.y in .095.. .102
        })
        assertTrue("front sight joins the muzzle housing", fixed.any {
            abs(it.z - frontSight.z) <= .019 && it.y in .094.. .106
        })
        val openTail = lidEnds(checkNotNull(sockets.feed), 1.0).second
        val far = moving.filter { abs(it.z - tail.z) < 1e-6 }
        assertTrue("cover rises quickly into the open pose", openTail.y - tail.y > .145)
        assertTrue("rear edge follows the established hand contact", far.any { abs(it.y - tail.y) < .008 })
    }
}

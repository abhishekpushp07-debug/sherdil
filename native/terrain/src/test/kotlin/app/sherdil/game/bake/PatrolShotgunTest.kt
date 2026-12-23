package app.sherdil.game.bake

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Weapon
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class PatrolShotgunTest {
    @Test fun tubeAndBoreAreSeparateAndTheLoadingGateClearsThePathOfAShell() {
        val raw = ByteBuffer.wrap(packPatrol(emptyList(), Weapon.SHOTGUN))
        val count = raw.getInt(8)
        assertTrue(raw.getInt(12) / 3 in 150..1200)
        raw.position(16)
        raw.order(ByteOrder.LITTLE_ENDIAN)
        val metal = mutableListOf<Vec3>()
        repeat(count) {
            val p = Vec3(raw.float.toDouble(), raw.float.toDouble(), raw.float.toDouble())
            if (raw.int ushr 24 == 128) metal.add(p)
            raw.position(raw.position() + 12)
        }
        val s = SOCKETS.getValue(Weapon.SHOTGUN)
        val lip = metal.filter { abs(it.z - s.muzzle.z) < .00001 }
        assertTrue("round front profile", lip.distinct().size >= 8)
        assertEquals(s.muzzle.y, (lip.maxOf { it.y } + lip.minOf { it.y }) / 2, .0001)
        assertEquals(s.butt!!.z, metal.maxOf { it.z }, .00001)
        val port = s.feed!!
        val gate = metal.filter { abs(it.z - port.z) < .047 && it.y < port.y + .010 }
        assertTrue("both walls around the open gate", gate.any { it.x < -.011 } && gate.any { it.x > .011 })
        assertTrue("no metal through the loose round", gate.none { abs(it.x) < .011 })
        assertTrue("lower tube cap", metal.any { it.z < -.47 && it.y < .030 })
        assertTrue("bead sight", metal.any { (it - s.sight!!.front).length < .007 })
    }
}

package app.sherdil.game.bake

import app.sherdil.actors.rig.JOINTS
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.tools.block
import app.sherdil.rules.Weapon
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PackWeaponsTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun nearPatrolRifleKeepsTheGripAndFlashButHasAContouredSilhouette() {
        val data = ByteBuffer.wrap(packPatrol(emptyList(), Weapon.INSAS))
        val count = data.getInt(8)
        val triangles = data.getInt(12) / 3
        data.position(16)
        data.order(ByteOrder.LITTLE_ENDIAN)
        val vertices = List(count) {
            val p = Vec3(data.float.toDouble(), data.float.toDouble(), data.float.toDouble())
            data.position(data.position() + 16)
            p
        }
        val sockets = app.sherdil.actors.hold.SOCKETS.getValue(Weapon.INSAS)
        val nose = vertices.filter { kotlin.math.abs(it.z - sockets.muzzle.z) < .0001 }
        assertTrue("round muzzle silhouette", nose.map { it.x to it.y }.distinct().size >= 8)
        assertEquals(sockets.muzzle.y, (nose.maxOf { it.y } + nose.minOf { it.y }) / 2, .0001)
        assertEquals(0.0, nose.maxOf { it.x } + nose.minOf { it.x }, .0001)
        assertEquals(sockets.butt!!.z, vertices.maxOf { it.z }, .0001)
        assertEquals(sockets.muzzle.z, vertices.minOf { it.z }, .0001)
        val sight = sockets.sight!!.front
        val front = vertices.filter { kotlin.math.abs(it.z - sight.z) < .012 }
        val marker = front.filter { kotlin.math.abs(it.x) < .003 }
        val pedestal = front.filter { kotlin.math.abs(it.y - sight.y) < .03 &&
            kotlin.math.abs(it.x) in 0.009..0.010 }
        assertTrue("floating front sight", marker.minOf { it.y } <= pedestal.maxOf { it.y })
        assertTrue(marker.maxOf { it.y } >= sight.y)
        assertTrue(vertices.filter { it.y < -.06 }.map { it.y }.distinct().size >= 3)
        assertTrue(triangles in 1..1200)
        repeat(triangles) {
            fun read() = vertices[data.short.toInt() and 65535]
            val a = read()
            val b = read()
            val c = read()
            assertTrue(((b - a) cross (c - a)).length > 1e-9)
        }
    }

    @Test fun eachFirearmIsOneIndependentGripSpaceMesh() {
        val folder = temp.root.resolve("patrol")
        packWeapons(folder)
        val firearms = Weapon.entries.filter { it.firstMode != null }
        assertEquals(firearms.map { it.id + ".bin" }.toSet(), folder.list()!!.toSet())
        for (weapon in firearms) {
            val bytes = folder.resolve(weapon.id + ".bin").readBytes()
            val data = ByteBuffer.wrap(bytes)
            assertEquals(0x53444131, data.int)
            assertEquals(JOINTS + 1, data.int)
            val vertices = data.int
            val indices = data.int
            assertTrue(vertices in 1..65534 && indices > 0 && indices % 3 == 0)
            assertEquals(16 + 28 * vertices + 2 * indices, bytes.size)
            data.order(ByteOrder.LITTLE_ENDIAN)
            repeat(vertices) {
                repeat(3) { assertTrue(data.float.isFinite()) }
                assertEquals(128, data.int ushr 24)
                assertEquals(JOINTS, data.int)
                assertEquals(65535L, data.long)
            }
            repeat(indices) { assertTrue((data.short.toInt() and 65535) < vertices) }
            assertEquals(0, data.remaining())
        }
    }

    @Test fun separatingTheWeaponLeavesAllLegacyVertexBytesUnchanged() {
        val sample = listOf(block(Vec3.ZERO, Vec3(.3, .7, .2), Vec3(1.0, 1.0, 1.0), Surface.CAMOUFLAGE))
        for (weapon in listOf(Weapon.INSAS, Weapon.AK)) {
            val full = packPatrol(sample, weapon)
            val body = packPatrol(sample, weapon, includeWeapon = false)
            val gun = packPatrol(emptyList(), weapon)
            fun vertices(bytes: ByteArray) = bytes.copyOfRange(16, 16 + 28 * ByteBuffer.wrap(bytes).getInt(8))
            assertArrayEquals(vertices(full), vertices(body) + vertices(gun))
            assertEquals(full.size, body.size + gun.size - 16)
        }
    }
}

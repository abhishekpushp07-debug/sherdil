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

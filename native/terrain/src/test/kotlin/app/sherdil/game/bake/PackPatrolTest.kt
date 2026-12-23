package app.sherdil.game.bake

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.JOINTS
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.tools.MeshBuilder
import app.sherdil.rules.Weapon
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PackPatrolTest {
    // Exercise the real rifle and a joint seam without running the full sculptor for unit tests.
    private val cloth = MeshBuilder().apply {
        val skin = listOf(3 to .40, 5 to .30, 6 to .20, (JOINTS - 1) to .10)
        val white = Vec3(1.0, 1.0, 1.0)
        vertex(Vec3.ZERO, Vec3.UP, .02, .09, white, skin)
        vertex(Vec3.RIGHT, Vec3.UP, .16, .04, white, skin)
        vertex(Vec3.FORWARD, Vec3.UP, .21, .02, white, skin)
        triangle(Surface.CAMOUFLAGE, 0, 1, 2)
    }.build()

    @Test fun bigEndianHeaderAndLittleEndianSkinHaveAnIndependentRigidRifleJoint() {
        for (weapon in listOf(Weapon.INSAS, Weapon.AK)) {
            val bytes = packPatrol(listOf(cloth), weapon)
            assertArrayEquals(bytes, packPatrol(listOf(cloth), weapon))
            val data = ByteBuffer.wrap(bytes)
            assertEquals(0x53444131, data.int)
            assertEquals(JOINTS + 1, data.int)
            val vertices = data.int
            val indices = data.int
            assertTrue(vertices in 4..65534 && indices > 3 && indices % 3 == 0)
            assertEquals(16 + 28 * vertices + 2 * indices, bytes.size)
            data.order(ByteOrder.LITTLE_ENDIAN)
            var muzzle = 0f
            var butt = 0f
            repeat(vertices) { i ->
                val x = data.float
                val y = data.float
                val z = data.float
                val rgba = data.int
                val bone = IntArray(4) { data.get().toInt() and 255 }
                val weight = IntArray(4) { data.short.toInt() and 65535 }
                assertEquals(65535, weight.sum())
                if (i < 3) {
                    assertEquals(cloth.places[3 * i], x, 0f)
                    assertEquals(cloth.places[3 * i + 1], y, 0f)
                    assertEquals(cloth.places[3 * i + 2], z, 0f)
                    assertEquals(255, rgba ushr 24)
                    assertArrayEquals(cloth.joints.copyOfRange(4 * i, 4 * i + 4), bone)
                    for (k in weight.indices) assertEquals(cloth.weights[4 * i + k], weight[k] / 65535f, .00002f)
                } else {
                    assertTrue((rgba ushr 24) in setOf(128, 120))
                    assertEquals(JOINTS, bone[0])
                    assertEquals(65535, weight[0])
                    muzzle = minOf(muzzle, z)
                    butt = maxOf(butt, z)
                }
            }
            val sockets = SOCKETS.getValue(weapon)
            assertEquals(sockets.muzzle.z, muzzle.toDouble(), .005)
            assertEquals(sockets.butt!!.z, butt.toDouble(), .005)
            repeat(indices) { i ->
                val id = data.short.toInt() and 65535
                assertTrue(if (i < 3) id == i else id in 3 until vertices)
            }
            assertEquals(0, data.remaining())
        }
    }

    @Test fun thePlayerWebbingSharesTheBodyPaletteWithinTheClothingBudget() {
        val webbing = patrolWebbing()
        assertTrue(webbing.triangles > 0)
        assertTrue(webbing.triangles <= 95)
        val plain = packPatrol(listOf(cloth), Weapon.INSAS, includeWeapon = false)
        val worn = packPatrol(listOf(cloth), Weapon.INSAS, includeWeapon = false, webbing = webbing)
        val file = ByteBuffer.wrap(worn)
        assertEquals(0x53444131, file.int)
        assertEquals(JOINTS + 1, file.int)
        val vertices = file.int
        val indices = file.int
        val webbingCorners = webbing.parts.values.flatMap { it.asList() }
        val referenced = webbingCorners.distinct()
        assertEquals(cloth.vertices + referenced.size, vertices)
        assertEquals(3 + 3 * webbing.triangles, indices)
        assertEquals(16 + 28 * vertices + 2 * indices, worn.size)
        file.order(ByteOrder.LITTLE_ENDIAN)
        repeat(vertices) { i ->
            val at = file.position()
            repeat(3) { assertTrue(file.float.isFinite()) }
            repeat(3) { file.get() }
            val alpha = file.get().toInt() and 255
            val bones = IntArray(4) { file.get().toInt() and 255 }
            val weights = IntArray(4) { file.short.toInt() and 65535 }
            assertTrue(bones.all { it < JOINTS })
            assertEquals(65535, weights.sum())
            if (i < cloth.vertices) {
                assertEquals(240, alpha)
                assertArrayEquals(plain.copyOfRange(at, at + 15), worn.copyOfRange(at, at + 15))
                assertArrayEquals(plain.copyOfRange(at + 16, at + 28), worn.copyOfRange(at + 16, at + 28))
            } else {
                assertEquals(208, alpha)
                val source = referenced[i - cloth.vertices] * 4
                assertArrayEquals(webbing.joints.copyOfRange(source, source + 4), bones)
                for (k in weights.indices) assertEquals(webbing.weights[source + k], weights[k] / 65535f, .00002f)
            }
        }
        repeat(indices) { i ->
            val index = file.short.toInt() and 65535
            assertEquals(if (i < 3) i else cloth.vertices + referenced.indexOf(webbingCorners[i - 3]), index)
        }
        assertEquals(0, file.remaining())
    }

    @Test fun onlySentryClothIsDarkerThanItsMatchingHelmetPrint() {
        // Same print coordinates, light and fabric. Only the controlling bone differs.
        val swatch = MeshBuilder().apply {
            val white = Vec3(1.0, 1.0, 1.0)
            fun corner(at: Vec3, bone: Bone) = vertex(at, Vec3.UP, .02, .09, white, listOf(bone.ordinal to 1.0))
            val chest = corner(Vec3.ZERO, Bone.CHEST)
            val helmet = corner(Vec3.RIGHT, Bone.HEAD)
            val hip = corner(Vec3.FORWARD, Bone.PELVIS)
            triangle(Surface.CAMOUFLAGE, chest, helmet, hip)
        }.build()
        fun tints(weapon: Weapon): List<Int> {
            val bytes = packPatrol(listOf(swatch), weapon, includeWeapon = false)
            return List(3) { i -> (0..2).sumOf { k -> bytes[16 + i * 28 + 12 + k].toInt() and 255 } }
        }
        val (chest, helmet, hip) = tints(Weapon.AK)
        assertEquals(chest, hip)
        assertTrue("Distinct, visible sentry cloth", chest in helmet / 3..helmet * 3 / 5 && chest > 0)
        assertEquals(1, tints(Weapon.INSAS).distinct().size)
    }

    @Test fun theTwoUniformsRemainDistinctAfterBaking() {
        fun tint(weapon: Weapon) = ByteBuffer.wrap(packPatrol(listOf(cloth), weapon)).getInt(16 + 12)
        assertNotEquals(tint(Weapon.INSAS), tint(Weapon.AK))
    }
}

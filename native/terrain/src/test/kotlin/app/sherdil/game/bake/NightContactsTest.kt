package app.sherdil.game.bake

import app.sherdil.firstnight.ARMOURY_DOOR
import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NightContactsTest {
    private val world = chowki7().withArmouryDoor().start(7L)

    private fun ByteArray.at(x: Double, z: Double) =
        this[(z * 1152 / 220).toInt() * 768 + (x * 768 / 160).toInt()].toInt() and 255

    @Test fun theSmoothSlopeAndRemovableDoorsLeaveNoBakedStripes() {
        val land = nightContacts(world, emptyMap())
        assertEquals(768 * 1152, land.size)
        assertTrue(land.all { it == 255.toByte() })
        val breakable = world.cover.filter { it.kind.hp > 0 }.map { it.id }.toSet()
        val movable = nightPosts(world).filterKeys { it in breakable }
        assertTrue(ARMOURY_DOOR in movable && ChowkiId.WEST_FENCE in movable)
        assertArrayEquals(land, nightContacts(world, movable))
        assertArrayEquals(land, nightContacts(world, movable, listOf(Geometry(176)), Geometry(216)))
    }

    @Test fun aBentCardHasSoftRootContactAndAShortDownsunTail() {
        val dx = 160.0 / 768
        val dz = 220.0 / 1152
        val x = 190.5 * dx
        val z = 530.5 * dz
        val sedge = Geometry(176).apply {
            for (v in 0..1) for (side in -1..1 step 2) {
                vertex((x + (1 - v) * .14).toFloat(), if (v == 1) 3.97f else 4.28f,
                    (z + side * .12).toFloat(), 0, if (side < 0) 0f else .5f, v.toFloat())
            }
            face(0, 2, 1)
            face(1, 2, 3)
        }
        val map = nightContacts(world, emptyMap(), listOf(sedge))
        val root = map.at(x, z)
        assertTrue("Light through the stalks", root in 206..230)
        assertTrue("Contact peaks at the buried base", map.all { (it.toInt() and 255) >= root })
        assertTrue(map.at(x + dx, z) in (root + 1) until map.at(x - dx, z))
        assertTrue(map.at(x + dx, z + dz) < map.at(x + dx, z - dz))
        assertEquals("No opaque card shadow", 255, map.at(x + 3 * dx, z + dz))
    }

    @Test fun theActualRootsAndShaleShadeBothBanksButLeaveTheTreadsAndThresholdsClear() {
        val grass = nightGrass()
        val roots = nightContacts(world, emptyMap(), grass)
        val together = nightContacts(world, emptyMap(), grass, trailFragments(world))
        for ((xs, zs) in listOf((88..104) to (94..108), (74..86) to (126..141))) {
            var stems = 0
            var chips = 0
            for (row in zs.first * 5..zs.last * 5) for (col in xs.first * 5..xs.last * 5) {
                val base = roots.at(col / 5.0, row / 5.0)
                if (base < 245) stems++
                if (together.at(col / 5.0, row / 5.0) < base - 5) chips++
            }
            assertTrue("Missing sedge or stone contact within $xs, $zs", stems >= 20 && chips >= 3)
        }
        for (step in 450..760) {
            val z = step / 5.0
            for (side in -1..1) assertEquals(255, together.at(nightRoute(z) + .4 * side, z))
        }
        assertEquals(255, together.at(54.0, 92.0))
        assertEquals(255, together.at(81.8, 93.0))
        assertEquals(255, together.at(88.2, 98.05))
    }

    @Test fun aRoofProjectsOntoTheContinuousSlope() {
        val panel = Geometry(205).apply {
            vertex(39.5f, 4f, 127.5f, 0)
            vertex(40.5f, 4f, 127.5f, 0)
            vertex(39.5f, 4f, 128.5f, 0)
            vertex(40.5f, 4f, 128.5f, 0)
            face(0, 2, 1)
            face(1, 2, 3)
        }
        val map = nightContacts(world, mapOf(-2L to panel))
        // y = 4 - t intersects (142.5 - (128 + .20/.43 * t)) / 6.
        val fall = (4.0 - (142.5 - 128) / 6.0) / (1.0 - .20 / .43 / 6.0)
        assertTrue(map.at(40 + fall * .88 / .43, 128 + fall * .20 / .43) in 100..190)
        assertEquals(255, map.at(40.0, 128.0))
    }

    @Test fun theTankHasContactUnderItsBaseAndSofterShadeToTheEast() {
        val tank = nightPosts(world).filterKeys { it == ChowkiId.TANK }
        val map = nightContacts(world, tank)
        val contact = map.at(110.0, 117.0)
        val shadow = map.at(113.0, 117.8)
        assertTrue(contact in 45..115)
        assertTrue(shadow in 120..205)
        assertEquals(255, map.at(106.0, 117.0))
        assertEquals(255, map.at(119.0, 118.0))
    }
}

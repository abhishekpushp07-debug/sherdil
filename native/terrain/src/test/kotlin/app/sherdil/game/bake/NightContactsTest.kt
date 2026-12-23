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

package app.sherdil.game.night

import app.sherdil.firstnight.chowki7
import app.sherdil.rules.Vec2
import org.junit.Assert.*
import org.junit.Test

class ChaseCameraTest {
    @Test fun northEastSouthWestFrameTheSameBootsAndAxisOnBothScreens() {
        val world = chowki7().start(7L)
        world.soldier.pos = Vec2(73.0, 95.0)
        for ((width, height) in listOf(2400 to 1080, 2176 to 1812)) {
            val cam = ChaseCamera()
            cam.resize(width, height)
            assertEquals(if (width == 2400) 46.0 else 54.0, cam.fov, 0.0)
            for (heading in listOf(0.0, 90.0, 180.0, 270.0)) {
                cam.turn(heading - cam.yawDegrees, 0.0)
                cam.follow(world)
                val boots = cam.project(73.0, 4.0, 95.0)
                assertEquals(width / 2f, boots.x, .01f)
                assertTrue("boots ${boots.y / height}", boots.y / height in .72f.. .86f)
                val axis = cam.project(cam.eyeX + cam.forwardX * 10, cam.eyeY + cam.forwardY * 10,
                    cam.eyeZ + cam.forwardZ * 10)
                assertEquals(10.0, axis.depth, .0001)
                assertEquals(height / 2f, axis.y, .01f)
                assertTrue(cam.project(cam.eyeX - cam.forwardX, cam.eyeY, cam.eyeZ - cam.forwardZ).depth < 0)
            }
        }
    }

    @Test fun edgeAndRisingGroundKeepTheBootsWithinTheFrustum() {
        val world = chowki7().start(7L)
        val cam = ChaseCamera()
        cam.resize(960, 540)
        cam.turn(180.0 - cam.yawDegrees, 90.0)
        world.soldier.pos = Vec2(80.0,138.01)
        cam.follow(world)
        val boots = cam.project(80.0, snowHeight(138.01),138.01)
        assertTrue("uphill boots ${boots.y}", boots.y in 370f..510f)
        world.soldier.pos = Vec2(0.5,40.0)
        cam.turn(-90.0, 0.0)
        cam.follow(world)
        assertTrue("apron clearance", cam.eyeY > 5.0)
        assertTrue(cam.project(.5, 4.0,40.0).y in 370f..510f)
    }

    @Test fun hidingCoverTracksTheRocksOwnTreadAndRestoresAfterTheTurn() {
        val world = chowki7().start(7L)
        val cam = ChaseCamera()
        world.soldier.pos = Vec2(78.0,133.4)
        cam.turn(180.0 - cam.yawDegrees, 0.0)
        cam.follow(world)
        assertFalse(cam.showPiece(215L,world))
        cam.turn(180.0, 0.0)
        cam.follow(world)
        assertTrue(cam.showPiece(215L,world))
        assertFalse(cam.showPiece(9999L,world))
        world.soldier.pos = Vec2(54.0,96.0)
        cam.follow(world)
        assertFalse(cam.showPiece(-3L,world))
        assertTrue(cam.showPiece(-2L,world))
        assertFalse(cam.showPiece(237L,world))
    }
}

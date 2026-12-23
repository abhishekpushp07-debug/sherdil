package app.sherdil.game.night

import app.sherdil.firstnight.ARMOURY
import app.sherdil.firstnight.chowki7
import app.sherdil.game.expedition.framing
import app.sherdil.rules.Vec2
import org.junit.Assert.*
import org.junit.Test

class ChaseCameraTest {
    @Test fun missionLensTracksTheWindowThroughBothFoldBoundaries() {
        val world = chowki7().start(7L)
        val lens = ChaseCamera()
        lens.turn(90.0 - lens.yawDegrees, 0.0)
        lens.follow(world)
        val eye = listOf(lens.eyeX, lens.eyeY, lens.eyeZ)
        for ((width, degrees) in listOf(1350 to 54.0, 1351 to 46.0, 1300 to 54.0, 750 to 54.0, 749 to 58.0)) {
            lens.resize(width, 1000)
            assertEquals("Mission lens at ${width}x1000", degrees, lens.fov, 0.0)
            assertEquals(framing(width, 1000).degrees, lens.fov, 0.0)
            assertEquals(eye, listOf(lens.eyeX, lens.eyeY, lens.eyeZ))
            assertEquals(90.0, lens.yawDegrees, 0.0)
            val axis = lens.project(lens.eyeX + lens.forwardX, lens.eyeY + lens.forwardY,
                lens.eyeZ + lens.forwardZ)
            assertEquals(width / 2f, axis.x, .01f)
            assertEquals(500f, axis.y, .01f)
            val opening = ChaseCamera().apply { resize(width, 1000) }
            assertEquals(if (width > 1350) 335.0 else 328.0, opening.yawDegrees, 0.0)
        }
    }

    @Test fun openingSeparatesTheSummitFromHealthAndTheArmouryFromTheSoldier() {
        val world = chowki7().start(7L)
        val start = world.soldier.pos
        val camera = ChaseCamera()
        camera.resize(1280, 720)
        camera.follow(world)
        // The north divide's highest visible vertex, measured in the packed Pehli Raat mesh.
        val summit = camera.project(56.818, 158.350, -225.025)
        val hut = camera.project(ARMOURY.x, snowHeight(ARMOURY.y) + 1.7, ARMOURY.y)
        val boots = camera.project(start.x, snowHeight(start.y), start.y)
        val track = camera.project(80.5, snowHeight(131.0), 131.0)
        assertTrue("summit $summit", summit.depth > 0 && summit.y in 80f..140f && summit.x in 770f..1005f)
        assertTrue("armoury $hut", hut.x in 350f..boots.x - 70f && hut.y in 300f..455f)
        assertTrue("track $track", track.x in boots.x + 80f..1060f && track.y in 390f..545f)
        assertEquals(640f, boots.x, .01f)
        assertTrue("boots $boots", boots.y in 590f..650f)
    }

    @Test fun theOpeningDoesNotResetAimOnResizeOrChangeTheSquareView() {
        val world = chowki7().start(7L)
        val camera = ChaseCamera()
        camera.resize(864, 720)
        camera.follow(world)
        assertEquals(328.0, camera.yawDegrees, .00001)
        assertEquals(12.0 - 180 / 19.0, Math.toDegrees(kotlin.math.asin(camera.forwardY)), .00001)
        camera.turn(55.0, 0.0)
        camera.resize(1280, 720)
        camera.follow(world)
        assertEquals(23.0, camera.yawDegrees, .00001)
        camera.face(90.0, 138.0)
        camera.follow(world)
        assertEquals(640f, camera.project(90.0, snowHeight(138.0), 138.0).x, .01f)
        world.soldier.pos = Vec2(80.0, 132.0)
        camera.follow(world)
        assertEquals(12.0 - 180 / 19.0, Math.toDegrees(kotlin.math.asin(camera.forwardY)), .00001)
    }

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

    @Test fun enterUnderTheArmouryEavesWithoutLosingTheDoorFrameOrTheSoldier() {
        for (width in listOf(864, 1280)) {
            val world = NightSession().world
            val cam = ChaseCamera().apply {
                resize(width, 720)
                turn(180.0 - yawDegrees, 0.0)
            }
            var last = 0.0
            for (i in 0..89) {
                val z = 84.0 + .14 * i
                world.soldier.pos = Vec2(54.3, z)
                cam.follow(world)
                if (i > 0) assertTrue("Abrupt lens motion at $z", kotlin.math.abs(cam.eyeZ - last) < .51)
                last = cam.eyeZ
                val feet = cam.project(54.3, 4.0, z)
                assertTrue(feet.depth > 0 && feet.y in 350f..700f)
                if (z >= 91.5) assertTrue("Above lintel at $z", cam.eyeY < 6.25)
                assertTrue("Lost roof at $z", cam.showPiece(-3L, world))
            }
        }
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
        assertTrue(cam.showPiece(-3L,world))
        assertTrue(cam.showPiece(-2L,world))
        assertFalse(cam.showPiece(237L,world))
        cam.turn(0.0, -38.0)
        cam.follow(world)
        assertFalse("Keep the overhead cutaway for steep downward looks", cam.showPiece(-3L,world))
    }
}

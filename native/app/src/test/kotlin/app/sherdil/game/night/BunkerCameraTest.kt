package app.sherdil.game.night

import app.sherdil.firstnight.chowki7
import app.sherdil.rules.Vec2
import kotlin.math.hypot
import org.junit.Assert.*
import org.junit.Test

class BunkerCameraTest {
    @Test fun approachingFromAnySideKeepsTheSoldierInViewAndEasesTheLensIn() {
        val world = chowki7().start(7L)
        for (width in listOf(864, 1280)) for (heading in listOf(0.0, 91.0, 180.0, 265.0))
            for (tilt in listOf(-90.0, 0.0, 90.0)) {
                val cam = ChaseCamera()
                cam.resize(width, 720)
                cam.turn(heading - cam.yawDegrees, tilt)
                var last = Double.NaN
                for (i in 0..150) {
                    val z = 82.0 + i * .1
                    world.soldier.pos = Vec2(81.95, z)
                    cam.follow(world)
                    val radius = hypot(hypot(cam.eyeX - 81.95, cam.eyeZ - z), cam.eyeY - 4.9)
                    if (i == 0) assertEquals("Keep the open-yard lens", 10.773, radius, .02)
                    if (i > 0) assertEquals("No jump at z=$z", last, radius, .137)
                    if (z >= 93) {
                        assertTrue("Near enough to see the boards and supplies at z=$z", radius in 4.0..4.6)
                        val boots = cam.project(81.95, 4.0, z)
                        val head = cam.project(81.95, 5.86, z)
                        assertTrue("Foot $boots head $head", boots.y < 695 && head.y > 95 && boots.y - head.y > 147)
                    }
                    assertEquals(heading, cam.yawDegrees, .001)
                    last = radius
                }
            }
    }

    @Test fun insideLookingAtTheStoresKeepAllWallsForTheLocalCutaway() {
        val world = chowki7().start(7L)
        val cam = ChaseCamera()
        cam.resize(960, 540)
        cam.turn(180.0 - cam.yawDegrees, 0.0)
        world.soldier.pos = Vec2(84.0, 95.0)
        cam.follow(world)
        assertTrue("Keep the overhead slab when the ray is below the lintel", cam.showPiece(-2L, world))
        for (id in listOf(-1L, 230L, 231L, 232L, 233L)) assertTrue("Missing $id", cam.showPiece(id, world))
        cam.turn(0.0, -40.0)
        cam.follow(world)
        assertFalse("An elevated view must not hide the player", cam.showPiece(-2L, world))
        world.soldier.raised = 3.0
        cam.follow(world)
        assertTrue(cam.showPiece(-2L, world))
    }

    @Test fun theWestJambAndFarWallSurviveEveryFrameOfTheDoorwayPan() {
        val world = chowki7().start(7L)
        world.soldier.pos = Vec2(81.95, 94.86)
        val cam = ChaseCamera()
        cam.resize(1280, 720)
        for (heading in 155..206) {
            cam.turn(heading - cam.yawDegrees, 0.0)
            cam.follow(world)
            // Even when a jamb covers one shoulder, the shader needs the rest of
            // that same wall. Silently dropping a whole building would pass a
            // simple visibility test for the soldier but would flash on return.
            for (id in 230L..233L)
                assertTrue("Lost wall $id at $heading", cam.showPiece(id, world))
        }
    }
}

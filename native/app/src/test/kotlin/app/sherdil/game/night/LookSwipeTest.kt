package app.sherdil.game.night

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.min

class LookSwipeTest {
    private class Viewport(val width: Int, height: Int) {
        val game = NightSession()
        val scale = min(width, height) / 720f
        val buttons = FieldControls(width / scale, height / scale)
        val camera = ChaseCamera().apply {
            resize(width, height)
            turn(180.0 - yawDegrees, 0.0)
            follow(game.world)
        }
        fun press(x: Float = width * .55f, y: Float = 250f * scale): FieldTouch {
            val start = requireNotNull(buttons.controlAt(x / scale, y / scale, game))
            return FieldTouch(start, x / scale, y / scale, null, scale)
        }
        fun FieldTouch.moveBy(pixels: Float) = buttons.look(this, x + pixels / scale, y, camera)
        fun FieldTouch.liftAt(pixels: Float) = buttons.release(this, x + pixels / scale, y, game, camera)
    }

    @Test fun aCompleteSwipeBetweenFramesStillTurnsFiftyDegrees() {
        for ((w, h) in listOf(568 to 320, 1280 to 720, 2176 to 1812)) with(Viewport(w, h)) {
            val touch = press()
            assertEquals(Control.LOOK, touch.control)
            assertFalse(touch.liftAt(200f))
            assertEquals("width $w", 230.0, camera.yawDegrees, .0001)
        }
    }

    @Test fun theLastSampleAddsOnlyTheUnseenDistanceIncludingAcrossCentre() {
        for (steps in listOf(1, 2, 6, 20)) with(Viewport(1280, 720)) {
            val touch = press()
            for (step in 1 until steps) touch.moveBy(-200f * step / steps)
            assertFalse(touch.liftAt(-200f))
            assertEquals("samples $steps", 130.0, camera.yawDegrees, .0001)
        }
    }

    @Test fun aRepeatedReleasePositionNeverCountsTheLastDeltaTwice() {
        for ((w, h) in listOf(568 to 320, 1280 to 720, 2176 to 1812)) with(Viewport(w, h)) {
            val touch = press()
            touch.moveBy(200f)
            val revision = camera.revision
            assertEquals("width $w", 230.0, camera.yawDegrees, .0001)
            assertFalse(touch.liftAt(200f))
            assertEquals(revision, camera.revision)
        }
    }

    @Test fun ninePixelsStillTapWhileElevenStartTheFullDragOnSmallAndLargeScreens() {
        for ((w, h) in listOf(568 to 320, 1280 to 720, 2176 to 1812)) with(Viewport(w, h)) {
            val tap = press()
            val before = camera.revision
            tap.moveBy(9f)
            assertTrue("width $w", tap.liftAt(9f))
            assertEquals(before, camera.revision)
            val drag = press()
            drag.moveBy(11f)
            assertFalse(drag.liftAt(11f))
            assertEquals(182.75, camera.yawDegrees, .0001)
        }
    }

    @Test fun buttonsAndTheHeldStickKeepTheirPointersAcrossTheCentre() = with(Viewport(1280, 720)) {
        val before = camera.revision
        val left = press(560f)
        val reload = press(buttons.reload.x, buttons.reload.y)
        assertEquals(Control.MOVE, left.control)
        assertEquals(Control.RELOAD, reload.control)
        for (touch in listOf(left, reload)) {
            touch.moveBy(100f)
            touch.liftAt(200f)
        }
        assertEquals(before, camera.revision)
    }

    @Test fun anExactTenPixelGestureTurnsOnTheSameSampleAtEveryScale() {
        for ((w, h) in listOf(568 to 320, 1280 to 720, 2176 to 1812)) with(Viewport(w, h)) {
            val touch = press()
            assertFalse("width $w", touch.liftAt(10f))
            assertEquals("width $w", 182.5, camera.yawDegrees, .0001)
        }
    }

    @Test fun theLeftHalfCannotStartATurnEvenNearCentre() {
        for ((w, h) in listOf(568 to 320, 1280 to 720, 2176 to 1812)) with(Viewport(w, h)) {
            val left = press(w / 2f - 1f)
            left.moveBy(100f)
            left.liftAt(200f)
            assertEquals("width $w", 180.0, camera.yawDegrees, .0001)
            val right = press(w / 2f + 1f)
            right.moveBy(100f)
            right.liftAt(200f)
            assertEquals("width $w", 230.0, camera.yawDegrees, .0001)
        }
    }
}

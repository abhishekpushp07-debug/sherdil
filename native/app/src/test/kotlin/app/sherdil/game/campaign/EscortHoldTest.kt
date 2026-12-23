package app.sherdil.game.campaign

import org.junit.Assert.*
import org.junit.Test

class EscortHoldTest {
    private val sizes = listOf(ChapterLayout(960f, 540f), ChapterLayout(800f, 800f))

    @Test fun escortHoldKeepsItsFingerWithoutDisruptingTheOtherControls() {
        for (layout in sizes) {
            val controls = ChapterControls(layout)
            controls.allowEscort(true)
            controls.down(10, layout.stickX, layout.stickY, true)
            controls.move(10, layout.stickX, layout.stickY - 32f * layout.unit)
            controls.down(20, layout.lowX, layout.buttonsY, true)
            controls.down(30, layout.actionX, layout.buttonsY, true)
            controls.down(40, layout.escortX, layout.escortY, true)
            controls.move(40, layout.stickX, layout.stickY)

            val held = controls.input()
            assertTrue(held.escort && held.act && held.low)
            assertTrue(held.north > .9)
            assertTrue(controls.input().escort)
            assertNull(controls.up(40, layout.stickX, layout.stickY))
            val released = controls.input()
            assertFalse(released.escort)
            assertTrue(released.act && released.low && released.north > .9)
            controls.down(40, layout.escortX, layout.escortY, true)
            controls.cancel()
            assertEquals(Orders(), controls.input())
        }
    }

    @Test fun hiddenEscortAreaStillAcceptsGroundTapsAndDisablingReleasesAHold() {
        for (layout in sizes) {
            val controls = ChapterControls(layout)
            val x = layout.escortX
            val y = layout.escortY
            controls.down(1, x, y, true)
            assertEquals(ChapterTap(x, y), controls.up(1, x, y))
            assertFalse(controls.input().escort)

            controls.allowEscort(true)
            controls.down(1, x, y, true)
            assertTrue(controls.input().escort)
            controls.allowEscort(false)
            controls.allowEscort(true)
            assertFalse(controls.input().escort)
            assertNull(controls.up(1, x, y))

            controls.down(2, x, y, true)
            assertTrue(controls.input().escort)
            assertNull(controls.up(2, x, y))
            assertEquals(Orders(), controls.input())
        }
    }
}

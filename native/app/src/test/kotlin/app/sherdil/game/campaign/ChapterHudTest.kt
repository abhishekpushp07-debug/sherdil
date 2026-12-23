package app.sherdil.game.campaign

import org.junit.Assert.*
import org.junit.Test

class ChapterHudTest {
    private val sizes = listOf(ChapterLayout(640f, 320f), ChapterLayout(640f, 640f))

    @Test fun `three fingers can steer crouch and act without exchanging roles`() {
        for (layout in sizes) {
            val controls = ChapterControls(layout)
            controls.down(41, layout.stickX, layout.stickY, true)
            controls.down(17, layout.lowX, layout.buttonsY, true)
            controls.down(83, layout.actionX, layout.buttonsY, true)
            controls.move(41, layout.stickX + 24f * layout.unit, layout.stickY - 24f * layout.unit)
            controls.move(17, layout.stickX, layout.stickY)
            val held = controls.input()
            assertTrue(held.east > .6 && held.north > .6)
            assertTrue(held.low && held.act)
            assertTrue(controls.input().act)

            assertNull(controls.up(83, layout.width / 2f, layout.height / 2f))
            assertTrue(controls.input().low)
            assertFalse(controls.input().act)
            controls.up(17, layout.lowX, layout.buttonsY)
            controls.up(41, layout.stickX, layout.stickY)
            assertEquals(Orders(), controls.input())
        }
    }

    @Test fun `a quick act survives once and cancel clears an unsampled chord`() {
        for (layout in sizes) {
            val controls = ChapterControls(layout)
            controls.down(7, layout.lowX, layout.buttonsY, true)
            controls.down(12, layout.actionX, layout.buttonsY, true)
            controls.up(12, layout.actionX, layout.buttonsY)
            controls.up(7, layout.lowX, layout.buttonsY)
            assertEquals(Orders(act = true, low = true), controls.input())
            assertEquals(Orders(), controls.input())

            controls.down(12, layout.actionX, layout.buttonsY, true)
            controls.up(12, layout.actionX, layout.buttonsY)
            controls.aim(4.0, 17.0)
            controls.cancel()
            assertEquals(Orders(), controls.input())
        }
    }

    @Test fun `only a short tap on the scene can leave an aim point`() {
        for (layout in sizes) {
            val controls = ChapterControls(layout)
            val px = layout.width / 2f
            val py = layout.height / 2f

            controls.down(7, layout.actionX, layout.buttonsY, false)
            assertNull(controls.up(7, layout.actionX, layout.buttonsY))
            controls.down(7, px, 28f * layout.unit, true)
            assertNull(controls.up(7, px, py))
            controls.down(7, px, py, true)
            controls.move(7, px + 20f * layout.unit, py)
            assertNull(controls.up(7, px, py))
            assertEquals(Orders(), controls.input())

            controls.down(7, px, py, true)
            assertEquals(ChapterTap(px, py), controls.up(7, px, py))
            controls.aim(8.0, 24.0)
            controls.down(8, layout.actionX, layout.buttonsY, true)
            assertEquals(Orders(act = true, aimX = 8.0, aimY = 24.0), controls.input())
        }
    }
}

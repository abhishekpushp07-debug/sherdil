package app.sherdil.game.campaign

import org.junit.Assert.*
import org.junit.Test

class ChapterAimTest {
    @Test fun aFordMarkCannotSurviveAClosedAimWindow() {
        for ((width, height) in listOf(960f to 540f, 800f to 800f)) {
            val layout = ChapterLayout(width, height)
            val controls = ChapterControls(layout)
            val x = width / 2
            val y = height / 2

            controls.allowAim(false)
            controls.down(1, x, y, hasAction = true)
            controls.aim(16.0, 41.0)
            controls.allowAim(true)
            assertNull(controls.up(1, x, y))
            assertNull(controls.aimMark)

            controls.down(2, x, y, hasAction = true)
            assertEquals(ChapterTap(x, y), controls.up(2, x, y))
            controls.aim(-1.0, 68.0)
            assertEquals(GroundAim(-1.0, 68.0), controls.aimMark)
            assertEquals(Orders(aimX = -1.0, aimY = 68.0), controls.input())

            controls.down(3, x, y, hasAction = true)
            controls.down(4, layout.actionX, layout.buttonsY, hasAction = true)
            controls.allowAim(false)
            assertNull(controls.aimMark)
            assertEquals(Orders(act = true), controls.input())
            controls.allowAim(true)
            assertNull(controls.up(3, x, y))
            assertEquals(Orders(act = true), controls.input())
        }
    }

    @Test fun onlyBaazAcceptsAGroundMarkAtChapterStart() {
        assertTrue(Baaz().acceptsGroundAim())
        assertFalse(Rasad().acceptsGroundAim())
        assertFalse(Gaon().acceptsGroundAim())
    }
}

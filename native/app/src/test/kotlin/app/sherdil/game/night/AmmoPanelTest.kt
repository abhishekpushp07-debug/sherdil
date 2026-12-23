package app.sherdil.game.night

import org.junit.Assert.assertTrue
import org.junit.Test

class AmmoPanelTest {
    @Test fun ammoAndSwitchLeaveBootsStickAndCoverClear() {
        for (width in listOf(720f, 810f, 865f, 960f, 1066f, 1149f, 1150f, 1280f, 1600f, 1728f)) {
            val panel = ammoPanel(width, 720f)
            val leftStick = if (width < 930f) 106f else 143f
            assertTrue("stick $width", panel.left >= leftStick + 84f)
            assertTrue("cover $width", panel.left + 256f < width - 266f)
            assertTrue("boots $width", panel.top >= 720f * .862f || panel.left + 256f < width / 2 - 55f)
            assertTrue("switch $width", panel.swapX + 155f < width / 2 - 55f || panel.swapY + 70f <= 210f)
            assertTrue("safe bottom $width", panel.top + 82f <= 710f)
        }
    }
}

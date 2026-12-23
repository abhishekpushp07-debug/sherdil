package app.sherdil.game.expedition

import org.junit.Assert.assertEquals
import org.junit.Test

class CameraFramingTest {
    @Test fun lensFollowsTheWindowNotThePhysicalDevice() {
        assertEquals(46.0, framing(2400, 1080).degrees, 0.0)
        assertEquals(54.0, framing(2176, 1812).degrees, 0.0)
        assertEquals(58.0, framing(1080, 2400).degrees, 0.0)
        assertEquals(54.0, framing(1350, 1000).degrees, 0.0)
        assertEquals(2176.0 / 1812, framing(2176, 1812).aspect, 0.0)
    }
}

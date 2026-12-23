package app.sherdil.game.night

import org.junit.Assert.*
import org.junit.Test

class HeaderTextTest {
    @Test fun theMissionClockAndCompassAllReadAtTheSmallScreenMinimum() = with(HeaderText) {
        assertTrue(progressSize >= 24f)
        assertTrue(clockSize >= 24f)
        assertTrue(compassSize >= 24f)
        assertTrue(clockY - FieldLabel.above > 82f + 7f) // descender in "planting"
        assertTrue(clockY + FieldLabel.below < 124f) // first warning lane
    }

    @Test fun northwestClearsTheMissionAtTheNarrowestCompassWidth() = with(HeaderText) {
        // Just before a 22.5 degree yaw, NW sits 4.5 ticks left of centre.
        // Measured Roboto Medium advances, rounded up to the next unit.
        val nw = compassX(compassFrom, -3, 22.4999) - 39f * compassSize / 24f / 2
        assertTrue("Old heading should collide", progressX + 254f > nw)
        val widthAt24 = mapOf("CHOWKI 7    /    05   OF   05" to 290f, "CHOWKI 7  ·  05 / 05" to 219f)
        val right = progressX + widthAt24.getValue(progress("05")) * progressSize / 24f
        assertTrue("Mission ends at $right and NW starts at $nw", right + 8f < nw)
        assertTrue(right < 720f / 2 - 24f)
        for (phase in listOf("01", "02", "03", "04", "05")) {
            assertEquals("CHOWKI 7  ·  $phase / 05", progress(phase))
        }
    }
}

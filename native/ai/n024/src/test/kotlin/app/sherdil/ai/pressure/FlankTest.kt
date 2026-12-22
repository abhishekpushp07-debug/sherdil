package app.sherdil.ai.pressure

import app.sherdil.rules.Vec2
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal fun degrees(angle: Double) = angle * PI / 180

class FlankTest {
    @Test
    fun `Flank · front arc and roles`() {
        val at = Vec2(40.0, 30.0)
        val east = degrees(90.0)
        assertTrue(inFrontArc(at, east, Vec2(50.0, 30.0)), "East is ahead")
        assertFalse(inFrontArc(at, east, Vec2(30.0, 30.0)), "West is behind")
        assertFalse(inFrontArc(at, east, Vec2(40.0, 20.0)), "North is beside")

        // The last three arcs cross a place where headings start again.
        for (facing in listOf(east, 0.0, degrees(350.0), degrees(179.0), degrees(-179.0))) {
            fun ahead(off: Double) = inFrontArc(at, facing, at + forward(facing + degrees(off)) * 10.0)
            for (off in listOf(0.0, 20.0, 59.0, -59.0)) assertTrue(ahead(off), "$off degrees off $facing")
            for (off in listOf(61.0, -61.0, 180.0)) assertFalse(ahead(off), "$off degrees off $facing")
            assertTrue(inFrontArc(at, facing, at), "Nobody stands behind a man in his own place")
        }
    }
}

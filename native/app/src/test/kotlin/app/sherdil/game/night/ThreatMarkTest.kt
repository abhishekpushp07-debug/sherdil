package app.sherdil.game.night

import app.sherdil.rules.Vec2
import org.junit.Assert.*
import org.junit.Test

class ThreatMarkTest {
    @Test fun aWarningPassesFromEdgeToRingOnceThenDropsAtFourteenLogicalPixels() {
        assertEquals(ThreatMark.NONE, threatMark(false, false) { error("calm") })
        assertEquals(ThreatMark.NONE, threatMark(true, false) { error("calm") })
        assertEquals(ThreatMark.EDGE, threatMark(false, true) { error("offscreen") })
        assertEquals(ThreatMark.RING, threatMark(true, true) { 13f })
        assertEquals(ThreatMark.NONE, threatMark(true, true) { 14f })
    }

    @Test fun aCloserGuardLosesTheRingAtTheSameDistanceOnHigherDensityScreens() {
        val world = NightSession().world
        val guard = world.foes.first()
        world.soldier.pos = Vec2(20.0, 209.0)
        for (width in listOf(864, 1280)) {
            val camera = ChaseCamera()
            camera.turn(-camera.yawDegrees, 0.0)
            for (scale in 1..3) {
                camera.resize(width * scale, 720 * scale)
                camera.follow(world)
                guard.pos = Vec2(20.0, 9.0)
                val far = camera.figureHeight(guard, scale.toFloat())
                guard.pos = Vec2(20.0, 179.0)
                val near = camera.figureHeight(guard, scale.toFloat())
                assertTrue("far $far", far in 4f..10f)
                assertTrue("near $near", near in 30f..48f)
            }
        }
    }
}

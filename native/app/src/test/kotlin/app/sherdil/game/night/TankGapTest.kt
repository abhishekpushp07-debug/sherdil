package app.sherdil.game.night

import app.sherdil.firstnight.ChowkiId
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.slide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TankGapTest {
    @Test fun theSliverBetweenTheTankAndTheCrateStopsAForwardPushButAllowsRetreat() {
        val world = NightSession().world
        val tank = world.cover.single { it.id == ChowkiId.TANK }.shape as Shape.Circle
        val crate = world.cover.single { it.id == ChowkiId.CACHE }.shape as Shape.Box
        val centre = Vec2(tank.x, tank.y)
        val gap = distance(centre, Vec2(crate.x, crate.y)) - tank.r
        assertTrue("The gap is open but narrower than a body", gap > .0 && gap < 2 * BODY_RADIUS)

        // Try the apparent shortcut north along the west side of the crate.
        // Probe the live collision grid without moving the soldier or the loot.
        val start = Vec2(crate.x - BODY_RADIUS - .03, crate.y + crate.h + .7)
        var at = start
        repeat(18) {
            at = slide(world, at, Vec2(.0, -.14)).end
            assertTrue("Entered the tank", distance(at, centre) >= tank.r + BODY_RADIUS - .00001)
            assertTrue("Entered the crate", at.x <= crate.x - BODY_RADIUS + .00001)
        }
        assertTrue("Reach the narrow gap before stopping", at.y in crate.y..(crate.y + .4))
        val blocked = slide(world, at, Vec2(.0, -.14))
        assertTrue(blocked.bumped)
        assertEquals(at, blocked.end)
        val retreat = slide(world, at, Vec2(.0, start.y - at.y))
        assertFalse("The turn must be reversible", retreat.bumped)
        assertEquals(start.y, retreat.end.y, .00001)
    }
}

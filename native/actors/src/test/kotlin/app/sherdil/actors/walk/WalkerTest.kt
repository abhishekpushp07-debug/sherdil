package app.sherdil.actors.walk

import app.sherdil.rules.GameClock
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Rules
import app.sherdil.rules.Steps
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class WalkerTest {
    private val still = Build().let { build ->
        Walker(0, build).also { it.observe(field()) }.sample(1.0)
    }

    @Test fun `redrawing a paused game twice gives the same bones and leaves the world alone`() {
        val world = field()
        val walker = Walker(0)
        walker.observe(world)
        repeat(20) {
            Rules.BASE.step(world, stick(Gait.WALK))
            walker.observe(world)
        }
        val print = world.fingerprint()
        val first = walker.sample(0.4)
        walker.observe(world)
        assertEquals(first, walker.sample(0.4))
        assertEquals(print, world.fingerprint())
        assertNotEquals(first, walker.sample(0.9), "The figure must move between ticks")
        assertEquals(world.soldier.pos.x, walker.sample(1.0)[Joint.PELVIS].x, 0.12)
        assertTrue(first[Joint.CROWN].y in 1.6..1.8, "He stands upright at ${first[Joint.CROWN]}")
        assertTrue(first.loaded.isNotEmpty())
    }

    @Test fun `a world restored at the same tick puts him at the restored place`() {
        val world = field()
        val walker = Walker(0)
        walker.observe(world)
        Rules.BASE.step(world, Input())
        walker.observe(world)
        world.soldier.pos = Vec2(70.0, 30.0)
        walker.observe(world)
        for (fraction in listOf(0.0, 0.5, 1.0)) {
            val figure = walker.sample(fraction)
            assertEquals(70.0, figure[Joint.PELVIS].x, 0.01)
            assertEquals(2 * 3, figure.loaded.size, "Both boots stand flat")
        }
    }

    @Test fun `bones keep their length at every moment`() {
        for (gait in Gait.entries) assertTrue(film(field(), 60) { stick(gait) }.measure.boneError(still).value < 0.01, "$gait")
    }
}

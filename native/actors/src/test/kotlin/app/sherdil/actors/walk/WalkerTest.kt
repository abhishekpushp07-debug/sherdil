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
    private val still = figure(Walker(0).also { it.observe(field()) }.sample(1.0))

    @Test fun `redrawing a paused game twice gives the same bones and leaves the world alone`() {
        val world = field()
        val walker = Walker(0)
        walker.observe(world)
        repeat(20) {
            Rules.BASE.step(world, stick(Gait.WALK))
            walker.observe(world)
        }
        val print = world.fingerprint()
        val first = figure(walker.sample(0.4))
        walker.observe(world)
        assertEquals(first, figure(walker.sample(0.4)))
        assertEquals(print, world.fingerprint())
        assertNotEquals(first, figure(walker.sample(0.9)), "The figure must move between ticks")
        assertEquals(world.soldier.pos.x, figure(walker.sample(1.0))[Joint.PELVIS].x, 0.12)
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
            val figure = figure(walker.sample(fraction))
            assertEquals(70.0, figure[Joint.PELVIS].x, 0.01)
            assertEquals(2 * 3, figure.loaded.size, "Both boots stand flat")
        }
    }

    @Test fun `bones keep their length at every moment`() {
        for (gait in Gait.entries) assertTrue(film(field(), 60) { stick(gait) }.measure.boneError(still).value < 0.01, "$gait")
    }

    @Test fun `the same walk gives the same share of a stride at every display rate`() {
        val phases = listOf(24, 60, 144).map { rate ->
            val clock = GameClock(Rules.BASE, field())
            val walker = Walker(0)
            walker.observe(clock.world)
            for (frame in 0 until 2 * rate) {
                clock.advance(2_000_000_000L * (frame + 1) / rate / 2 - 2_000_000_000L * frame / rate / 2, stick(Gait.WALK), walker::observe)
                walker.sample(clock.fraction)
            }
            walker.phase to clock.world.soldier.pos.x - 20.0
        }
        assertEquals(1, phases.toSet().size, "$phases")
        val (phase, metres) = phases[0]
        assertEquals(Player.WALK, metres / 2, 0.01)
        assertEquals(metres / Steps.length(Stance.STAND, Gait.WALK), phase, 1e-9)
    }

    @Test fun `a longer way in the same time is more of a stride`() {
        val walk = film(field(), 30) { stick(Gait.WALK) }.phases.last()
        val run = film(field(), 30) { stick(Gait.RUN) }.phases.last()
        assertEquals(Player.RUN / 1.2 / (Player.WALK / 0.75), run / walk, 1e-9)
        assertEquals(0.0, film(field(), 30) { Input() }.phases.last())
    }
}

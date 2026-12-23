package app.sherdil.game.expedition

import app.sherdil.firstnight.ARMOURY
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.NightEvent
import app.sherdil.firstnight.Step
import app.sherdil.firstnight.chowki7
import app.sherdil.game.night.NightSession
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.lit
import app.sherdil.rules.Vec2
import app.sherdil.rules.visionRange
import org.junit.Assert.*
import org.junit.Test

class FlarePoolTest {
    private val writes = mutableListOf<List<Float>>()
    private val pool = FlarePool { x, z, inverse, intensity -> writes += listOf(x, z, inverse, intensity) }
    private val dark = listOf(0f, 0f, 0f, 0f)

    @Test fun activeTicksSynchroniseTheScoutListAndSightRangeWithTheRenderedPool() {
        val mission = chowki7()
        val atPost = mission.copy(scenario = mission.scenario.copy(soldier = ARMOURY))
        val game = NightSession(Attempt(atPost, Rules.BASE, 7L))
        if (game.autoFire) game.toggleAutoFire()
        val world = game.world
        val prep = mission.steps.filterIsInstance<Step.Plant>().single().seconds * TICKS_PER_SECOND
        val saddle = Vec2(3.0, 118.0)
        val outside = Vec2(90.5, 108.0)
        game.frame(0L)
        var burns = 0
        for (i in 1..prep + 603) {
            assertEquals(1, game.frame(i * 33_333_334L))
            val view = game.view
            pool.update(game)
            val lit = world.lit(saddle)
            assertEquals("light at $i", lit, writes.last()[3] > 0f)
            assertEquals(lit, ChowkiId.SCOUT in view.shown)
            assertEquals(if (lit) 340.0 else 170.0, visionRange(world, world.soldier, saddle), .001)
            assertEquals(170.0, visionRange(world, world.soldier, outside), .001)
            if (lit) burns++
        }
        assertEquals(600, burns)
    }

    @Test fun guardEnteringDuringFadeMatchesTheGroundUntilDarkAndOnRetry() {
        val start = Attempt(chowki7(), Rules.BASE, 7L).view()
        val defend = chowki7().steps.filterIsInstance<Step.Defend>().single()
        val burn = start.copy(step = defend, flareTicks = 6)
        val actor = mutableListOf<List<Float>>()
        pool.update(burn)
        pool.attach { x, z, scale, light -> actor += listOf(x, z, scale, light) }
        assertEquals(listOf(writes.last()), actor)
        repeat(30) { pool.update(burn) }
        assertEquals(1, actor.size)
        pool.update(burn.copy(flareTicks = 1))
        pool.update(start)
        pool.update(burn.copy(flareTicks = 600))
        assertEquals(writes.drop(1), actor)
        assertEquals(dark, actor[2])
        assertEquals(1f, actor.last().last())
    }

    @Test fun realDefenceClockLightsTheSaddleUntilTheFenceFalls() {
        // Isolate the mission clock from enemy tactics. Start on the Reach target
        // and let the full preparation timer expire without planting a charge.
        val mission = chowki7()
        val atPost = mission.copy(scenario = mission.scenario.copy(soldier = ARMOURY))
        val game = Attempt(atPost, Rules.BASE, 7L)
        val world = game.world
        val defend = mission.steps.filterIsInstance<Step.Defend>().single()
        val saddle = defend.probes.single { probe -> probe.men.any { it.id == ChowkiId.SCOUT } }.wait
        val rest = Input(holdFire = true)
        fun tick() {
            game.step(rest)
            val view = game.view()
            pool.update(view)
            pool.update(view) // Second draw of the same tick.
        }
        tick()
        val prepare = game.view().step as Step.Plant
        repeat(prepare.seconds * TICKS_PER_SECOND - 1) { tick() }
        assertEquals(listOf(dark), writes)
        assertFalse(world.lit(saddle))
        tick()
        assertTrue(NightEvent.FlareUp in world.events)
        val burn = game.view()
        assertEquals(20 * TICKS_PER_SECOND, burn.flareTicks)
        assertEquals(listOf(35f, 108f, 1f / 55, 1f), writes.last())
        for (remaining in burn.flareTicks downTo 1) {
            assertTrue(world.lit(saddle))
            assertTrue(world.cover.any { it.id == defend.fence })
            assertEquals(minOf(1f, remaining / 15f), writes.last().last(), 1e-6f)
            tick()
        }
        assertFalse(world.lit(saddle))
        assertTrue(world.cover.none { it.id == defend.fence })
        assertEquals(dark, writes.last())
        assertEquals(17, writes.size) // Initial dark, full, fourteen fading levels, dark again.
    }

    @Test fun skippedTicksNewCentresAndRetryNeedNoLocalClock() {
        val game = Attempt(chowki7(), Rules.BASE, 7L)
        val start = game.view()
        val defend = chowki7().steps.filterIsInstance<Step.Defend>().single()
        val lit = start.copy(step = defend, flareTicks = 50)
        pool.update(lit)
        pool.update(lit.copy(step = defend.copy(flare = Shape.Circle(26.0, 80.0, 16.0))))
        assertEquals(listOf(26f, 80f, 1f / 16, 1f), writes.last())
        pool.update(lit.copy(flareTicks = 3))
        assertEquals(.2f, writes.last().last(), 1e-6f)
        pool.update(start)
        pool.update(start.copy(flareTicks = 100))
        assertEquals(dark, writes.last())
        assertEquals(5, writes.size)
    }
}

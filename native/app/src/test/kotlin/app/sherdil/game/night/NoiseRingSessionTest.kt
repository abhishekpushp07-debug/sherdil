package app.sherdil.game.night

import app.sherdil.firstnight.STAIR_FOOT
import app.sherdil.rules.Event
import app.sherdil.rules.Status
import app.sherdil.rules.Surface
import org.junit.Assert.*
import org.junit.Test

class NoiseRingSessionTest {
    @Test fun aStepOnTheSixthTreadSurvivesCatchUpAndPauseButNotRetry() {
        val game = NightSession()
        val man = game.world.soldier
        man.pos = STAIR_FOOT
        val tick = 33_333_334L
        game.frame(0L)
        game.move(-.85, 0.0, 0.0)
        repeat(29) { game.frame((it + 1) * tick) }
        val steps = mutableListOf<Event.Step>()
        game.afterTick = { world ->
            world.events.filterIsInstance<Event.Step>().filterTo(steps) { it.who == man.id }
        }
        assertEquals(4, game.frame(33 * tick))
        val step = steps.single()
        assertEquals(Surface.WOOD, step.surface)
        assertEquals(1.5, step.raised, 1e-6)
        assertFalse(game.world.events.any { it is Event.Step && it.who == man.id })
        val ring = game.noise
        assertEquals(step.at, ring.centre)
        assertEquals(step.raised, ring.raised, 1e-6)
        assertEquals(step.radius, ring.radius, 1e-6)
        assertEquals(.9f, ring.opacity, 1e-6f)
        game.pause()
        assertEquals(0, game.frame(90_000_000_000L))
        assertEquals(.9f, ring.opacity, 1e-6f)
        game.world.status = Status.LOST
        game.retry()
        assertNull(game.noise.centre)
    }
}

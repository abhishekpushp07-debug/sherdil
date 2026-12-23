package app.sherdil.game.night

import app.sherdil.ai.pressure.Suppressed
import app.sherdil.ai.pressure.suppression
import app.sherdil.ai.pressure.withPressure
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class FieldVignetteTest {
    private fun world() = World(7L, Size(100.0, 100.0), Soldier(1L, Vec2(50.0, 55.0), 100.0), 2L)

    @Test fun criticalHealthStartsStrictlyBelowThirtyAndClearsOnHealing() {
        assertEquals(0, healthEdgeAlpha(30.0, 0L, false))
        assertEquals(0, healthEdgeAlpha(100.0, 17L, false))
        assertEquals(0, healthEdgeAlpha(0.0, 24L, false))
        assertTrue(healthEdgeAlpha(29.9, 0L, true) > 20)
        assertTrue(healthEdgeAlpha(3.0, 0L, true) > healthEdgeAlpha(15.0, 0L, true))
        assertEquals(0, healthEdgeAlpha(Double.NaN, 0L, true))
    }

    @Test fun reduceMotionKeepsTheSameVisibleEdgeAtEveryPhase() {
        val resting = (0L..95).map { healthEdgeAlpha(12.0, it, true) }.distinct()
        assertTrue(resting.single() > 20)
        val animated = (0L..95).map { healthEdgeAlpha(12.0, it, false) }
        assertTrue(animated.max() - animated.min() >= 12)
        assertEquals(animated[0], animated[48])
        assertTrue(animated.min() > 20)
    }

    @Test fun realNearRoundDarkensThenClearsWithoutWritingTheWorld() {
        val live = world()
        val soldier = live.soldier
        val gunnerId = live.addFoe(FoeKind.MACHINEGUN, Vec2(50.0, 49.0))
        val gunner = checkNotNull(live.foe(gunnerId))
        val landing = Vec2(50.6, 57.0)
        Rules.EMPTY.withPressure().with(Stage.FIRE) {
            it.events += Event.Shot(gunner.id, Weapon.LMG, gunner.pos, soldier.pos, soldier.id)
            it.events += Event.Impact(landing, null)
        }.step(live, Input())
        assertTrue(live.events.any { it is Suppressed })
        assertEquals(.4, suppression(live, soldier.id), 1e-7)
        val initial = suppressionEdgeAlpha(live)
        assertTrue(initial >= 40)
        repeat(TICKS_PER_SECOND) { Rules.EMPTY.step(live, Input()) }
        val digest = live.fingerprint()
        val fading = suppressionEdgeAlpha(live)
        assertTrue(fading in 1 until initial)
        assertEquals(digest, live.fingerprint())
        repeat(TICKS_PER_SECOND) { Rules.EMPTY.step(live, Input()) }
        assertEquals(0, suppressionEdgeAlpha(live))
        assertEquals(0, suppressionEdgeAlpha(world()))
    }

    @Test fun theNormalNightSessionInstallsItsOwnPressureState() {
        val game = NightSession()
        game.frame(0L)
        assertEquals(1, game.frame(33_333_334L))
        assertTrue(game.world.parts[app.sherdil.ai.pressure.PressureCodec.name] is app.sherdil.ai.pressure.Pressure)
        assertEquals(0, suppressionEdgeAlpha(game.world))
    }

    @Test fun readingAnUnstartedOrPressureFreeWorldDoesNotCreatePressure() {
        val live = world()
        Rules.EMPTY.step(live, Input())
        val before = live.fingerprint()
        assertEquals(0, suppressionEdgeAlpha(live))
        assertTrue(live.parts.isEmpty())
        assertEquals(before, live.fingerprint())
    }
}

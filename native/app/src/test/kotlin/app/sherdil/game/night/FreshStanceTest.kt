package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class FreshStanceTest {
    private val tick = 33_333_334L

    @Test fun aNewFocusedPressMayFinishBeforeTheNextFrameWithoutRevivingStaleInput() {
        for (duration in listOf(349L, 350L, 351L)) {
            val game = NightSession(Attempt(chowki7(), Rules.BASE, 7L))
            game.frame(0)
            game.move(1.0, 0.0, 0.0)
            game.toggleAutoFire()
            game.reload()
            game.pressStance(1, 10)
            game.pause()
            game.pause() // Focus loss followed by a layout change.
            val before = game.world.fingerprint()
            game.pressStance(4, 1000, windowFocused = true)
            game.releaseStance(1, 1040, true) // The interrupted pointer cannot claim this press.
            game.releaseStance(4, 1000 + duration, true)
            val baseline = 1_400_000_000L
            assertEquals(0, game.frame(baseline))
            assertEquals(before, game.world.fingerprint())
            assertEquals(1, game.frame(baseline + tick))
            val expected = if (duration < 350) Stance.CROUCH else Stance.PRONE
            assertEquals("duration $duration", Input(holdFire = true, stance = expected), game.world.controls)
            game.frame(baseline + 2 * tick)
            assertEquals(Input(holdFire = true), game.world.controls)
        }
    }

    @Test fun aBackgroundFrameDoesNotGrantAnUnfocusedPress() {
        val game = NightSession()
        game.frame(0)
        game.pause()
        game.frame(tick)
        game.pressStance(3, 40, windowFocused = false)
        game.releaseStance(3, 60, true)
        game.frame(2 * tick)
        assertNull(game.world.controls.stance)
    }
}

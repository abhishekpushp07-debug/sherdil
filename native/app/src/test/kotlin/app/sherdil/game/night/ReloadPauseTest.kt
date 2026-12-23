package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class ReloadPauseTest {
    @Test fun pauseDropsAnUnsentReloadAndNeverRestartsOneAlreadyUnderway() {
        val tick = 33_333_334L
        for (accepted in listOf(false, true)) {
            val game = NightSession(Attempt(chowki7(), Rules.BASE, 7L))
            val man = game.world.soldier
            val gun = requireNotNull(man.gun)
            gun.rounds = 7
            val calibre = requireNotNull(gun.weapon.calibre)
            val total = gun.rounds + man.ammo[calibre]
            var presses = 0
            var starts = 0
            var completions = 0
            game.afterTick = { world ->
                if (world.controls.reload) presses++
                starts += world.events.count { it is Event.ReloadStarted }
                completions += world.events.count { it is Event.ReloadDone }
                assertTrue(world.controls.holdFire)
            }
            game.frame(0L)
            game.toggleAutoFire()
            game.reload()
            if (accepted) {
                game.frame(tick)
                assertTrue(man.action is Action.Reload)
                game.reload() // A second press races the blur.
            }
            val inProgress = man.action
            game.pause()
            val resume = 60_000_000_000L
            assertEquals(0, game.frame(resume))
            assertEquals(inProgress, man.action)
            for (i in 1..reloadTicks(gun.weapon) + 2) {
                assertEquals(1, game.frame(resume + i * tick))
                assertFalse(game.world.controls.reload)
            }
            assertEquals(if (accepted) 1 else 0, presses)
            assertEquals(presses, starts)
            assertEquals(starts, completions)
            assertEquals(total, gun.rounds + man.ammo[calibre])
            assertEquals(accepted, gun.rounds > 7)
            assertNull(man.action)
        }
    }
}

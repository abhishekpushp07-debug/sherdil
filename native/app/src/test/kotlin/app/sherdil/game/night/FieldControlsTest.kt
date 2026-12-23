package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class FieldControlsTest {
    private val widths = listOf(720f, 864f, 929f, 930f, 1149f, 1150f, 1280f, 1600f)

    // Close to the rock and rifle. Both the cover action and a pickup are live.
    private val game = run {
        val post = chowki7()
        val mission = post.copy(scenario = post.scenario.copy(soldier = Vec2(102.6, 104.4)))
        NightSession(Attempt(mission, Rules.BASE, 7L)).apply {
            world.soldier[Slot.SIDE] = Gun(500L, Weapon.PISTOL)
        }
    }

    @Test fun allLiveCentresAndTheSpaceBetweenThemRouteOnPhoneAndFold() {
        assertTrue(game.canCover)
        assertNotNull(game.fieldPrompt())
        for (w in widths) with(FieldControls(w, 720f)) {
            for ((area, control) in listOf(sprint to Control.SPRINT, crouch to Control.STANCE,
                shelter to Control.COVER, reload to Control.RELOAD, use to Control.USE,
                fire to Control.FIRE, swap to Control.SWAP)) {
                assertEquals("width $w", control, controlAt(area.x, area.y, game))
            }
            for ((x, y) in listOf((use.right + reload.left) / 2 to use.y,
                (shelter.right + crouch.left) / 2 to crouch.y,
                reload.x to (reload.bottom + crouch.top) / 2, stickX to stickY, w / 2 to 360f)) {
                assertNull(buttonAt(x, y, game))
                assertEquals(if (x < .46f * w) Control.MOVE else Control.LOOK, controlAt(x, y, game))
            }
        }
    }

    @Test fun emptyCornersLetTheStickOrCameraStartWithoutTriggeringAnAction() {
        for (w in widths) with(FieldControls(w, 720f)) {
            for (area in listOf(sprint, reload, crouch, shelter)) {
                for (dx in listOf(-48f, 48f)) for (dy in listOf(-48f, 48f)) {
                    val x = area.x + dx
                    val y = area.y + dy
                    assertNull("at $x, $y on $w", buttonAt(x, y, game))
                    assertEquals(if (area == sprint) Control.MOVE else Control.LOOK, controlAt(x, y, game))
                }
            }
        }
    }

    @Test fun evenAt320PixelsHighKeep48PixelRoundActionsAndTheirOldOuterReach() {
        val scale = 320f / 720f
        for (w in widths) with(FieldControls(w, 720f)) {
            for ((area, control) in listOf(sprint to Control.SPRINT, reload to Control.RELOAD,
                crouch to Control.STANCE, shelter to Control.COVER)) {
                val half = 24f / scale
                for (sign in listOf(-1f, 1f)) {
                    assertEquals(control, buttonAt(area.x, area.y + sign * half, game))
                    assertEquals(control, buttonAt(area.x + sign * (area.right - area.x - .1f), area.y, game))
                    assertEquals(control, buttonAt(area.x + sign * 37f, area.y + sign * 37f, game))
                }
            }
            assertEquals(Control.RELOAD, buttonAt(reload.x + 43f, reload.y - 43f, game))
        }
    }

    @Test fun unavailableButtonsLeaveTheFieldFreeAndOnlyLossEnablesRetry() {
        val start = NightSession()
        for (w in widths) with(FieldControls(w, 720f)) {
            start.world.status = Status.PLAYING
            for (area in listOf(shelter, use, swap)) assertNull(buttonAt(area.x, area.y, start))
            start.world.status = Status.LOST
            assertNull(controlAt(fire.x, fire.y, start))
            assertEquals(Control.RETRY, controlAt(retry.x, retry.y, start))
            start.world.status = Status.WON
            assertNull(controlAt(retry.x, retry.y, start))
        }
    }
}

package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import kotlin.math.pow
import org.junit.Assert.*
import org.junit.Test

class StanceCueTest {
    private val game = NightSession(Attempt(chowki7(), Rules.BASE, 7L)).apply { frame(0) }
    private val world = game.world
    private var time = 0L
    private fun tick(n: Int = 1) = repeat(n) {
        time += 33_333_334L
        assertEquals(1, game.frame(time))
    }

    @Test fun theStatusRemainsStandingWhileTheButtonAlreadyOffersToStandBackUp() {
        assertEquals(StanceIcon.STANDING, world.stanceIcon)
        assertEquals("Crouch", game.stanceAction.title)
        assertFalse(game.stanceAction.rises)
        game.toggleCrouch()
        assertEquals("Stand", game.stanceAction.title)
        tick()
        assertEquals(Stance.CROUCH, world.soldier.change?.to)
        assertEquals(StanceIcon.STANDING, world.stanceIcon)
        val offered = game.stanceAction
        assertEquals("Stand", offered.title)
        game.toggleCrouch()
        tick()
        assertEquals(offered.target, world.controls.stance)
        assertNull(world.soldier.change)
        assertEquals(StanceIcon.STANDING, world.stanceIcon)
    }

    @Test fun standingUpFromTheKneeShowsAnUprightActionAndAKneelingStatus() {
        game.toggleCrouch()
        tick(CROUCH_TICKS)
        val before = world.fingerprint()
        assertEquals(StanceIcon.CROUCHED, world.stanceIcon)
        assertEquals("Stand", game.stanceAction.title)
        assertTrue(game.stanceAction.rises)
        assertEquals(StanceIcon.STANDING, game.stanceAction.symbol)
        assertEquals(before, world.fingerprint())
        game.toggleCrouch()
        tick()
        assertEquals("Crouch", game.stanceAction.title)
        assertEquals(StanceIcon.CROUCHED, world.stanceIcon)
        tick(CROUCH_TICKS - 1)
        assertEquals(StanceIcon.STANDING, world.stanceIcon)
    }

    @Test fun proneChangesTheDirectionOfTheCrouchActionWithoutChangingTheCaption() {
        game.pressStance(3, 0)
        tick(11)
        assertEquals(Stance.PRONE, world.soldier.change?.to)
        assertEquals(StanceIcon.STANDING, world.stanceIcon)
        assertTrue(game.stanceAction.rises)
        tick(PRONE_TICKS - 1)
        game.releaseStance(3, 999, true)
        assertEquals(StanceIcon.PRONE, world.stanceIcon)
        assertEquals("Crouch", game.stanceAction.title)
        assertEquals(StanceIcon.CROUCHED, game.stanceAction.symbol)
        assertTrue(game.stanceAction.rises)
        game.toggleCrouch()
        tick(PRONE_TICKS)
        assertEquals(StanceIcon.CROUCHED, world.stanceIcon)
    }

    @Test fun theStatusBadgeIsLegibleOnBrightSnowInsideTheExistingHeaderSlot() = with(StatusHeader) {
        // Worst case at the feet, where the existing top gradient is almost transparent.
        fun contrast(backing: Int): Double {
            val washAlpha = 205.0 / 255.0 * (1 - (iconTop + iconSize) / 159.0)
            val panelAlpha = backing.ushr(24) / 255.0
            fun channel(rgb: Int, shift: Int) = (rgb.ushr(shift) and 255) / 255.0
            fun linear(s: Double) = if (s <= .04045) s / 12.92 else ((s + .055) / 1.055).pow(2.4)
            fun light(sample: (Int) -> Double) =
                .2126 * linear(sample(16)) + .7152 * linear(sample(8)) + .0722 * linear(sample(0))
            val foreground = light { channel(FieldLabel.text, it) }
            val snow = light {
                val behind = 1 - washAlpha + channel(0x07121b, it) * washAlpha
                behind * (1 - panelAlpha) + channel(backing, it) * panelAlpha
            }
            return (foreground + .05) / (snow + .05)
        }
        assertTrue(contrast(0) < 4.5)
        assertTrue(contrast(iconBacking) >= 4.5)
        assertTrue(iconLeft - iconPad > numberX + 52f)
        assertTrue(iconLeft + iconSize + iconPad < captionRight - 104f)
        assertTrue(iconTop + iconSize + iconPad < HealthBar().top)
        assertTrue(iconTop - iconPad > 0f)
    }
}

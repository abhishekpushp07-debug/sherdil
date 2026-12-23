package app.sherdil.game.night

import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class StanceIconTest {
    @Test fun theSilhouetteAndCaptionFollowTheSameSixResolvedStates() {
        val world = NightSession().world
        val man = world.soldier
        fun expect(icon: StanceIcon) {
            val before = world.fingerprint()
            assertEquals(icon, world.stanceIcon)
            assertEquals(icon.title, world.stanceIcon.title)
            assertEquals(before, world.fingerprint())
        }
        expect(StanceIcon.STANDING)
        man.stance = Stance.CROUCH
        expect(StanceIcon.CROUCHED)
        man.stance = Stance.PRONE
        expect(StanceIcon.PRONE)
        man.action = Action.Roll(0.0, 4)
        expect(StanceIcon.ROLLING)
        man.action = null
        man.stance = Stance.CROUCH
        man.shelter = Shelter(201L, 0.0, Guard.DUCKED)
        expect(StanceIcon.DUCKED)
        man.stance = Stance.STAND
        man.shelter = Shelter(201L, 0.0, Guard.PEEKING)
        expect(StanceIcon.PEEKING)
        man.shelter = null
        expect(StanceIcon.STANDING)
    }

    @Test fun theHeaderFitsAboveHealthOnTheNarrowestFoldAndPhone() = with(StatusHeader) {
        assertTrue(iconSize >= 41f)
        assertTrue(captionSize >= 24f)
        assertTrue(iconTop > 0f && iconTop + iconSize < 62f)
        // Roboto Medium at 30 and 24, rounded up for full HP and the widest stance.
        val numberWidth = 52f
        val wordWidth = 104f
        for (width in listOf(720f, 864f, 979f, 980f, 1280f, 1440f)) {
            val left = width - 235f
            val crossLeft = left + crossCentre - crossRadius - 3f
            val armour = ArmourPanel(ArmourPiece.VEST).apply { place(width) }
            assertTrue(armour.left + armour.width < crossLeft)
            assertTrue(crossLeft > width / 2 + 24f)
            if (width >= 980f) assertTrue(crossLeft > width / 2 + 4.5f * 43f + 24f)
            assertTrue(crossCentre + crossRadius + 3f < numberX)
            assertTrue(numberX + numberWidth < iconLeft)
            assertTrue(iconLeft + iconSize < captionRight - wordWidth)
            assertTrue(left + captionRight <= width - 14f)
        }
    }
}

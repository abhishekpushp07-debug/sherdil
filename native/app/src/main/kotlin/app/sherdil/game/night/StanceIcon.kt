package app.sherdil.game.night

import app.sherdil.rules.Action
import app.sherdil.rules.Guard
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.guard

internal enum class StanceIcon(val title: String) {
    STANDING("Standing"), CROUCHED("Crouched"), PRONE("Prone"),
    ROLLING("Rolling"), DUCKED("In cover"), PEEKING("Peeking"),
}

internal val Soldier.stanceIcon: StanceIcon
    get() = when (guard) {
        Guard.DUCKED -> StanceIcon.DUCKED
        Guard.PEEKING -> StanceIcon.PEEKING
        Guard.OPEN -> if (action is Action.Roll) StanceIcon.ROLLING else when (stance) {
            Stance.STAND -> StanceIcon.STANDING
            Stance.CROUCH -> StanceIcon.CROUCHED
            Stance.PRONE -> StanceIcon.PRONE
        }
    }

internal val Soldier.fieldPosture: String get() = stanceIcon.title

/** Offsets relative to the start of the health bar, in logical HUD units. */
internal object StatusHeader {
    const val crossCentre = 3f
    const val crossRadius = 8f
    const val numberX = 17f
    const val iconLeft = 72f
    const val iconTop = 16f
    const val iconSize = 41f
    const val captionRight = 220f
    const val captionSize = 24f
}

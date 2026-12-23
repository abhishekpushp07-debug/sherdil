package app.sherdil.game.night

import app.sherdil.rules.Action
import app.sherdil.rules.Guard
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.guard

internal enum class CoverCue { READY, DUCKED, HOLDING }

/** Pressure is only a request. Wait for the actual duck before promising a peek. */
internal fun NightSession.coverCue(pressed: Boolean): CoverCue? = when {
    !canCover -> null
    world.soldier.guard != Guard.DUCKED -> CoverCue.READY
    pressed -> CoverCue.HOLDING
    else -> CoverCue.DUCKED
}

internal fun hitCover(dx: Float, dy: Float, radius: Float): Boolean =
    dx * dx + dy * dy <= radius * radius

internal val Soldier.fieldPosture: String
    get() = when (guard) {
        Guard.DUCKED -> "In cover"
        Guard.PEEKING -> "Peeking"
        Guard.OPEN -> if (action is Action.Roll) "Rolling" else when (stance) {
            Stance.STAND -> "Standing"
            Stance.CROUCH -> "Crouched"
            Stance.PRONE -> "Prone"
        }
    }

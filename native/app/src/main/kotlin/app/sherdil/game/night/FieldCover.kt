package app.sherdil.game.night

import app.sherdil.rules.Guard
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

package app.sherdil.game.night

import app.sherdil.rules.Guard
import app.sherdil.rules.Shelter
import app.sherdil.rules.World

internal enum class CoverCue { READY, DUCKED, HOLDING }

/** The mission can remove the fence after the rules have resolved the soldier's shelter. */
internal val World.liveShelter: Shelter?
    get() = soldier.shelter?.takeIf { held -> cover.any { it.id == held.cover } }

/** Pressure is only a request. Wait for the actual duck before promising a peek. */
internal fun NightSession.coverCue(pressed: Boolean): CoverCue? = when {
    !canCover -> null
    world.liveShelter?.guard != Guard.DUCKED -> CoverCue.READY
    pressed -> CoverCue.HOLDING
    else -> CoverCue.DUCKED
}

internal fun hitCover(dx: Float, dy: Float, radius: Float): Boolean =
    dx * dx + dy * dy <= radius * radius

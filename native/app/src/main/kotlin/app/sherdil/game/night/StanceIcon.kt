package app.sherdil.game.night

import app.sherdil.rules.Action
import app.sherdil.rules.Guard
import app.sherdil.rules.Stance
import app.sherdil.rules.World

internal enum class StanceIcon(val title: String) {
    STANDING("Standing"), CROUCHED("Crouched"), PRONE("Prone"),
    ROLLING("Rolling"), DUCKED("In cover"), PEEKING("Peeking"),
}

internal val World.stanceIcon: StanceIcon
    get() = when (liveShelter?.guard ?: Guard.OPEN) {
        Guard.DUCKED -> StanceIcon.DUCKED
        Guard.PEEKING -> StanceIcon.PEEKING
        Guard.OPEN -> if (soldier.action is Action.Roll) StanceIcon.ROLLING else when (soldier.stance) {
            Stance.STAND -> StanceIcon.STANDING
            Stance.CROUCH -> StanceIcon.CROUCHED
            Stance.PRONE -> StanceIcon.PRONE
        }
    }

internal enum class StanceAction(val title: String, val target: Stance, val rises: Boolean) {
    LOWER("Crouch", Stance.CROUCH, false),
    STAND("Stand", Stance.STAND, true),
    RISE("Crouch", Stance.CROUCH, true);

    val symbol get() = if (target == Stance.STAND) StanceIcon.STANDING else StanceIcon.CROUCHED

    companion object {
        const val symbolLeft = -30f
        const val symbolTop = -25f
        const val arrowX = 22f
        const val arrowTop = -17f
        const val arrowBottom = 8f
        const val wing = 7f
        const val stroke = 4f
    }
}

/** Offsets relative to the start of the health bar, in logical HUD units. */
internal object StatusHeader {
    const val crossCentre = 3f
    const val crossRadius = 8f
    const val numberX = 17f
    const val iconLeft = 72f
    const val iconTop = 16f
    const val iconSize = 41f
    const val iconPad = 2f
    val iconBacking = FieldLabel.backing
    const val captionRight = 220f
    const val captionSize = 24f
}

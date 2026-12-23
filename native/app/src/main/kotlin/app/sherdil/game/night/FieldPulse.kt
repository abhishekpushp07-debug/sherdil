package app.sherdil.game.night

import app.sherdil.rules.Event

/** Keep the most urgent feedback until a frame reaches the screen. */
internal object FieldPulse {
    const val NONE = 0
    const val TAP = 1
    const val BOOM = 2
    const val HURT = 3

    fun forEvent(event: Event, soldier: Long): Int = when (event) {
        is Event.Hit -> if (event.target == soldier && event.damage > 0.0) HURT else NONE
        is Event.Kill -> if (event.who == soldier && event.target != soldier) BOOM else NONE
        // Only the soldier's last round emits Dry, even when firing blind from cover.
        is Event.Dry -> TAP
        else -> NONE
    }
}

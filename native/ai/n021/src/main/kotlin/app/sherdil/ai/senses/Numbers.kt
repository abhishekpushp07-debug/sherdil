package app.sherdil.ai.senses

import app.sherdil.rules.Gait

/** Metres and seconds from docs/v2/SENSES.md: how long a foe needs to notice a man who stands still in the open. */
object Detect {
    /** Even face to face takes a moment, so nothing is instant. */
    const val TOUCHING_SECONDS = 0.2
    const val NEAR_METRES = 10.0
    const val NEAR_SECONDS = 0.4
    const val FAR_METRES = 30.0
    const val FAR_SECONDS = 1.2

    /** At the end of the foe's own range. */
    const val LIMIT_SECONDS = 3.0

    /** A man who lies still in grass is never noticed from farther away than this. */
    const val CONCEALED_METRES = 8.0
}

/** Movement catches the eye: it scales the time a foe needs. */
val Gait.notice get() = when (this) {
    Gait.STILL -> 1.0
    Gait.WALK -> 0.8
    Gait.RUN -> 0.5
    Gait.SPRINT -> 0.3
}

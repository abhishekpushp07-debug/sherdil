package app.sherdil.ai.senses

import app.sherdil.rules.DT
import app.sherdil.rules.Gait
import app.sherdil.rules.TICKS_PER_SECOND
import kotlin.math.PI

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

    /** Farther away than this, nobody notices him in less than the fastest time, however fast he runs. */
    const val CLOSE_METRES = 6.0
    const val FASTEST_SECONDS = 0.2

    /** A man who lies still in grass is never noticed from farther away than this. */
    const val CONCEALED_METRES = 8.0
}

/** He stays as sure as he was for 1.5 s after he last saw or heard something. Then his awareness fades by 15 each second. */
object Fade {
    const val DELAY_TICKS = TICKS_PER_SECOND * 3 / 2
    const val PER_TICK = 15 * DT
}

object Hearing {
    /** A sleeper hears only within this share of a noise's radius. */
    const val ASLEEP = 0.5

    /** A noise that carries at least this far is a shot or a blast, and it alarms a foe at once. */
    const val ALARM_METRES = 40.0

    /** A shot or a blast hides every weaker kind of sound that is at least this many times quieter at the same ear. */
    const val HIDES = 3.0

    /** Metres above the ground: feet, and the ears of a man on his feet. */
    const val NOISE_HEIGHT = 0.3
    const val EAR_HEIGHT = 1.6

    /** Through a wall he can tell only which square of the map a noise came from. Its sides are this many metres. */
    const val SQUARE = 6.0
}

object Feeling {
    /** A round that passes this close is felt. One that misses its man lands no farther from him than this. */
    const val NEAR = 2.0

    /** He tells only 24 directions apart. */
    const val STEP = PI / 12

    /** He looks for the shooter this many metres away, however far away he really is, and he may be this far off. */
    const val METRES = 30
    const val BLUR = 15.0
}

/** Movement catches the eye: it scales the time a foe needs. */
val Gait.notice get() = when (this) {
    Gait.STILL -> 1.0
    Gait.WALK -> 0.8
    Gait.RUN -> 0.5
    Gait.SPRINT -> 0.3
}

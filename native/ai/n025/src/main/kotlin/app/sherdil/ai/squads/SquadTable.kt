package app.sherdil.ai.squads

import app.sherdil.rules.TICKS_PER_SECOND

/** The numbers of squad talk, from docs/v2/SENSES.md and S015. Metres and ticks. */
object SquadTable {
    const val SHOUT_METRES = 25.0
    const val RADIO_TICKS = 2 * TICKS_PER_SECOND
    const val LEAST_APART = 4.0
    const val MOST_APART = 8.0
    const val CALL_TICKS = 8 * TICKS_PER_SECOND
    const val KNEEL_TICKS = 3 * TICKS_PER_SECOND
    const val ARRIVAL_LEAST_TICKS = 40 * TICKS_PER_SECOND
    const val ARRIVAL_MOST_TICKS = 60 * TICKS_PER_SECOND
}

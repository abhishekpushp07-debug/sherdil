package app.sherdil.ai.squads

import app.sherdil.rules.TICKS_PER_SECOND

/** The numbers of squad talk, from docs/v2/SENSES.md and S015. Metres and ticks. */
object SquadTable {
    const val SHOUT_METRES = 25.0
    const val RADIO_TICKS = 2 * TICKS_PER_SECOND
    const val LEAST_APART = 4.0
    const val MOST_APART = 8.0

    /** Whoever leads stays so far behind the average of the line, and with his squad. If the soldier is nearer than the last number he fights like the others. */
    const val COMMAND_BACK_METRES = 5.0
    const val COMMAND_MOST_APART = 20.0
    const val COMMAND_SIGHT_SPARE_METRES = 2.0
    const val COMMAND_FIGHTS_METRES = 15.0
    const val CALL_TICKS = 8 * TICKS_PER_SECOND
    const val KNEEL_TICKS = 3 * TICKS_PER_SECOND
    const val ARRIVAL_LEAST_TICKS = 40 * TICKS_PER_SECOND
    const val ARRIVAL_MOST_TICKS = 60 * TICKS_PER_SECOND

    /** A man on a long way repeats his orders to himself this often, just before a search would end. */
    const val REMIND_TICKS = 29 * TICKS_PER_SECOND
}

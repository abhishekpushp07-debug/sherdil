package app.sherdil.rules

/** Fixed simulation steps in one second of play. */
const val TICKS_PER_SECOND = 30

/** Seconds in one step. */
const val DT = 1.0 / TICKS_PER_SECOND

/** The soldier's authored numbers, from design2/player.json. Speeds are in metres per second. */
object Player {
    const val HP = 100.0
    const val WALK = 2.2
    const val RUN = 4.2
    const val SPRINT = 6.0
    const val CROUCH = 1.3
    const val PRONE = 0.6

    const val STAMINA = 100.0
    /** Stamina per second. */
    const val SPRINT_COST = 12.0
    /** Stamina per roll. */
    const val ROLL_COST = 35.0
    /** Stamina per second. */
    const val REFILL = 14.0

    const val ROLL_METRES = 3.5
    const val ROLL_SECONDS = 0.5
    /** The share of bullets that miss him while he rolls. */
    const val ROLL_DODGE = 0.7

    const val SWAP_FASTEST_SECONDS = 0.4
    const val SWAP_SLOWEST_SECONDS = 0.9
}

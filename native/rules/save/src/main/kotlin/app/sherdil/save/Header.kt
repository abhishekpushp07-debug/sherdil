package app.sherdil.save

import app.sherdil.rules.Difficulty

/** What a record says about itself. It is read before the payload. */
data class Header(
    /** The format the record was written in, which may be older than the one this game writes. */
    val format: Int,
    /** Grows whenever a rule changes how a saved run would play on. */
    val rules: Int,
    val scenario: String,
    /** Changes whenever anything in the authored scenario changes. */
    val content: Long,
    /** One try at the campaign. The host gives every new try its own number. */
    val attempt: Long,
    /** The campaign step the run has reached. */
    val step: Int,
    val difficulty: Difficulty,
    val seed: Long,
    /** Completed ticks. */
    val tick: Long,
)

package app.sherdil.save

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Digest
import app.sherdil.rules.Scenario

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

internal fun SaveWriter.header(header: Header) {
    int(header.rules)
    text(header.scenario)
    long(header.content)
    long(header.attempt)
    int(header.step)
    choice(header.difficulty)
    long(header.seed)
    long(header.tick)
}

/** The caller has read the rules revision already, because only that says whether the rest can be understood. */
internal fun SaveReader.header(format: Int, rules: Int) =
    Header(format, rules, text(), long(), long(), int(), choice(Difficulty.entries), long(), long()).also { finish("The header") }

/** Every fact in a scenario is part of its text, a field that somebody adds later too. */
internal val Scenario.content get() = Digest().also { it.add(toString()) }.value

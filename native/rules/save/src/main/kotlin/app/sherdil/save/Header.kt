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
    /** Changes whenever the part of the scenario that a record does not hold changes: the ground, the light, the air and the host's own content. */
    val map: Long,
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
    long(header.map)
    long(header.attempt)
    int(header.step)
    choice(header.difficulty)
    long(header.seed)
    long(header.tick)
}

/** The caller has read the rules revision already, because only that says whether the rest can be understood. */
internal fun SaveReader.header(format: Int, rules: Int) =
    Header(format, rules, text(), long(), long(), int(), choice(Difficulty.entries), long(), long()).also { finish("The header") }

/** The rest of a scenario is in the record itself, so an update may move a foe or a bandage without spoiling a save. */
internal val Scenario.map: Long get() {
    val bytes = with(SaveWriter()) {
        double(size.w)
        double(size.h)
        list(zones) {
            shape(it.shape)
            choice(it.surface)
            double(it.ground)
            optional(it.ceiling) { height -> double(height) }
        }
        list(lamps) { point(it) }
        choice(weather)
        done()
    }
    // A map without decks keeps the number it had before there were any, so saves from then still open.
    return Digest().also { digest ->
        for (byte in bytes) digest.add(byte.toInt())
        for (deck in decks) deck.digest(digest)
    }.value
}

/** With no content of the host's it is the number of the scenario alone. */
internal val Place.map: Long get() = if (content == 0L) scenario.map else Digest().also { it.add(scenario.map); it.add(content) }.value

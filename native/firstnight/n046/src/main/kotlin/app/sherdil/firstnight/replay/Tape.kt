package app.sherdil.firstnight.replay

import app.sherdil.firstnight.Mission
import app.sherdil.rules.Input
import app.sherdil.rules.InputLog
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.World

/** Everything a recording and the game that plays it must agree on, the most telling first. */
enum class Trait { SCENARIO, RULES, SEED, OPTIONS, START, ATTEMPT, BUILD }

/** The trait that differs, and both values. */
data class Mismatch(val trait: Trait, val recorded: Any?, val here: Any?)

/** One recorded night. The rules number is that of the saves: it grows whenever a rule changes how a run plays on. */
class Tape(val log: InputLog, val rules: Int, val attempt: Long, val build: String)

/** The night that the caller wants to see, in the game as it is now. */
class Wanted(val rules: Int, val seed: Long, val attempt: Long, val build: String, val options: Options = Options())

sealed interface Playback {
    /** Another build can play the same rules, so it is only reported. */
    data class Played(val world: World, val otherBuild: Mismatch?) : Playback
    data class Refused(val mismatch: Mismatch) : Playback

    /** No recorder writes such a log. The reason is for developers. */
    data class Malformed(val reason: String) : Playback
}

/** Plays the tape to its end, or says why not before the first tick. The rules come without the mission's own, as in an attempt. */
fun Mission.play(tape: Tape, wanted: Wanted, rules: Rules): Playback {
    tape.log.problem()?.let { return Playback.Malformed(it) }
    val differences = differences(tape, wanted)
    differences.find { it.trait != Trait.BUILD }?.let { return Playback.Refused(it) }
    return Playback.Played(replay(tape.log, rules), otherBuild = differences.firstOrNull())
}

private fun Mission.differences(tape: Tape, wanted: Wanted): List<Mismatch> = listOf(
    Mismatch(Trait.SCENARIO, tape.log.scenario, scenario.id),
    Mismatch(Trait.RULES, tape.rules, wanted.rules),
    Mismatch(Trait.SEED, tape.log.seed, wanted.seed),
    Mismatch(Trait.OPTIONS, tape.log.options, wanted.options),
    Mismatch(Trait.START, tape.log.start, startPrint(wanted)),
    Mismatch(Trait.ATTEMPT, tape.attempt, wanted.attempt),
    Mismatch(Trait.BUILD, tape.build, wanted.build),
).filter { it.recorded != it.here }

/** The fingerprint a log would keep of this mission's first world. */
private fun Mission.startPrint(wanted: Wanted): String? {
    val log = InputLog(scenario.id, wanted.seed, options = wanted.options)
    log.record(start(wanted.seed, wanted.options), Input())
    return log.start
}

/** One hour. The longest night takes a few minutes, and a longer log would only cost time. */
const val LONGEST_TICKS = 60L * 60 * TICKS_PER_SECOND

/** Why this log cannot come from a recorder, or null when it can. An id that nobody has is a legal press on nothing. */
internal fun InputLog.problem(): String? {
    if (end < 0) return "It ends at $end"
    if (end > LONGEST_TICKS) return "It is $end ticks long"
    if (end > 0 && start == null) return "It does not say from which start it was played"
    var last = -1L
    for ((tick, input) in entries) {
        if (tick <= last || tick >= end) return "The entry at tick $tick comes after $last in a log that ends at $end"
        last = tick
        if (!input.mx.isFinite() || !input.my.isFinite()) return "The stick at $tick is ${input.mx}, ${input.my}"
        listOfNotNull(input.take, input.tap).find { it < 0 }?.let { return "The id at $tick is $it" }
    }
    return null
}

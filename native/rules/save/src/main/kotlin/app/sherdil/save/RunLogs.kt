package app.sherdil.save

import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.World

/** What a run was played with. It holds nothing about the person or the phone, and no time of day. */
data class RunIdentity(
    val scenario: String,
    /** The same number as in the header of a save. */
    val map: Long,
    val rules: Int, val seed: Long, val options: Options, val attempt: Long,
    /** The name of the app's build, which the host gives. */
    val build: String,
) {
    /** Every part that differs, with both values. A different build alone stops nothing, so the caller decides about it. */
    fun differences(other: RunIdentity): List<Difference> = TODO("The run log")
}

data class Difference(val part: String, val here: String, val other: String)

/** The world as it was before the first tick in the log. */
sealed interface Start {
    val fingerprint: String

    /** Tick 0 of the scenario. */
    data class Beginning(override val fingerprint: String) : Start

    /** save is the whole file of a checkpoint. When the player went on from it, forgetFingers() was called before the first tick. */
    class Checkpoint(val save: ByteArray, val fingersForgotten: Boolean, override val fingerprint: String) : Start
}

/** The fingerprint of the world after this many ticks since the run began. */
data class Mark(val tick: Long, val fingerprint: String)

/** Everything that is needed to play a run again. */
class RunLog internal constructor(
    val identity: RunIdentity, val start: Start,
    /** An input holds from its tick until the next one in the list. Ticks count from the beginning of the run, also after a checkpoint. */
    val inputs: List<Pair<Long, Input>>,
    /** The first tick that is not in the log. */
    val end: Long,
    /** In rising order. There may be none. */
    val marks: List<Mark>,
)

/** Reasons are for developers. */
sealed interface LogReading {
    data class Opened(val log: RunLog) : LogReading
    data class TooNew(val reason: String) : LogReading
    data class Refused(val reason: String) : LogReading
}

sealed interface Played {
    /** The run was played to its end. wrong is the first mark at which the world was not as in the log. */
    data class Done(val world: World, val wrong: Mark?) : Played

    /** Nothing was played. */
    data class Refused(val reason: String, val differences: List<Difference> = emptyList()) : Played
}

/** Records runs, turns them into bytes and back, and plays them again. No function throws because of what is in a log. */
class RunLogs(private val records: Records, private val build: String) {
    /** The world is at tick 0 and no tick has been played. */
    fun begin(world: World, attempt: Long): Recorder = TODO("The run log")

    /** The world is the one that this save opened, before its first tick, and after forgetFingers() if the player goes on. */
    fun goOn(save: ByteArray, world: World, fingersForgotten: Boolean): Recorder = TODO("The run log")

    /** Throws only when the log is larger than Records.MAX_BYTES. */
    fun write(log: RunLog): ByteArray = TODO("The run log")

    /** Compare the size of a file with Records.MAX_BYTES before you read it into memory. */
    fun read(bytes: ByteArray): LogReading = TODO("The run log")

    /** What this game would write about the same run today. Compare it with the log's own identity. Null when it has no such scenario. */
    fun today(log: RunLog): RunIdentity? = TODO("The run log")

    /**
     * Plays the whole log. It refuses another start, another map or other rules, and a save that does not open.
     * A mission that prepares its own world, or scales the scenario, does the same in world. afterTick sees the world after every tick.
     */
    fun play(
        log: RunLog, rules: Rules, world: (Scenario, Long, Options) -> World = Scenario::world, afterTick: (World) -> Unit = {},
    ): Played = TODO("The run log")
}

/** The log of a run that is still being played. */
class Recorder internal constructor() {
    /** Call it just before the tick that uses the input. Give it what Fingers.input answered, and never the raw touch. */
    fun record(world: World, input: Input): Unit = TODO("The run log")

    /** Call it after a tick to remember what the world was like. It takes about as long as a fingerprint, so not on every tick. */
    fun mark(world: World): Unit = TODO("The run log")

    /** The run so far. Recording may go on afterwards. */
    fun log(): RunLog = TODO("The run log")
}

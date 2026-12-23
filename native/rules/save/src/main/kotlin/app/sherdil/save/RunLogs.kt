package app.sherdil.save

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.Status
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.rules.startFingerprint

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
    fun differences(other: RunIdentity): List<Difference> = listOf(
        Difference("scenario", scenario, other.scenario), Difference("map", "$map", "${other.map}"), Difference("rules", "$rules", "${other.rules}"),
        Difference("seed", "$seed", "${other.seed}"), Difference("options", "$options", "${other.options}"),
        Difference("attempt", "$attempt", "${other.attempt}"), Difference("build", build, other.build),
    ).filter { it.here != it.other }
}

data class Difference(val part: String, val here: String, val other: String)

/** The world as it was before the first tick in the log. */
sealed interface Start {
    val tick: Long
    val fingerprint: String

    /** Tick 0 of the scenario. */
    data class Beginning(override val fingerprint: String) : Start {
        override val tick get() = 0L
    }

    /** save is the whole file of a checkpoint. The world is as the save opened it, before forgetFingers(). */
    class Checkpoint(val save: ByteArray, override val tick: Long, override val fingerprint: String) : Start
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
    /** The ticks before which the player went on and the fingers were forgotten, in rising order. */
    val forgotten: List<Long>,
) {
    /** Throws when nobody could have played this. */
    internal fun requireSound() {
        val from = start.tick
        require(from >= 0 && end >= from) { "The log goes from tick $from to tick $end" }
        require(end - from <= RunLogs.MAX_TICKS) { "The log has ${end - from} ticks, and ${RunLogs.MAX_TICKS} are the most" }
        fun List<Long>.requireRising(what: String, last: Long) {
            require(all { it in from..last }) { "$what outside the ticks of the log" }
            require(zipWithNext().all { (one, next) -> one < next }) { "$what out of order" }
        }
        inputs.map { it.first }.requireRising("Inputs", end - 1)
        marks.map { it.tick }.requireRising("Marks", end)
        forgotten.requireRising("Forgotten fingers", end)
        for ((tick, input) in inputs) {
            require(input.mx.isFinite() && input.my.isFinite()) { "The stick is nowhere at tick $tick" }
            require(listOfNotNull(input.tap, input.take).all { it >= 0 }) { "A negative id was pressed at tick $tick" }
        }
    }
}

/** Reasons are for developers. */
sealed interface LogReading {
    data class Opened(val log: RunLog) : LogReading
    data class TooNew(val reason: String) : LogReading
    data class Refused(val reason: String) : LogReading
}

sealed interface Played {
    /** The run was played to its end. wrong is the first mark at which the world was not as in the log. The run may also end before log.end, and then world.tick is less. */
    data class Done(val world: World, val wrong: Mark?) : Played

    /** Nothing was played. */
    data class Refused(val reason: String, val differences: List<Difference> = emptyList()) : Played
}

/** Records runs, turns them into bytes and back, and plays them again. No function throws because of what is in a log. */
class RunLogs(private val records: Records, private val build: String) {
    /** The world is at tick 0 and no tick has been played. */
    fun begin(world: World, attempt: Long): Recorder {
        require(world.tick == 0L) { "The run has begun already, at tick ${world.tick}" }
        val scenario = requireNotNull(world.scenarioId) { "The world has no scenario" }
        val map = requireNotNull(records.place(scenario)) { "There is no scenario $scenario" }.map
        return Recorder(RunIdentity(scenario, map, records.rules, world.seed, world.options, attempt, build), Start.Beginning(world.startFingerprint()))
    }

    /** The world is as this save opened it. Only then call forgetFingers() on the recorder. A retry turns the tick back, so it begins a new log here too. */
    fun goOn(save: ByteArray, world: World): Recorder {
        val header = records.header(save)
        return Recorder(header.identity(world), Start.Checkpoint(save, world.tick, world.fingerprint()))
    }

    private fun Header.identity(world: World) = RunIdentity(scenario, map, records.rules, world.seed, world.options, attempt, build)

    /** Throws when the log is longer than MAX_TICKS or larger than Records.MAX_BYTES, so begin a new log at a checkpoint before that. */
    fun write(log: RunLog): ByteArray {
        log.requireSound()
        return seal(log)
    }

    internal fun seal(log: RunLog): ByteArray {
        val header = SaveWriter().apply {
            text(log.identity.scenario)
            long(log.identity.map)
            int(log.identity.rules)
            long(log.identity.seed)
            choice(log.identity.options.difficulty)
            flag(log.identity.options.autoReload)
            flag(log.identity.options.autoSidearm)
            long(log.identity.attempt)
            text(log.identity.build)
        }
        val payload = SaveWriter().apply {
            text(log.start.fingerprint)
            optional(log.start as? Start.Checkpoint) {
                long(it.tick)
                bytes(it.save)
            }
            list(log.inputs) { (tick, input) ->
                long(tick)
                input(input)
            }
            long(log.end)
            list(log.marks) {
                long(it.tick)
                text(it.fingerprint)
            }
            list(log.forgotten) { long(it) }
        }
        return Envelope(FORMAT, header.done(), payload.done()).seal(MAGIC)
    }

    /** Compare the size of a file with Records.MAX_BYTES before you read it into memory. */
    fun read(bytes: ByteArray): LogReading = try {
        val envelope = Envelope.open(MAGIC, bytes)
        require(envelope.format > 0) { "There never was a format ${envelope.format}" }
        if (envelope.format > FORMAT) LogReading.TooNew("Format ${envelope.format} is newer than $FORMAT")
        else LogReading.Opened(open(envelope).also { it.requireSound() })
    } catch (problem: Exception) {
        LogReading.Refused(problem.message ?: "The log ends too early")
    }

    private fun open(envelope: Envelope): RunLog {
        val identity = with(SaveReader(envelope.header)) {
            RunIdentity(
                text(), long(), int(), long(), Options(choice(Difficulty.entries), autoReload = flag(), autoSidearm = flag()), long(), text(),
            ).also { finish("The header") }
        }
        return with(SaveReader(envelope.payload)) {
            val fingerprint = text()
            val start = optional { long().let { tick -> Start.Checkpoint(bytes(), tick, fingerprint) } } ?: Start.Beginning(fingerprint)
            RunLog(
                identity, start, inputs = list { long() to input() }, end = long(), marks = list { Mark(long(), text()) }, forgotten = list { long() },
            ).also { finish("The log") }
        }
    }

    /** What this game would write about the same run today. Compare it with the log's own identity. Null when it has no such scenario. */
    fun today(log: RunLog): RunIdentity? =
        records.place(log.identity.scenario)?.let { log.identity.copy(map = it.map, rules = records.rules, build = build) }

    /**
     * Plays the whole log. It refuses another start, another map or other rules, and a save that does not open.
     * A mission that prepares its own world, or scales the scenario, does the same in world. afterTick sees the world after every tick.
     */
    fun play(
        log: RunLog, rules: Rules, world: (Scenario, Long, Options) -> World = Scenario::world, afterTick: (World) -> Unit = {},
    ): Played {
        val start = try {
            log.requireSound()
            val today = requireNotNull(today(log)) { "There is no scenario ${log.identity.scenario}" }
            refuse("This is another game", today, log)?.let { return it }
            open(log, world)
        } catch (problem: Exception) {
            return Played.Refused(problem.message ?: "$problem")
        }
        return when (start) {
            is Played.Done -> run(log, rules, start.world, afterTick)
            is Played.Refused -> start
        }
    }

    /** Another build may well play the same, so it stops nothing. */
    private fun refuse(reason: String, here: RunIdentity, log: RunLog): Played.Refused? =
        here.copy(build = log.identity.build).differences(log.identity).ifEmpty { null }?.let { Played.Refused(reason, it) }

    /** The world before the first tick. */
    private fun open(log: RunLog, build: (Scenario, Long, Options) -> World): Played {
        val identity = log.identity
        val (world, here, fingerprint) = when (val start = log.start) {
            is Start.Beginning -> {
                val scenario = records.place(identity.scenario)!!.scenario
                val world = build(scenario, identity.seed, identity.options)
                Triple(world, identity.copy(scenario = world.scenarioId.orEmpty(), seed = world.seed, options = world.options), world.startFingerprint())
            }
            is Start.Checkpoint -> when (val reading = records.read(start.save)) {
                is Reading.Opened -> Triple(reading.world, reading.header.identity(reading.world), reading.world.fingerprint())
                else -> return Played.Refused("The checkpoint does not open: $reading")
            }
        }
        refuse("The log starts in another run", here, log)?.let { return it }
        if (world.tick != log.start.tick || fingerprint != log.start.fingerprint) return Played.Refused("The log began in another start of ${identity.scenario}")
        return Played.Done(world, wrong = null)
    }

    private fun run(log: RunLog, rules: Rules, world: World, afterTick: (World) -> Unit): Played.Done {
        val inputs = log.inputs.toMap()
        val marks = log.marks.associateBy { it.tick }
        val forgotten = log.forgotten.toSet()
        var input = Input()
        var wrong: Mark? = null
        for (tick in log.start.tick..log.end) {
            // The same order as in Recorder.
            marks[tick]?.let { if (wrong == null && it.fingerprint != world.fingerprint()) wrong = it }
            if (tick in forgotten) world.forgetFingers()
            if (tick == log.end || world.status != Status.PLAYING) break
            input = inputs[tick] ?: input
            rules.step(world, input)
            afterTick(world)
        }
        return Played.Done(world, wrong ?: log.marks.find { it.tick > world.tick })
    }

    companion object {
        /** An hour of play. A log with more ticks than this after its start is refused, because playing it would take too long. */
        const val MAX_TICKS = 108_000L

        /** "SHRL" */
        private const val MAGIC = 0x5348524C
        private const val FORMAT = 1
    }
}

/** The log of a run that is still being played. */
class Recorder internal constructor(private val identity: RunIdentity, private val start: Start) {
    private val inputs = ArrayList<Pair<Long, Input>>()
    private val marks = ArrayList<Mark>()
    private val forgotten = ArrayList<Long>()
    private var end = start.tick

    /** Forgets the fingers when the player goes on, and remembers it. Call this one and not the world's own, or the log plays differently. */
    fun forgetFingers(world: World): Fingers {
        requireNext(world)
        if (forgotten.lastOrNull() != end) forgotten += end
        return world.forgetFingers()
    }

    /** Call it just before the tick that uses the input. Give it what Fingers.input answered, and never the raw touch. */
    fun record(world: World, input: Input) {
        if (world.status != Status.PLAYING) return
        requireNext(world)
        if (inputs.lastOrNull()?.second != input) inputs += end to input
        end++
    }

    /** Remembers what the world is like between two ticks. The first one at a tick counts, and none after forgetFingers at the same tick. It takes about as long as a fingerprint. */
    fun mark(world: World) {
        requireNext(world)
        if (marks.lastOrNull()?.tick != end && forgotten.lastOrNull() != end) marks += Mark(end, world.fingerprint())
    }

    /** The run so far. Recording may go on afterwards. */
    fun log(): RunLog = RunLog(identity, start, inputs.toList(), end, marks.toList(), forgotten.toList())

    private fun requireNext(world: World) = require(world.tick == end) { "The log is at tick $end, but the world is at ${world.tick}" }
}

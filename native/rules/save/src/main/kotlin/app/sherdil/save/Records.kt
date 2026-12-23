package app.sherdil.save

import app.sherdil.rules.Part
import app.sherdil.rules.Scenario
import app.sherdil.rules.Size
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.ZoneTerrain

/**
 * What a world never changes, so a record only names it. content is a number for everything else that the host's mission is made
 * of. When it changes, older saves and logs of the mission are refused. With 0 there is nothing else.
 */
class Place(val scenario: Scenario, val terrain: Terrain = ZoneTerrain(scenario.zones), val content: Long = 0)

/** Saves and restores the state another module keeps in World.parts. */
interface PartCodec<P : Part> {
    /** The part's name in World.parts. */
    val name: String

    /** Raise it when the layout of this part changes. The format of the whole save stays as it is. */
    val version: Int
    fun write(part: P, to: SaveWriter)

    /** The version is the one that wrote this part, which may be older than today's and is never newer. */
    fun read(from: SaveReader, version: Int): P
}

/** Reasons are for developers, not for the player. */
sealed interface Reading {
    /** sitting is null when the save has none. */
    data class Opened(val header: Header, val world: World, val sitting: Part? = null) : Reading

    /** The disk spoiled the bytes, or they never were a record. Nothing else counts as damage. */
    data class Damaged(val reason: String) : Reading

    /** A whole record from a newer game. It must be left as it is. */
    data class TooNew(val reason: String) : Reading

    /** A whole record of a mission that has been changed since: its ground, light or air, or the host's own content. */
    data class MapChanged(val header: Header) : Reading

    /** A whole record that this game cannot open or could not play on. The fault is in the game and not in the file. */
    data class Unsupported(val reason: String) : Reading

    /** The host could not find the place just now. It says nothing about the record, and trying again may help. */
    data class CouldNotLook(val reason: String) : Reading
}

/**
 * Turns worlds into bytes and back. The rules revision is this game's own, and the host finds a place by its scenario id.
 * A record may also hold the sitting: what the player did in this attempt that is not in the world, such as how often he tried again.
 * It is a part like the others and has a codec of its own, but it is not in the world and so not in its fingerprint.
 */
class Records(
    internal val rules: Int,
    internal val place: (String) -> Place?,
    codecs: List<PartCodec<*>> = emptyList(),
    private val sittings: PartCodec<*>? = null,
) {
    private val codecs = codecs.associateBy { it.name }

    init {
        require(codecs.size == this.codecs.size) { "Two codecs have the same name: ${codecs.map { it.name }}" }
    }

    /** Call it on the play thread between two ticks. */
    fun capture(world: World, attempt: Long, step: Int, sitting: Part? = null): Captured {
        fun refuse(reason: String) = Captured.Refused(reason)
        val place = try {
            world.scenarioId?.let(place)
        } catch (problem: Exception) {
            return refuse("Scenario ${world.scenarioId} could not be looked up: $problem")
        } ?: return refuse("Scenario ${world.scenarioId} is unknown")
        val scenario = place.scenario
        if (world.size != scenario.size || world.zones != scenario.zones || world.lamps != scenario.lamps || world.weather != scenario.weather || world.decks != scenario.decks) {
            return refuse("The map differs from scenario ${scenario.id}")
        }
        if (!sameGround(world.terrain, place.terrain, world.size)) return refuse("The ground differs from scenario ${scenario.id}")
        if (sitting != null && sittings == null) return refuse("The sitting has no codec")
        world.parts.keys.find { it !in codecs }?.let { return refuse("Part $it has no codec") }
        // The rules keep the last input after a tick, so any other object here means that a tick is under way.
        if (world.controls !== world.lastControls) return refuse("The tick is not finished")
        try {
            world.requirePlayable()
        } catch (problem: IllegalArgumentException) {
            return refuse(problem.message.orEmpty())
        }
        return Capture(world.copy(), place.map, attempt, step, sitting?.copy())
    }

    /** Fails with the part's name when a codec fails. */
    fun write(capture: Capture): ByteArray {
        val world = capture.world
        val header = Header(
            FORMAT, rules, world.scenarioId!!, capture.map, capture.attempt, capture.step, world.options.difficulty, world.seed, world.tick,
        )
        val payload = SaveWriter().apply {
            world(world, codecs)
            optional(capture.sitting) { part(sittings!!, it) }
        }
        return Envelope(FORMAT, SaveWriter().apply { header(header) }.done(), payload.done()).seal(MAGIC)
    }

    /** Lets nothing escape, whatever the bytes are and whatever a codec does. The world it opens is exactly the one that was captured. */
    fun read(bytes: ByteArray): Reading {
        val envelope = try {
            Envelope.open(MAGIC, bytes)
        } catch (problem: Exception) {
            return Reading.Damaged(problem.message ?: "The record ends too early")
        }
        // The checksum holds, so from here on nothing can be the fault of the disk.
        return try {
            open(envelope)
        } catch (stopped: Stopped) {
            stopped.reading
        } catch (problem: Throwable) {
            Reading.Unsupported(problem.message ?: problem.toString())
        }
    }

    /** Of a save that this game has just opened. Throws on any other. */
    internal fun header(save: ByteArray): Header =
        Envelope.open(MAGIC, save).let { envelope -> SaveReader(envelope.header).run { header(envelope.format, rules = int()) } }

    private fun open(envelope: Envelope): Reading {
        require(envelope.format > 0) { "There never was a format ${envelope.format}" }
        if (envelope.format > FORMAT) return Reading.TooNew("Format ${envelope.format} is newer than $FORMAT")
        val from = SaveReader(envelope.header)
        val revision = from.int()
        if (revision > rules) return Reading.TooNew("Rules $revision are newer than $rules")
        val header = from.header(envelope.format, revision)
        val place = try {
            place(header.scenario)
        } catch (problem: Throwable) {
            return Reading.CouldNotLook("Scenario ${header.scenario} could not be looked up: $problem")
        } ?: return Reading.Unsupported("There is no scenario ${header.scenario}")
        if (header.map != place.map) return Reading.MapChanged(header)
        val payload = SaveReader(migrate(envelope.format, envelope.payload))
        val world = payload.world(header, place, codecs, fromOlderRules = revision < rules)
        val sitting = payload.optional { part(listOfNotNull(sittings).associateBy { it.name }).second }
        payload.finish("The payload")
        world.requirePlayable()
        return Reading.Opened(header, world, sitting)
    }

    companion object {
        /**
         * No record of any format is ever larger, so this number is as permanent as the outer layout.
         * A store checks a file's size against it before it reads the file. A larger file is too large to be ours,
         * and even so only the player may have it moved.
         */
        const val MAX_BYTES = 4 shl 20

        /** "SHRD" */
        private const val MAGIC = 0x53485244
    }
}

/** Terrain is code and cannot be compared, so this looks at both in a grid of places. A record does not hold terrain. */
private fun sameGround(a: Terrain, b: Terrain, size: Size) = (0..GRID).all { column ->
    (0..GRID).all { row ->
        val at = Vec2(size.w * column / GRID, size.h * row / GRID)
        a.height(at) == b.height(at) && a.surface(at) == b.surface(at) && a.ceiling(at) == b.ceiling(at)
    }
}

private const val GRID = 8

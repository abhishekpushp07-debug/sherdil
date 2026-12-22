package app.sherdil.save

import app.sherdil.rules.Part
import app.sherdil.rules.Scenario
import app.sherdil.rules.Size
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.ZoneTerrain

/** What a world never changes, so a record only names it. */
class Place(val scenario: Scenario, val terrain: Terrain = ZoneTerrain(scenario.zones))

/** Saves and restores the state another module keeps in World.parts. A new layout of a part needs a new format. */
interface PartCodec<P : Part> {
    /** The part's name in World.parts. */
    val name: String
    fun write(part: P, to: SaveWriter)
    fun read(from: SaveReader): P
}

/** Reasons are for developers, not for the player. */
sealed interface Reading {
    data class Opened(val header: Header, val world: World) : Reading

    /** The bytes are not a whole record of a world that can be played on. */
    data class Damaged(val reason: String) : Reading

    /** A whole record from a newer game. It must be left as it is. */
    data class TooNew(val reason: String) : Reading

    /** A whole record of a scenario whose ground, light or air has been changed since. */
    data class MapChanged(val header: Header) : Reading

    /** A whole record that names a scenario or a part this game does not have. */
    data class Unsupported(val reason: String) : Reading
}

/** Turns worlds into bytes and back. The rules revision is this game's own, and the host finds a place by its scenario id. */
class Records(
    private val rules: Int,
    private val place: (String) -> Place?,
    codecs: List<PartCodec<*>> = emptyList(),
) {
    private val codecs = codecs.associateBy { it.name }

    /** Call it on the play thread between two ticks. */
    fun capture(world: World, attempt: Long, step: Int): Captured {
        fun refuse(reason: String) = Captured.Refused(reason)
        val place = world.scenarioId?.let(place) ?: return refuse("Scenario ${world.scenarioId} is unknown")
        val scenario = place.scenario
        if (world.size != scenario.size || world.zones != scenario.zones || world.lamps != scenario.lamps || world.weather != scenario.weather) {
            return refuse("The map differs from scenario ${scenario.id}")
        }
        if (!sameGround(world.terrain, place.terrain, world.size)) return refuse("The ground differs from scenario ${scenario.id}")
        world.parts.keys.find { it !in codecs }?.let { return refuse("Part $it has no codec") }
        // The rules keep the last input after a tick, so any other object here means that a tick is under way.
        if (world.tick > 0 && world.controls !== world.lastControls) return refuse("The tick is not finished")
        try {
            world.requirePlayable()
        } catch (problem: IllegalArgumentException) {
            return refuse(problem.message.orEmpty())
        }
        return Capture(world.copy(), attempt, step)
    }

    /** Fails with the part's name when the world holds a part without a codec. */
    fun write(capture: Capture): ByteArray {
        val world = capture.world
        val scenario = requireNotNull(world.scenarioId?.let(place)).scenario
        val header = Header(
            FORMAT, rules, scenario.id, scenario.map, capture.attempt, capture.step, world.options.difficulty, world.seed, world.tick,
        )
        return Envelope(FORMAT, SaveWriter().apply { header(header) }.done(), SaveWriter().apply { world(world, codecs) }.done()).seal(MAGIC)
    }

    /** Never throws, whatever the bytes are. The world it opens is exactly the one that was captured. */
    fun read(bytes: ByteArray): Reading = try {
        open(Envelope.open(MAGIC, bytes))
    } catch (missing: MissingCodec) {
        Reading.Unsupported(missing.message)
    } catch (problem: Exception) {
        Reading.Damaged(problem.message ?: "The record ends too early")
    }

    private fun open(envelope: Envelope): Reading {
        require(envelope.format > 0) { "There never was a format ${envelope.format}" }
        if (envelope.format > FORMAT) return Reading.TooNew("Format ${envelope.format} is newer than $FORMAT")
        val from = SaveReader(envelope.header)
        val revision = from.int()
        if (revision > rules) return Reading.TooNew("Rules $revision are newer than $rules")
        val header = from.header(envelope.format, revision)
        val place = place(header.scenario) ?: return Reading.Unsupported("There is no scenario ${header.scenario}")
        if (header.map != place.scenario.map) return Reading.MapChanged(header)
        val world = SaveReader(migrate(envelope.format, envelope.payload)).world(header, place, codecs)
        world.requirePlayable()
        return Reading.Opened(header, world)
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
        a.height(at) == b.height(at) && a.surface(at) == b.surface(at)
    }
}

private const val GRID = 8

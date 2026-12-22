package app.sherdil.save

import app.sherdil.rules.Part
import app.sherdil.rules.Scenario
import app.sherdil.rules.Terrain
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

    /** A whole record of a scenario that has been edited since. */
    data class ScenarioChanged(val header: Header) : Reading

    /** A whole record that names a scenario or a part this game does not have. */
    data class Unsupported(val reason: String) : Reading
}

/** Turns worlds into bytes and back. The rules revision is this game's own, and the host finds a place by its scenario id. */
class Records(
    private val rules: Int,
    private val place: (String) -> Place?,
    private val codecs: List<PartCodec<*>> = emptyList(),
) {
    /** Call it on the play thread between two ticks. */
    fun capture(world: World, attempt: Long, step: Int): Captured = TODO("N034.01")

    /** Fails with the part's name when the world holds a part without a codec. */
    fun write(capture: Capture): ByteArray = TODO("N034.01")

    /** Never throws, whatever the bytes are. The world it opens is exactly the one that was captured. */
    fun read(bytes: ByteArray): Reading = TODO("N034.01")

    companion object {
        /** No record is larger. A store checks a file's size against this before it reads the file. */
        const val MAX_BYTES = 4 shl 20
    }
}

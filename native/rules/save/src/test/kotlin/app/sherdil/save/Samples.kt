package app.sherdil.save

import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.World
import app.sherdil.rules.scenarios.range
import java.nio.ByteBuffer
import java.util.zip.CRC32
import kotlin.test.assertIs
import kotlin.test.fail

const val RULES = 9

fun records(rules: Int = RULES, scenario: Scenario = range()) =
    Records(rules, { id -> listOf(scenario, SAMPLE).find { it.id == id }?.let { Place(it) } }, listOf(MemoryCodec()), sittings = MemoryCodec("sitting"))

fun played(ticks: Int, options: Options = Options(), seed: Long = 7_000_000_001): World =
    range().world(seed, options).also { world -> repeat(ticks) { Rules.BASE.step(world, Input(mx = 1.0)) } }

fun Records.save(world: World, attempt: Long = 41, step: Int = 3): ByteArray = write(assertIs<Capture>(capture(world, attempt, step)))

/** With a sitting as well, so that the frozen records hold everything a record can. */
fun Records.saveFull(world: World): ByteArray = write(assertIs<Capture>(capture(world, attempt = 41, step = 3, Memory(sortedMapOf(1L to 2.0)))))

/** What a bug would write, because capture refuses such a world. */
fun bypass(world: World) = Capture(world, range().map, attempt = 1, step = 1)

/** Swaps one text for another of the same length. */
fun ByteArray.withText(old: String, new: String): ByteArray {
    val at = String(this, Charsets.ISO_8859_1).indexOf(old)
    check(at >= 0 && old.length == new.length) { "$old is not there" }
    return copyOf().also { new.toByteArray().copyInto(it, at) }
}

fun ByteArray.intAt(at: Int) = ByteBuffer.wrap(this).getInt(at)
fun ByteArray.withInt(at: Int, value: Int): ByteArray = copyOf().also { ByteBuffer.wrap(it).putInt(at, value) }

/** Where the outer layout keeps things. */
const val FORMAT_AT = 4
const val HEADER_SIZE_AT = 8
const val PAYLOAD_SIZE_AT = 12
const val HEADER_AT = 16
const val CHECKSUM_BYTES = 4

/** The sample world, with the part of a module that is not merged yet. */
fun fullWorld(options: Options = SAMPLE_OPTIONS): World = sampleWorld(options).also { it.parts["n021"] = Memory(sortedMapOf(5L to 1.5, 6L to 2.5)) }

fun Records.opened(bytes: ByteArray): Reading.Opened = when (val reading = read(bytes)) {
    is Reading.Opened -> reading
    else -> fail("The save did not open: $reading")
}

/** Puts the right checksum under changed bytes, as a bug in the game would and a bad disk would not. */
fun ByteArray.resealed(): ByteArray {
    val end = size - CHECKSUM_BYTES
    return withInt(end, CRC32().also { it.update(this, 0, end) }.value.toInt())
}

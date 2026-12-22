package app.sherdil.save

import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.World
import app.sherdil.rules.scenarios.range
import java.nio.ByteBuffer
import kotlin.test.assertIs

const val RULES = 9

fun records(rules: Int = RULES, scenario: Scenario = range()) = Records(rules, { id -> Place(scenario).takeIf { id == scenario.id } })

fun played(ticks: Int, options: Options = Options(), seed: Long = 7_000_000_001): World =
    range().world(seed, options).also { world -> repeat(ticks) { Rules.BASE.step(world, Input(mx = 1.0)) } }

fun Records.save(world: World, attempt: Long = 41, step: Int = 3): ByteArray = write(assertIs<Capture>(capture(world, attempt, step)))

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

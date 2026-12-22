package app.sherdil.save

import app.sherdil.rules.Action
import app.sherdil.rules.Calibre
import app.sherdil.rules.Civilian
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.ReloadStage
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.Shape
import app.sherdil.rules.Slot
import app.sherdil.rules.Stance
import app.sherdil.rules.StanceChange
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.scenarios.range
import java.nio.ByteBuffer
import java.util.zip.CRC32
import kotlin.test.assertIs
import kotlin.test.fail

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
const val CHECKSUM_BYTES = 4

/** Range, a few seconds in, with something of every kind that does not start there. */
fun busyWorld(): World = played(ticks = 40).also { world ->
    val soldier = world.soldier
    soldier[Slot.LONG1] = world.newGun(Weapon.LMG, rounds = 37).also { it.bloom = 0.25 }
    soldier.ammo.add(Calibre.MM762, 61)
    soldier.change = StanceChange(Stance.PRONE, 5)
    soldier.action = Action.Reload(ReloadStage.MID, 20)
    soldier.aim.tapped = 6
    world.addFoe(FoeKind.NISHANCHI, Vec2(12.0, 30.0), Routine.Patrol(listOf(Vec2(12.0, 30.0), Vec2(14.0, 30.0))))
    world.addItem("ak", Vec2(33.0, 100.0), gun = world.newGun(Weapon.AK, rounds = 4))
    world.civilians += Civilian(world.newGun(Weapon.PISTOL).serial, Vec2(5.0, 5.0))
    world.addCover(CoverKind.CRATE, Shape.Circle(20.0, 50.0, 0.5))
    world.removeCover(2)
    world.visible += 7
}

fun Records.opened(bytes: ByteArray): Reading.Opened = when (val reading = read(bytes)) {
    is Reading.Opened -> reading
    else -> fail("The save did not open: $reading")
}

/** Puts the right checksum under changed bytes, as a bug in the game would and a bad disk would not. */
fun ByteArray.resealed(): ByteArray {
    val end = size - CHECKSUM_BYTES
    return withInt(end, CRC32().also { it.update(this, 0, end) }.value.toInt())
}

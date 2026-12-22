package app.sherdil.save

import app.sherdil.rules.Action
import app.sherdil.rules.Calibre
import app.sherdil.rules.Civilian
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Difficulty
import app.sherdil.rules.FireMode
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Gun
import app.sherdil.rules.Input
import app.sherdil.rules.Item
import app.sherdil.rules.Moment
import app.sherdil.rules.Options
import app.sherdil.rules.Posture
import app.sherdil.rules.ReloadStage
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.StanceChange
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.Weather
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import app.sherdil.rules.resumeAt
import app.sherdil.rules.scenarios.range
import java.nio.ByteBuffer
import java.util.zip.CRC32
import kotlin.test.assertIs
import kotlin.test.fail

const val RULES = 9

/** The place of the full world. The tests own it, so no edit to a scenario of the game can touch the frozen records. */
val SAMPLE = Scenario(
    id = "sample", size = Size(60.0, 120.0), soldier = Vec2(30.0, 110.0), weather = Weather.FOG, lamps = listOf(Vec2(6.0, 7.0)),
    zones = listOf(Zone(Shape.Box(0.0, 60.0, 60.0, 60.0), Surface.SNOW, ground = 4.5), Zone(Shape.Circle(10.0, 10.0, 5.0), Surface.WOOD, ground = 1.5)),
)

fun records(rules: Int = RULES, scenario: Scenario = range()) =
    Records(rules, { id -> listOf(scenario, SAMPLE).find { it.id == id }?.let { Place(it) } }, listOf(MemoryCodec()))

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

/**
 * A world with nothing at its starting value, so a value that is lost, or that changes places with another, shows.
 * The frozen records hold this world. Never change it without them.
 */
fun fullWorld(options: Options = Options(Difficulty.COMMANDO, autoReload = true, autoSidearm = true)): World {
    val soldier = Soldier(1, Vec2(30.5, 100.25), hp = 61.5).also {
        it.heading = 0.75
        it.stance = Stance.CROUCH
        it.velocity = Vec2(0.5, -0.25)
        it.gait = Gait.WALK
        it.change = StanceChange(Stance.PRONE, 5)
        it.stamina = 44.0
        it.lockTicks = 7
        it.fullPushTick = 118
        it.sprintArmed = true
        it.stride = 0.375
        it.bumped = true
        it.action = Action.Reload(ReloadStage.END, 2)
        it.hand = Slot.LONG1
        it[Slot.LONG0] = gun(20, Weapon.INSAS, rounds = 21, FireMode.SINGLE)
        it[Slot.LONG1] = gun(21, Weapon.LMG, rounds = 37, FireMode.AUTO)
        it[Slot.SIDE] = gun(22, Weapon.PISTOL, rounds = 11, FireMode.SINGLE)
        listOf(26, 90, 61, 5, 4, 3, 1).zip(Calibre.entries) { count, calibre -> it.ammo.add(calibre, count) }
        it.aim.target = 6
        it.aim.settle = 4
        it.aim.settledOn = 5
        it.aim.settledGun = 21
        it.aim.tapped = 7
        it.aim.tappedHiddenTicks = 8
    }
    val watcher = Foe(6, FoeKind.NISHANCHI, Vec2(12.0, 31.0), hp = 70.5, Routine.Patrol(listOf(Vec2(12.0, 31.0), Vec2(14.0, 32.0)))).also {
        it.heading = 2.5
        it.stance = Stance.PRONE
        it.velocity = Vec2(-1.5, 1.25)
        it.posture = Posture.PEEK
        it.aiming = true
    }
    val tired = Foe(5, FoeKind.DHAAVA, Vec2(33.0, 80.0), hp = 9.5, Routine.Stand).also { it.surrendered = true }
    val world = World(
        seed = 7_000_000_001, size = SAMPLE.size, soldier, nextId = 31, foes = listOf(watcher, tired),
        civilians = listOf(Civilian(9, Vec2(5.0, 6.0)), Civilian(8, Vec2(7.0, 8.0))),
        items = listOf(Item(12, "ak", Vec2(33.0, 99.0), 1, gun(23, Weapon.AK, rounds = 4, FireMode.BURST)), Item(11, "bandage", Vec2(29.0, 98.0), 3)),
        cover = listOf(
            Cover(14, CoverKind.CRATE, Shape.Circle(20.0, 50.0, 0.5), hp = 40.5),
            Cover(13, CoverKind.HUT_WALL, Shape.Box(40.0, 60.0, 4.0, 0.25), hp = 100.5),
        ),
        zones = SAMPLE.zones, scenarioId = SAMPLE.id, options = options, weather = SAMPLE.weather, lamps = SAMPLE.lamps,
    )
    val input = Input(
        mx = 0.625, my = -0.5, sprint = true, stance = Stance.CROUCH, holdFire = false,
        tap = 7, mode = FireMode.AUTO, swap = Slot.SIDE, reload = true, drop = false, take = 12,
    )
    world.resumeAt(Moment(tick = 120, random = -123_456_789, input))
    world.controls = world.lastControls
    world.visible += listOf(6, 5)
    world.parts["n021"] = Memory(sortedMapOf(5L to 1.5, 6L to 2.5))
    return world
}

private fun gun(serial: Long, weapon: Weapon, rounds: Int, mode: FireMode) = Gun(serial, weapon, rounds).also {
    it.mode = mode
    it.bloom = serial / 64.0
    it.bloomIdleTicks = serial.toInt() - 10
    it.cooldown = serial / 16.0
    it.burstShots = 1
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

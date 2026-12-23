package app.sherdil.save

import app.sherdil.rules.Action
import app.sherdil.rules.Armour
import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.Calibre
import app.sherdil.rules.Civilian
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Difficulty
import app.sherdil.rules.DropPack
import app.sherdil.rules.FireMode
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Guard
import app.sherdil.rules.Holding
import app.sherdil.rules.Gun
import app.sherdil.rules.Input
import app.sherdil.rules.Item
import app.sherdil.rules.Moment
import app.sherdil.rules.Light
import app.sherdil.rules.Options
import app.sherdil.rules.Posture
import app.sherdil.rules.ReloadStage
import app.sherdil.rules.Routine
import app.sherdil.rules.Scenario
import app.sherdil.rules.Shape
import app.sherdil.rules.Shelter
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stack
import app.sherdil.rules.Stance
import app.sherdil.rules.StanceChange
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.Weather
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import app.sherdil.rules.resumeAt

/** The place of the sample world. The tests own it, so no edit to a scenario of the game can touch the frozen records. */
val SAMPLE = Scenario(
    id = "sample", size = Size(60.0, 120.0), soldier = Vec2(30.0, 110.0), weather = Weather.FOG, lamps = listOf(Vec2(6.0, 7.0)),
    zones = listOf(Zone(Shape.Box(0.0, 60.0, 60.0, 60.0), Surface.SNOW, ground = 4.5), Zone(Shape.Circle(10.0, 10.0, 5.0), Surface.WOOD, ground = 1.5)),
)

val SAMPLE_OPTIONS = Options(Difficulty.COMMANDO, autoReload = false, autoSidearm = true)

/**
 * A world with nothing at its starting value, so a value that is lost, or that changes places with another, shows.
 * Two answers of yes or no that stand side by side differ. The frozen records hold this world. Never change it without them.
 */
fun sampleWorld(options: Options = SAMPLE_OPTIONS): World {
    val soldier = Soldier(1, Vec2(30.5, 100.25), hp = 61.5).also {
        it.heading = 0.75
        it.stance = Stance.CROUCH
        it.raised = 2.75
        it.velocity = Vec2(0.5, -0.25)
        it.gait = Gait.WALK
        it.change = StanceChange(Stance.PRONE, 5)
        it.lowestHp = 17.5
        it.stamina = 44.0
        it.lockTicks = 7
        it.fullPushTick = 118
        it.sprintArmed = false
        it.stride = 0.375
        it.bumped = true
        it.action = Action.Reload(gun = 21, ReloadStage.END, 2)
        it.shelter = Shelter(14, heading = 0.5, Guard.PEEKING, ticks = 3, before = Stance.PRONE, mark = 5, side = -1, lean = Vec2(0.25, -0.125))
        it.holding = Holding.CIVILIAN
        it.hand = Slot.LONG1
        it[Slot.LONG0] = gun(20, Weapon.INSAS, rounds = 21, FireMode.SINGLE)
        it[Slot.LONG1] = gun(21, Weapon.LMG, rounds = 37, FireMode.AUTO)
        it[Slot.SIDE] = gun(22, Weapon.PISTOL, rounds = 11, FireMode.SINGLE)
        listOf(26, 90, 61, 5, 4, 3, 1).zip(Calibre.entries) { count, calibre -> it.ammo.add(calibre, count) }
        it.pack = 2
        it.bag += listOf(Stack("frag", 2), Stack("bandage", 3))
        it.vest = Armour(ArmourLevel.TWO, left = 101.5)
        it.helmet = Armour(ArmourLevel.ONE, left = 33.25)
        it.aim.target = 6
        it.aim.settle = 4
        it.aim.settledOn = 5
        it.aim.settledGun = 21
        it.aim.tapped = 7
        it.aim.watched = 5
        it.aim.seenAt = Vec2(31.5, 64.25)
        it.aim.tappedHiddenTicks = 8
        it.aim.coveredTicks = 9
    }
    val watcher = Foe(6, FoeKind.NISHANCHI, Vec2(12.0, 31.0), hp = 70.5, Routine.Patrol(listOf(Vec2(12.0, 31.0), Vec2(14.0, 32.0)))).also {
        it.heading = 2.5
        it.stance = Stance.PRONE
        it.raised = 1.75
        it.velocity = Vec2(-1.5, 1.25)
        it.posture = Posture.PEEK
        it.aiming = true
        it.leaving = true
        it.vest = Armour(ArmourLevel.ONE, left = 50.5)
        it.helmet = Armour(ArmourLevel.TWO, left = 60.25)
    }
    // His armour is broken, although his kind arrives in some.
    val tired = Foe(5, FoeKind.BHAARI, Vec2(33.0, 80.0), hp = 9.5, Routine.Stand).also {
        it.surrendered = true
        it.vest = null
        it.helmet = null
    }
    val world = World(
        seed = 7_000_000_001, size = SAMPLE.size, soldier, nextId = 31, foes = listOf(watcher, tired),
        civilians = listOf(Civilian(9, Vec2(5.0, 6.0)), Civilian(8, Vec2(7.0, 8.0))),
        items = listOf(
            Item(12, "ak", Vec2(33.0, 99.0), 1, gun(23, Weapon.AK, rounds = 4, FireMode.BURST)),
            Item(11, "bandage", Vec2(29.0, 98.0), 3),
            Item(10, "vest1", Vec2(28.0, 97.0), 1, left = 44.5).also {
                it.held = true
                it.raised = 1.25
            },
        ),
        cover = listOf(
            Cover(14, CoverKind.CRATE, Shape.Circle(20.0, 50.0, 0.5), hp = 40.5),
            Cover(13, CoverKind.HUT_WALL, Shape.Box(40.0, 60.0, 4.0, 0.25), hp = 100.5),
        ),
        zones = SAMPLE.zones, scenarioId = SAMPLE.id, options = options, weather = SAMPLE.weather, lamps = SAMPLE.lamps,
    )
    val input = Input(
        mx = 0.625, my = -0.5, sprint = true, stance = Stance.CROUCH, holdFire = false,
        tap = 7, mode = FireMode.AUTO, swap = Slot.SIDE, reload = true, drop = false, take = 12,
        tie = true, aad = false, blind = true, roll = false, climb = true, dropPack = DropPack("bandage", 2), heal = true,
    )
    world.resumeAt(Moment(tick = 120, random = -123_456_789, input))
    world.controls = world.lastControls
    world.tied += listOf(Vec2(19.0, 20.0), Vec2(21.0, 22.5))
    world.lights += listOf(Light(Vec2(15.0, 16.0), radius = 12.5, until = 500), Light(Vec2(17.0, 18.0), radius = 13.5, until = 400))
    world.visible += listOf(6, 5)
    return world
}

private fun gun(serial: Long, weapon: Weapon, rounds: Int, mode: FireMode) = Gun(serial, weapon, rounds).also {
    it.mode = mode
    it.bloom = serial / 64.0
    it.bloomIdleTicks = serial.toInt() - 10
    it.cooldown = serial / 16.0
    it.burstShots = 1
    it.warned = true
    it.ammoType = "ap"
    it.attachments = listOf("att_reddot", "att_extmag")
}

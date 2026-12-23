package app.sherdil.save

import app.sherdil.rules.Action
import app.sherdil.rules.Aim
import app.sherdil.rules.Armour
import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.Body
import app.sherdil.rules.Calibre
import app.sherdil.rules.Civilian
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DropPack
import app.sherdil.rules.FireMode
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Guard
import app.sherdil.rules.Gun
import app.sherdil.rules.Holding
import app.sherdil.rules.Input
import app.sherdil.rules.Item
import app.sherdil.rules.Moment
import app.sherdil.rules.Light
import app.sherdil.rules.Options
import app.sherdil.rules.Part
import app.sherdil.rules.Posture
import app.sherdil.rules.ReloadStage
import app.sherdil.rules.Reserve
import app.sherdil.rules.Routine
import app.sherdil.rules.Shape
import app.sherdil.rules.Shelter
import app.sherdil.rules.Slot
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.Stack
import app.sherdil.rules.StanceChange
import app.sherdil.rules.Way
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.moment
import app.sherdil.rules.resumeAt

// Each writer stands above its reader. Change them together and add a step to MIGRATIONS, which makes a new format.

/** The seed, the tick and the difficulty are in the header, and only a run that is still being played is saved. */
internal fun SaveWriter.world(world: World, codecs: Map<String, PartCodec<*>>) {
    flag(world.options.autoReload)
    flag(world.options.autoSidearm)
    val moment = world.moment
    int(moment.random)
    input(moment.lastControls)
    long(world.nextId)
    soldier(world.soldier)
    list(world.foes) { foe(it) }
    list(world.civilians) { civilian(it) }
    list(world.items) { item(it) }
    list(world.cover) { cover(it) }
    list(world.lights) {
        point(it.at)
        double(it.radius)
        long(it.until)
    }
    list(world.tied) { point(it) }
    list(world.visible) { long(it) }
    list(world.parts.entries) { (name, part) -> part(codecs.getValue(name), part) }
}

/** Rules may have changed since, and then a gun or a pocket that held more than it can today is made to fit. */
internal fun SaveReader.world(header: Header, place: Place, codecs: Map<String, PartCodec<*>>, fromOlderRules: Boolean): World {
    val options = Options(header.difficulty, autoReload = flag(), autoSidearm = flag())
    val moment = Moment(header.tick, int(), input())
    val scenario = place.scenario
    val world = World(
        header.seed, scenario.size, nextId = long(), soldier = soldier(fromOlderRules),
        foes = list { foe() }, civilians = list { civilian() }, items = list { item() }, cover = list { cover() },
        zones = scenario.zones, scenarioId = scenario.id, options = options,
        weather = scenario.weather, lamps = scenario.lamps, terrain = place.terrain, decks = scenario.decks,
    )
    world.resumeAt(moment)
    world.controls = moment.lastControls
    world.lights += list { Light(at = point(), radius = double(), until = long()) }
    world.tied += list { point() }
    world.visible += list { long() }
    world.parts += list { part(codecs) }
    if (fromOlderRules) world.fitToday()
    return world
}

/** Ends the reading of a record with this answer. */
internal class Stopped(val reading: Reading) : RuntimeException()

@Suppress("UNCHECKED_CAST") // The host puts each part in the world under the name of its own codec.
internal fun <P : Part> SaveWriter.part(codec: PartCodec<P>, part: Part) {
    text(codec.name)
    int(codec.version)
    try {
        bytes(SaveWriter().also { codec.write(part as P, it) }.done())
    } catch (problem: Throwable) {
        throw IllegalStateException("Part ${codec.name} could not be written: $problem", problem)
    }
}

internal fun SaveReader.part(codecs: Map<String, PartCodec<*>>): Pair<String, Part> {
    val name = text()
    val version = int()
    val from = SaveReader(bytes())
    val codec = codecs[name] ?: throw Stopped(Reading.Unsupported("Part $name has no codec"))
    if (version > codec.version) throw Stopped(Reading.TooNew("Part $name has version $version, which is newer than ${codec.version}"))
    return try {
        name to codec.read(from, version).also { from.finish("It") }
    } catch (problem: Throwable) {
        throw Stopped(Reading.Unsupported("Part $name could not be read: $problem"))
    }
}

/** All controls of one tick, also for other kinds of files. A new field of Input is a new format for each of them. */
fun SaveWriter.input(input: Input) {
    double(input.mx)
    double(input.my)
    flag(input.sprint)
    optional(input.stance) { choice(it) }
    flag(input.holdFire)
    optional(input.tap) { long(it) }
    optional(input.mode) { choice(it) }
    optional(input.swap) { choice(it) }
    flag(input.reload)
    flag(input.drop)
    optional(input.take) { long(it) }
    flag(input.tie)
    flag(input.aad)
    flag(input.blind)
    flag(input.roll)
    flag(input.climb)
    optional(input.dropPack) {
        text(it.itemId)
        int(it.count)
    }
    flag(input.heal)
}

fun SaveReader.input() = Input(
    mx = double(),
    my = double(),
    sprint = flag(),
    stance = optional { choice(Stance.entries) },
    holdFire = flag(),
    tap = optional { long() },
    mode = optional { choice(FireMode.entries) },
    swap = optional { choice(Slot.entries) },
    reload = flag(),
    drop = flag(),
    take = optional { long() },
    tie = flag(),
    aad = flag(),
    blind = flag(),
    roll = flag(),
    climb = flag(),
    dropPack = optional { DropPack(itemId = text(), count = int()) },
    heal = flag(),
)

/** The facts a body is built with come first, and the ones that are set on it follow. */
private fun SaveWriter.body(body: Body) {
    double(body.heading)
    choice(body.stance)
    double(body.raised)
    point(body.velocity)
    optional(body.vest) { armour(it) }
    optional(body.helmet) { armour(it) }
}

private fun SaveReader.body(body: Body) {
    body.heading = double()
    body.stance = choice(Stance.entries)
    body.raised = double()
    body.velocity = point()
    body.vest = optional { armour() }
    body.helmet = optional { armour() }
}

private fun SaveWriter.armour(armour: Armour) {
    choice(armour.level)
    double(armour.left)
}

private fun SaveReader.armour() = Armour(level = choice(ArmourLevel.entries), left = double())

/** The khukri's place never holds a gun. */
private val GUN_SLOTS = Slot.entries - Slot.KHUKRI

private fun SaveWriter.soldier(soldier: Soldier) {
    long(soldier.id)
    point(soldier.pos)
    double(soldier.hp)
    double(soldier.lowestHp)
    body(soldier)
    choice(soldier.gait)
    optional(soldier.change) {
        choice(it.to)
        int(it.ticksLeft)
    }
    double(soldier.stamina)
    int(soldier.lockTicks)
    optional(soldier.fullPushTick) { long(it) }
    flag(soldier.sprintArmed)
    double(soldier.stride)
    flag(soldier.bumped)
    optional(soldier.action) { action(it) }
    optional(soldier.shelter) { shelter(it) }
    optional(soldier.holding) { choice(it) }
    choice(soldier.hand)
    for (slot in GUN_SLOTS) optional(soldier[slot]) { gun(it) }
    reserve(soldier.ammo)
    int(soldier.pack)
    list(soldier.bag) {
        text(it.itemId)
        int(it.count)
    }
    aim(soldier.aim)
}

private fun SaveReader.soldier(fromOlderRules: Boolean) = Soldier(id = long(), pos = point(), hp = double()).also {
    it.lowestHp = double()
    body(it)
    it.gait = choice(Gait.entries)
    it.change = optional { StanceChange(to = choice(Stance.entries), ticksLeft = int()) }
    it.stamina = double()
    it.lockTicks = int()
    it.fullPushTick = optional { long() }
    it.sprintArmed = flag()
    it.stride = double()
    it.bumped = flag()
    it.action = optional { action() }
    it.shelter = optional { shelter() }
    it.holding = optional { choice(Holding.entries) }
    it.hand = choice(Slot.entries)
    for (slot in GUN_SLOTS) it[slot] = optional { gun() }
    reserve(it.ammo, fromOlderRules)
    it.pack = int()
    it.bag += list { Stack(itemId = text(), count = int()) }
    aim(it.aim)
}

private fun SaveWriter.action(action: Action) {
    when (action) {
        is Action.Swap -> {
            text("swap")
            choice(action.to)
        }
        is Action.Reload -> {
            text("reload")
            long(action.gun)
            choice(action.stage)
        }
        is Action.Roll -> {
            text("roll")
            double(action.heading)
            choice(action.then)
        }
        is Action.Recover -> text("recover")
        is Action.Climb -> {
            text("climb")
            optional(action.way) { way(it) }
        }
        is Action.Heal -> {
            text("heal")
            text(action.itemId)
            double(action.limit)
            double(action.left)
        }
    }
    int(action.ticksLeft)
}

private fun SaveReader.action(): Action = when (val kind = text()) {
    "swap" -> Action.Swap(to = choice(Slot.entries), ticksLeft = int())
    "reload" -> Action.Reload(gun = long(), stage = choice(ReloadStage.entries), ticksLeft = int())
    "roll" -> Action.Roll(heading = double(), then = choice(Stance.entries), ticksLeft = int())
    "recover" -> Action.Recover(ticksLeft = int())
    "climb" -> Action.Climb(way = optional { way() }, ticksLeft = int())
    "heal" -> Action.Heal(itemId = text(), limit = double(), left = double(), ticksLeft = int())
    else -> throw IllegalArgumentException("No action is called $kind")
}

private fun SaveWriter.way(way: Way) {
    long(way.piece)
    point(way.from)
    point(way.to)
    choice(way.then)
    flag(way.back)
}

private fun SaveReader.way() = Way(piece = long(), from = point(), to = point(), then = choice(Stance.entries), back = flag())

private fun SaveWriter.shelter(shelter: Shelter) {
    long(shelter.cover)
    double(shelter.heading)
    choice(shelter.guard)
    int(shelter.ticks)
    choice(shelter.before)
    optional(shelter.mark) { long(it) }
    int(shelter.side)
    point(shelter.lean)
    flag(shelter.waits)
}

private fun SaveReader.shelter() = Shelter(
    cover = long(),
    heading = double(),
    guard = choice(Guard.entries),
    ticks = int(),
    before = choice(Stance.entries),
    mark = optional { long() },
    side = int(),
    lean = point(),
    waits = flag(),
)

/** Also for the codecs of other modules. When a field of the gun changes, their bytes change too, so each of them needs a new version. */
fun SaveWriter.gun(gun: Gun) {
    long(gun.serial)
    choice(gun.weapon)
    int(gun.rounds)
    choice(gun.mode)
    flag(gun.warned)
    double(gun.bloom)
    int(gun.bloomIdleTicks)
    double(gun.cooldown)
    int(gun.burstShots)
    optional(gun.ammoType) { text(it) }
    list(gun.attachments) { text(it) }
}

fun SaveReader.gun() = Gun(serial = long(), weapon = choice(Weapon.entries), rounds = int()).also {
    it.mode = choice(FireMode.entries)
    it.warned = flag()
    it.bloom = double()
    it.bloomIdleTicks = int()
    it.cooldown = double()
    it.burstShots = int()
    it.ammoType = optional { text() }
    it.attachments = list { text() }
}

private fun SaveWriter.reserve(ammo: Reserve) = list(Calibre.entries) {
    choice(it)
    int(ammo[it])
}

private fun SaveReader.reserve(ammo: Reserve, fromOlderRules: Boolean) {
    list {
        val calibre = choice(Calibre.entries)
        val left = ammo.add(calibre, int())
        require(left == 0 || fromOlderRules) { "He carries more $calibre than he can" }
    }
}

private fun SaveWriter.aim(aim: Aim) {
    optional(aim.target) { long(it) }
    int(aim.settle)
    optional(aim.settledOn) { long(it) }
    optional(aim.settledGun) { long(it) }
    optional(aim.tapped) { long(it) }
    int(aim.tappedHiddenTicks)
    int(aim.coveredTicks)
    optional(aim.watched) { long(it) }
    optional(aim.seenAt) { point(it) }
}

private fun SaveReader.aim(aim: Aim) {
    aim.target = optional { long() }
    aim.settle = int()
    aim.settledOn = optional { long() }
    aim.settledGun = optional { long() }
    aim.tapped = optional { long() }
    aim.tappedHiddenTicks = int()
    aim.coveredTicks = int()
    aim.watched = optional { long() }
    aim.seenAt = optional { point() }
}

private fun SaveWriter.foe(foe: Foe) {
    long(foe.id)
    choice(foe.kind)
    point(foe.pos)
    double(foe.hp)
    routine(foe.routine)
    body(foe)
    choice(foe.posture)
    flag(foe.aiming)
    flag(foe.surrendered)
    flag(foe.leaving)
}

private fun SaveReader.foe() =
    Foe(id = long(), kind = choice(FoeKind.entries), pos = point(), hp = double(), routine = routine()).also {
        body(it)
        it.posture = choice(Posture.entries)
        it.aiming = flag()
        it.surrendered = flag()
        it.leaving = flag()
    }

private fun SaveWriter.routine(routine: Routine) = when (routine) {
    Routine.Stand -> text("stand")
    is Routine.Patrol -> {
        text("patrol")
        list(routine.points) { point(it) }
    }
}

private fun SaveReader.routine(): Routine = when (val kind = text()) {
    "stand" -> Routine.Stand
    "patrol" -> Routine.Patrol(list { point() })
    else -> throw IllegalArgumentException("No routine is called $kind")
}

private fun SaveWriter.civilian(civilian: Civilian) {
    long(civilian.id)
    point(civilian.pos)
}

private fun SaveReader.civilian() = Civilian(id = long(), pos = point())

private fun SaveWriter.item(item: Item) {
    long(item.id)
    text(item.itemId)
    point(item.pos)
    int(item.count)
    optional(item.gun) { gun(it) }
    optional(item.left) { double(it) }
    flag(item.held)
    double(item.raised)
}

private fun SaveReader.item() =
    Item(id = long(), itemId = text(), pos = point(), count = int(), gun = optional { gun() }, left = optional { double() })
        .also {
            it.held = flag()
            it.raised = double()
        }

/** Kind and shape are saved too, because a piece can be added during play. */
private fun SaveWriter.cover(piece: Cover) {
    long(piece.id)
    choice(piece.kind)
    shape(piece.shape)
    double(piece.hp)
}

private fun SaveReader.cover() = Cover(id = long(), kind = choice(CoverKind.entries), shape = shape(), hp = double())

internal fun SaveWriter.shape(shape: Shape) = when (shape) {
    is Shape.Circle -> {
        text("circle")
        double(shape.x)
        double(shape.y)
        double(shape.r)
    }
    is Shape.Box -> {
        text("box")
        double(shape.x)
        double(shape.y)
        double(shape.w)
        double(shape.h)
    }
}

private fun SaveReader.shape(): Shape = when (val kind = text()) {
    "circle" -> Shape.Circle(x = double(), y = double(), r = double())
    "box" -> Shape.Box(x = double(), y = double(), w = double(), h = double())
    else -> throw IllegalArgumentException("No shape is called $kind")
}

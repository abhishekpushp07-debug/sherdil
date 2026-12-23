package app.sherdil.firstnight

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.rules.Action
import app.sherdil.rules.Foe
import app.sherdil.rules.Input
import app.sherdil.rules.Slot
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.length
import app.sherdil.rules.minus

/** A way to play the night, one tick of controls after another. */
typealias Plan = suspend SequenceScope<Input>.(Player) -> Unit

/** What a player knows: the map, the screen, his own body, and the men he sees or the light shows him. */
class Player(private val attempt: Attempt) {
    private val world get() = attempt.world
    private val grid get() = gridOf(world)
    val screen get() = attempt.view()
    val seconds get() = world.tick / 30.0
    val at get() = world.soldier.pos
    val health get() = world.soldier.hp
    val lowest get() = screen.goals.lowestHealth
    val rounds get() = world.soldier.gun?.rounds ?: 0
    val other get() = Slot.entries.filter { it != world.soldier.hand }.find { (world.soldier[it]?.rounds ?: 0) > 0 }
    val spare get() = world.soldier.gun?.weapon?.calibre?.let { world.soldier.ammo[it] } ?: 0
    /** Every round he could still fire with the guns he carries. */
    val left get() = Slot.entries.mapNotNull { world.soldier[it] }.let { guns -> guns.sumOf { it.rounds } + guns.map { it.weapon.calibre }.distinct().sumOf { it?.let(world.soldier.ammo::get) ?: 0 } }
    val reloading get() = world.soldier.action is Action.Reload
    val playing get() = world.status == Status.PLAYING
    val enemies: List<Foe> get() = world.visible.mapNotNull { id -> world.foes.find { it.id == id } }.filter { it.hp > 0.0 }
    val nearest get() = enemies.minByOrNull { distance(it.pos, at) }
    fun lies(item: Long) = world.items.any { it.id == item }

    /** The corners on the way there. */
    fun way(to: Vec2) = findPath(grid, at, to)?.points.orEmpty().drop(1) + to
}

private fun towards(from: Vec2, to: Vec2): Vec2 {
    val way = to - from
    return if (way.length < 1e-9) way else Vec2(way.x / way.length, way.y / way.length)
}

/** How far a man who has time pushes the stick. He walks. */
private const val STROLL = 0.5

/** Goes there corner by corner, at a run unless the pace says otherwise. The stick eases off for the last step. */
suspend fun SequenceScope<Input>.go(me: Player, to: Vec2, stance: Stance = Stance.STAND, holdFire: Boolean = false, pace: Double = 1.0, until: () -> Boolean = { false }) {
    for (corner in me.way(to)) for (tick in 1..900) {
        if (distance(me.at, corner) < 0.15 || until()) break
        val push = towards(me.at, corner)
        val ease = minOf(pace, distance(me.at, corner) * 5)
        yield(Input(mx = push.x * ease, my = push.y * ease, stance = stance, holdFire = holdFire))
    }
}

/** One press beside a thing on the ground, and letting go. */
suspend fun SequenceScope<Input>.fetch(me: Player, item: Long, at: Vec2) {
    if (!me.lies(item)) return
    go(me, at)
    yield(Input())
    yield(Input(take = item))
    yield(Input())
}

/** Holds the button that the screen offers until the work is done. A disturbance starts it again. */
suspend fun SequenceScope<Input>.work(me: Player, button: Long, done: () -> Boolean) {
    for (tick in 1..600) {
        if (done()) break
        yield(Input(take = button.takeIf { me.screen.button == it }))
    }
    yield(Input())
}

/** Where things lie in the armoury and what they are, as a player learns it on the first visit. */
private fun thing(id: Long) = id to chowki7().scenario.items.first { it.id == id }.pos
private val GEAR = listOf(thing(306), thing(301), thing(302), thing(303), thing(304))
private val ROUNDS = listOf(thing(307), thing(308))
private val RIFLE = thing(316)
private val RIFLE_ROUNDS = listOf(thing(317), thing(313))
private val PISTOL = thing(305)
private val PISTOL_ROUNDS = thing(309)
private val HIDDEN = listOf(thing(310), thing(311))
private val TRENCH = Vec2(84.0, 114.3)
private val SPOTS = (chowki7().steps[1] as Step.Plant).spots

/** The last two steps, for whoever is still standing when the post is safe. */
suspend fun SequenceScope<Input>.finish(me: Player) {
    while (me.playing && me.screen.step is Step.Collect) {
        // A scout who still stands drops the radio one tick after the post is safe.
        me.screen.target?.let { go(me, it) }
        yield(Input(take = me.screen.button))
        yield(Input())
    }
    go(me, STAIR_FOOT)
    go(me, Vec2(85.5, 98.0))
    go(me, Vec2(84.0, 95.8))
    work(me, ChowkiId.FIRE) { !me.playing }
}

suspend fun SequenceScope<Input>.equip(me: Player, rounds: Boolean = true) {
    for ((id, at) in GEAR) fetch(me, id, at)
    if (!rounds) return
    // Rounds for his rifle come along when he walks over them.
    for ((_, at) in ROUNDS) go(me, at)
}

/** The rifle that was lost beside the east spot, and the rounds for it there and in the trench. */
suspend fun SequenceScope<Input>.secondRifle(me: Player) {
    fetch(me, RIFLE.first, RIFLE.second)
    for ((_, at) in RIFLE_ROUNDS) go(me, at)
}

suspend fun SequenceScope<Input>.place(me: Player) {
    for ((index, spot) in SPOTS.withIndex()) if (me.screen.devices > 0) {
        go(me, spot.at)
        work(me, spot.id) { me.screen.spots[index] != SpotState.EMPTY }
    }
}

/** Shoots the two guards from the lip of the shelf before he goes in. */
suspend fun SequenceScope<Input>.clearYard(me: Player) {
    go(me, Vec2(84.0, 116.3))
    for (tick in 1..ticks(40)) {
        if (tick > ticks(8) && me.enemies.isEmpty()) break
        yield(behindCover(me))
    }
}

/**
 * Behind his cover he ducks to reload, and when someone near aims at him he waits for a moment.
 * Otherwise he looks over it, and the gun fires by itself.
 */
private fun behindCover(me: Player): Input {
    val close = me.enemies.any { it.aiming && distance(it.pos, me.at) < 30.0 }
    val empty = me.rounds == 0
    val quietReload = me.rounds <= 8 && me.spare > 0 && me.enemies.none { distance(it.pos, me.at) < 40.0 }
    if (empty && me.spare == 0 && !me.reloading) return Input(aad = true, swap = me.other)
    val duck = me.reloading || empty || close && (me.seconds * 30).toLong() % 60 < 25
    return Input(aad = duck, reload = (empty || quietReload) && !me.reloading && me.spare > 0)
}

/** Holds a line of places until the post is safe. When the hut is hurt he moves to the place that sees that side. */
suspend fun SequenceScope<Input>.hold(me: Player, places: List<Vec2>) {
    var place = 0
    var health = 100.0
    var quiet = 0
    go(me, places[0])
    while (me.playing && me.screen.step is Step.Defend) {
        val now = me.screen.hutHealth ?: 100.0
        quiet = if (me.enemies.isEmpty()) quiet + 1 else 0
        if (now < health && quiet > 15) {
            place = (place + 1) % places.size
            go(me, places[place]) { me.enemies.any { distance(it.pos, me.at) < 40.0 } && quiet > 0 }
            quiet = 0
        }
        health = now
        yield(behindCover(me))
    }
}

/** From the trench. He looks down the slope, and turns to the hut from the bank and the rock in the yard. */
val shelf: Plan = { me ->
    clearYard(me)
    equip(me)
    place(me)
    secondRifle(me)
    hold(me, listOf(TRENCH, Vec2(74.0, 105.0), Vec2(103.0, 107.0)))
    finish(me)
}

/** The same from the trench, but he leaves the rounds in the armoury. */
val shelfWithoutRounds: Plan = { me ->
    clearYard(me)
    equip(me, rounds = false)
    place(me)
    secondRifle(me)
    hold(me, listOf(TRENCH, Vec2(74.0, 105.0), Vec2(103.0, 107.0)))
    finish(me)
}

/** To the tank first, then to the armoury, and then from the dark side of the tank against whoever stands at the hut. */
val tank: Plan = { me ->
    for ((id, at) in HIDDEN) fetch(me, id, at)
    clearYard(me)
    equip(me)
    place(me)
    secondRifle(me)
    hold(me, listOf(Vec2(94.5, 114.3), Vec2(112.5, 119.4), Vec2(74.0, 105.0)))
    finish(me)
}

/** Stands in the middle of the yard and shoots. */
val inTheOpen: Plan = { me ->
    go(me, ARMOURY)
    equip(me)
    place(me)
    go(me, Vec2(84.0, 108.0))
    while (me.screen.step is Step.Defend) yield(Input())
    finish(me)
}

/** Stays in the armoury, whatever happens to the hut. */
val ignoresTheHut: Plan = { me ->
    go(me, ARMOURY)
    equip(me)
    place(me)
    go(me, ARMOURY)
    while (me.screen.step is Step.Defend) yield(Input())
    finish(me)
}

/** Fights from the trench like the careful one, but never places a device. */
val noDevices: Plan = { me ->
    clearYard(me)
    equip(me)
    secondRifle(me)
    go(me, TRENCH)
    while (me.screen.step is Step.Plant) yield(Input())
    hold(me, listOf(TRENCH, Vec2(74.0, 105.0), Vec2(103.0, 107.0)))
    finish(me)
}

/** Runs straight at every man he sees. */
val charges: Plan = { me ->
    go(me, ARMOURY)
    equip(me)
    place(me)
    while (me.screen.step is Step.Defend) {
        val foe = me.nearest
        if (foe == null || distance(foe.pos, me.at) < 2.0) yield(Input())
        else towards(me.at, foe.pos).let { yield(Input(mx = it.x, my = it.y)) }
    }
    finish(me)
}

/** Where he stands in the signal room, and just inside its door. The path finder does not know the way in. */
private val DOOR = Vec2(81.9, 91.8)
private val DOORWAY = Vec2(81.9, 94.2)

private suspend fun SequenceScope<Input>.straight(me: Player, to: Vec2) {
    while (distance(me.at, to) > 0.15) towards(me.at, to).let { yield(Input(mx = it.x / 2, my = it.y / 2)) }
}

private fun insideTheRoom(vararg places: Vec2): Plan = { me ->
    clearYard(me)
    equip(me)
    place(me)
    go(me, DOOR)
    straight(me, DOORWAY)
    for (place in places) straight(me, place)
    while (me.screen.step is Step.Defend) yield(behindCover(me))
    for (place in places) straight(me, DOORWAY)
    straight(me, DOOR)
    finish(me)
}

/** Hides in the signal room through the whole defence. */
val signalRoom = insideTheRoom(Vec2(84.0, 96.5))

/** Stands just inside the door of the signal room, from where he sees nobody. */
val doorway = insideTheRoom()

/** Ticks until someone on his first night reacts, and how long he then stays down. */
private const val REACTION = 12
private const val DOWN = 60

/** He looks over his cover and ducks only to reload or once he has been hit. With an empty rifle he runs for the pistol he saw. */
private suspend fun SequenceScope<Input>.firstFight(me: Player, until: () -> Boolean) {
    var health = me.health
    var sinceHit = REACTION + DOWN
    while (me.playing && !until()) {
        if (me.health < health && sinceHit >= REACTION + DOWN) sinceHit = 0
        health = me.health
        sinceHit++
        val empty = me.rounds == 0 && !me.reloading
        if (empty && me.spare == 0 && me.other == null && me.lies(PISTOL.first)) {
            val post = me.at
            go(me, PISTOL_ROUNDS.second)
            fetch(me, PISTOL.first, PISTOL.second)
            go(me, post)
        }
        yield(Input(
            aad = me.reloading || empty || sinceHit in REACTION..<REACTION + DOWN,
            reload = empty && me.spare > 0, swap = me.other.takeIf { empty && me.spare == 0 },
        ))
    }
}

/**
 * Someone on the first night, who does what the text on the screen says. He walks the quiet way behind the snowbank and
 * lets the guards live. He takes the vest, the bandages, the rounds and the devices. He places one device, waits until the
 * attack begins, and thinks of the second one after the first shots.
 */
val newPlayer: Plan = { me ->
    go(me, Vec2(45.0, 125.0), holdFire = true, pace = STROLL)
    go(me, Vec2(47.0, 105.5), Stance.CROUCH, holdFire = true, pace = STROLL)
    go(me, Vec2(47.0, 90.8), Stance.CROUCH, holdFire = true, pace = STROLL)
    for ((id, at) in listOf(thing(301), thing(306), thing(303), thing(304))) fetch(me, id, at)
    for ((_, at) in ROUNDS) go(me, at)
    go(me, SPOTS[0].at)
    work(me, SPOTS[0].id) { me.screen.spots[0] != SpotState.EMPTY }
    go(me, TRENCH)
    firstFight(me) { me.screen.step !is Step.Plant }
    val shots = me.seconds + 40
    firstFight(me) { me.seconds > shots }
    go(me, SPOTS[1].at)
    work(me, SPOTS[1].id) { me.screen.spots[1] != SpotState.EMPTY }
    var place = 0
    val places = listOf(TRENCH, Vec2(74.0, 105.0), Vec2(103.0, 107.0))
    while (me.playing && me.screen.step is Step.Defend) {
        go(me, places[place++ % places.size])
        // When the bar of the hut falls and he sees nobody from here, he looks from somewhere else.
        val hut = me.screen.hutHealth ?: 0.0
        firstFight(me) { me.screen.hutHealth.let { it == null || it < hut && me.enemies.isEmpty() } }
    }
    finish(me)
}

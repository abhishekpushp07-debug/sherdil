package app.sherdil.firstnight

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.rules.Action
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Foe
import app.sherdil.rules.Input
import app.sherdil.rules.Shape
import app.sherdil.rules.Slot
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.contains
import app.sherdil.rules.coverInReach
import app.sherdil.rules.distance
import app.sherdil.rules.gap
import app.sherdil.rules.hostile
import app.sherdil.rules.length
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.random.Random

/** Before the armoury door, and behind it. */
private val DOORSTEP = Vec2(54.3, 91.2)
private val INSIDE = Vec2(54.3, 93.5)

private const val NEAR = 2.0
private val HESITATES = ticks(4)

/** The eyes of a man who stands, and the back of one who crouches, above the ground. */
private const val STANDING = 1.6
private const val CROUCHING = 0.9

/** A way to play the night, one tick of controls after another. */
typealias Plan = suspend SequenceScope<Input>.(Player) -> Unit

/** What a player knows: the map, the screen, his own body, and the men he sees or the light shows him. */
class Player(private val attempt: Attempt) {
    /** Nobody stands on the same spot or starts in the same second every night. The seed of the night decides, so a night can be played again. */
    private val chance = Random(attempt.world.seed)

    /** How many ticks he looks round before he sets out. */
    val hesitates = chance.nextInt(HESITATES)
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
    val seed get() = world.seed
    val hint get() = world.healHint != null
    val heals get() = world.soldier.action is Action.Heal
    val shots get() = world.events.any { it is app.sherdil.rules.Event.Shot }
    /** Whoever runs away is no danger any more. */
    val enemies: List<Foe> get() = world.visible.mapNotNull { id -> world.foes.find { it.id == id } }.filter { it.hp > 0.0 && !it.leaving }
    val nearest get() = enemies.minByOrNull { distance(it.pos, at) }
    fun lies(item: Long) = world.items.any { it.id == item }

    /**
     * The nearest place behind a piece of cover he can see that hides both his shoulders from there.
     * The gap in the wall of the hut is its stair, not cover.
     */
    fun shelter(from: Vec2) = world.cover.filter { sees(it.shape) }.flatMap { behind(it.shape, from) }.filter { spot ->
        val side = towards(from, spot).let { Vec2(-it.y, it.x) } * BODY_RADIUS
        coverInReach(world, spot) != null && spot in world.size && spot !in HUT &&
            listOf(spot + side, spot - side).none { lineOfSight(world, from, STANDING, it, CROUCHING) } && findPath(grid, at, spot) != null
    }.minByOrNull { distance(it, at) }

    /** The sight ends just before the piece, or the piece itself would be in the way. */
    private fun sees(shape: Shape): Boolean {
        val edge = shape.nearestTo(at)
        return lineOfSight(world, at, STANDING, edge + towards(edge, at) * 0.1, CROUCHING)
    }

    /** Near the end that is nearest to him, and behind the middle. */
    private fun behind(shape: Shape, from: Vec2) = when (shape) {
        is Shape.Circle -> listOf(Vec2(shape.x, shape.y))
        is Shape.Box -> listOf(shape.nearestTo(at), Vec2(shape.x + shape.w / 2, shape.y + shape.h / 2))
    }.mapNotNull { inside -> (0..100).map { inside + towards(from, inside) * (it * 0.1) }.find { shape.gap(it) >= 0.5 } }

    /** Somewhere within 2 m of this place where he can stand, and on the same side of the same cover if it has any. */
    fun near(place: Vec2): Vec2 {
        fun cover(at: Vec2) = coverInReach(world, at)?.let { it.piece.id to it.front }
        return List(200) { place + Vec2(chance.nextDouble(-NEAR, NEAR), chance.nextDouble(-NEAR, NEAR)) }
            .find { distance(it, place) <= NEAR && grid.clear(it, it) && cover(it) == cover(place) && findPath(grid, at, it) != null } ?: place
    }

    /** The corners on the way there. When something shuts the way, it is the armoury door, and he opens it by walking into it. */
    fun way(to: Vec2): List<Vec2> {
        findPath(grid, at, to)?.let { return it.points.drop(1) + to }
        return findPath(grid, at, DOORSTEP)?.points.orEmpty().drop(1) + INSIDE + to
    }
}

private fun Shape.nearestTo(at: Vec2) = when (this) {
    is Shape.Box -> Vec2(at.x.coerceIn(x, x + w), at.y.coerceIn(y, y + h))
    is Shape.Circle -> Vec2(x, y).let { if (distance(it, at) <= r) at else it + towards(it, at) * r }
}

private fun towards(from: Vec2, to: Vec2): Vec2 {
    val way = to - from
    return if (way.length < 1e-9) way else Vec2(way.x / way.length, way.y / way.length)
}

/** How far a man who has time pushes the stick. He walks. */
private const val STROLL = 0.5

/** Goes there corner by corner, at a run unless the pace says otherwise. The stick eases off for the last step. */
suspend fun SequenceScope<Input>.go(me: Player, to: Vec2, stance: Stance = Stance.STAND, holdFire: Boolean = false, pace: Double = 1.0, after: () -> Unit = {}, until: () -> Boolean = { false }) {
    for (corner in me.way(to)) for (tick in 1..900) {
        if (distance(me.at, corner) < 0.15 || until()) break
        val push = towards(me.at, corner)
        val ease = minOf(pace, distance(me.at, corner) * 5)
        yield(Input(mx = push.x * ease, my = push.y * ease, stance = stance, holdFire = holdFire))
        after()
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
private val YARD = Vec2(84.0, 108.0)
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

/** The rifle that was lost beside the rock in the yard, and the rounds for it there and in the trench. */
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
    go(me, me.near(places[0]))
    while (me.playing && me.screen.step is Step.Defend) {
        val now = me.screen.hutHealth ?: 100.0
        quiet = if (me.enemies.isEmpty()) quiet + 1 else 0
        if (now < health && quiet > 15) {
            place = (place + 1) % places.size
            go(me, me.near(places[place])) { me.enemies.any { distance(it.pos, me.at) < 40.0 } && quiet > 0 }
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
    go(me, me.near(YARD))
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
    go(me, me.near(TRENCH))
    while (me.screen.step is Step.Plant) yield(Input())
    hold(me, listOf(TRENCH, Vec2(74.0, 105.0), Vec2(103.0, 107.0)))
    finish(me)
}

/** Waits in the middle of the yard and runs straight at every man he sees. */
val charges: Plan = { me ->
    go(me, ARMOURY)
    equip(me)
    place(me)
    go(me, me.near(YARD))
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
 * Someone who has looked at the map before, but not played well yet. He walks the quiet way behind the snowbank and
 * lets the guards live. He takes the vest, the bandages, the rounds and the devices. He places one device, waits until the
 * attack begins, and thinks of the second one after the first shots.
 */
val knowsTheMap: Plan = { me ->
    go(me, Vec2(45.0, 125.0), holdFire = true, pace = STROLL)
    go(me, Vec2(47.0, 105.5), Stance.CROUCH, holdFire = true, pace = STROLL)
    go(me, Vec2(47.0, 90.8), Stance.CROUCH, holdFire = true, pace = STROLL)
    for ((id, at) in listOf(thing(301), thing(306), thing(303), thing(304))) fetch(me, id, at)
    for ((_, at) in ROUNDS) go(me, at)
    go(me, SPOTS[0].at)
    work(me, SPOTS[0].id) { me.screen.spots[0] != SpotState.EMPTY }
    go(me, me.near(TRENCH))
    firstFight(me) { me.screen.step !is Step.Plant }
    val shots = me.seconds + 40
    firstFight(me) { me.seconds > shots }
    go(me, SPOTS[1].at)
    work(me, SPOTS[1].id) { me.screen.spots[1] != SpotState.EMPTY }
    var place = 0
    val places = listOf(TRENCH, Vec2(74.0, 105.0), Vec2(103.0, 107.0))
    while (me.playing && me.screen.step is Step.Defend) {
        go(me, me.near(places[place++ % places.size]))
        // When the bar of the hut falls and he sees nobody from here, he looks from somewhere else.
        val hut = me.screen.hutHealth ?: 0.0
        firstFight(me) { me.screen.hutHealth.let { it == null || it < hut && me.enemies.isEmpty() } }
    }
    finish(me)
}

/** So long after he last saw someone he leaves his cover again. */
private val CALM = ticks(3)
private val SPOT_IDS = SPOTS.map { it.id }
private val HUT = (chowki7().steps[2] as Step.Defend).hut.walls

/** The middle of each side of the hut, a step from the wall, in the order in which someone walks round it. */
private val SIDES = with(HUT) { listOf(Vec2(x + w + 1.5, y + h / 2), Vec2(x + w / 2, y + h + 1.5), Vec2(x - 1.5, y + h / 2), Vec2(x + w / 2, y - 1.5)) }

/**
 * Someone on the first night. He knows only the text, the marker, the bars and what he sees. He looks at them after every tick of his.
 * A hit makes him take the nearest cover he can see, after the time he needs to react.
 * He goes to the trench when the screen sends him there. The text keeps him there, and only the falling bar of the
 * hut calls him away. The two of them differ in where they look then.
 */
class Beginner(private val me: Player, private val heals: Boolean = false) {
    private val rng = app.sherdil.rules.Rng(me.seed * 6007 + 11)
    /** MEASURING: 0.35 to 0.7 s, drawn anew at every hit and for every man he notices. */
    private var react = draw()
    private fun draw() = 11 + rng.below(11)
    private var hinted = -1
    private var healWait = 0
    private var healing = false
    private var health = me.health
    private var sinceHit = Int.MAX_VALUE / 2
    private var sinceSeen = Int.MAX_VALUE / 2
    private var danger: Vec2? = null
    private var hiding = false

    /** Where he took cover last. He stays there until something calls him away. */
    private var cover: Vec2? = null

    private suspend fun SequenceScope<Input>.act(input: Input) {
        yield(input)
        notice()
        if (heals) bandage()
    }

    /** MEASURING: he notices the button 1.0 to 2.5 s after it began to pulse, presses it for one tick and stays behind his cover for the 4 s. */
    private suspend fun SequenceScope<Input>.bandage() {
        if (healing) return
        if (!me.hint) { hinted = -1; return }
        if (hinted < 0) { hinted = 0; healWait = 30 + rng.below(46) }
        if (hinted++ < healWait) return
        healing = true
        yield(Input(heal = true, aad = true)); notice()
        while (me.playing && me.heals) { yield(Input(aad = true, holdFire = true)); notice() }
        healing = false; hinted = -1
    }

    private fun foeCameBack() = sinceSeen > react && me.enemies.any { it.hostile }

    private fun notice() {
        val hit = me.health < health && sinceHit > react
        if (hit || sinceHit > react + DOWN && foeCameBack()) react = draw()
        sinceHit = if (hit) 0 else sinceHit + 1
        health = me.health
        // Nobody hides from a man with his hands up.
        val foe = me.enemies.filter { it.hostile }.minByOrNull { distance(it.pos, me.at) }
        foe?.let { danger = it.pos }
        sinceSeen = if (foe != null) 0 else sinceSeen + 1
    }

    /** Runs there, but gives up when he is hit on the way or the run has lost its sense. */
    private suspend fun SequenceScope<Input>.run(to: Vec2, until: () -> Boolean = { false }) {
        go(me, to, until = until, after = ::notice)
    }

    /** Fights where he stands, and from cover once he has been hit. It ends when he is not in danger any more. */
    private suspend fun SequenceScope<Input>.fight() {
        if (sinceHit == react) {
            me.shelter(danger ?: me.at)?.let {
                run(it)
                cover = it
            }
            hiding = true
        }
        val empty = me.rounds == 0 && !me.reloading
        if (empty && me.spare == 0 && me.other == null && me.lies(PISTOL.first)) {
            // He saw it in the armoury, with its rounds beside it.
            hiding = false
            run(PISTOL_ROUNDS.second)
            run(PISTOL.second)
            act(Input())
            act(Input(take = PISTOL.first))
        }
        val duck = hiding && (me.reloading || empty || sinceHit in react..<react + DOWN)
        act(Input(aad = duck, reload = empty && me.spare > 0, swap = me.other.takeIf { empty && me.spare == 0 }))
        if (sinceSeen > CALM && sinceHit > react + DOWN) hiding = false
    }

    private val inTrouble get() = hiding || sinceHit <= react

    /** Goes on with what he wants to do as soon as nobody hurts him. */
    private suspend fun SequenceScope<Input>.reach(to: Vec2, until: () -> Boolean = { false }) {
        while (me.playing && !until() && distance(me.at, to) > 0.2) if (inTrouble) fight() else run(to) { until() || inTrouble }
    }

    private suspend fun SequenceScope<Input>.take(item: Long, at: Vec2) {
        while (me.playing && me.lies(item)) {
            reach(at)
            act(Input())
            act(Input(take = item))
            act(Input())
        }
    }

    /** Follows the marker from one open mark to the next. */
    private suspend fun SequenceScope<Input>.plant(devices: Int) {
        while (me.playing && me.screen.spots.count { it != SpotState.EMPTY } < devices) {
            val mark = me.screen.target ?: break
            reach(mark)
            if (inTrouble) fight() else act(Input(take = me.screen.button?.takeIf { it in SPOT_IDS }))
        }
    }

    /**
     * Places this many devices at first, and the rest only when the clock stands at zero for them.
     * Defends the place he was sent to, or else the nearest of these, and goes on to the next one when the hut suffers and he sees nobody.
     */
    suspend fun SequenceScope<Input>.play(places: List<Vec2>, devices: Int = SPOTS.size, comesBack: Boolean = true, quiet: Boolean = false) {
        reach(checkNotNull(me.screen.target)) { me.screen.step !is Step.Reach }
        // The text names a jacket, bandages, rounds and two claymores, and all of them lie here.
        for ((id, at) in listOf(thing(301), thing(306), thing(303), thing(304))) take(id, at)
        for ((_, at) in ROUNDS) reach(at)
        plant(devices)
        val nearest = places.indices.minBy { distance(places[it], me.at) }
        // Whoever forgets a device is sent to its mark, but goes to the trench all the same.
        val sent = me.screen.target.takeIf { me.screen.word == Word.TRENCH } ?: TRENCH.takeIf { devices < SPOTS.size }
        sent?.let { reach(it) }
        val posts = (listOfNotNull(sent) + places.drop(nearest) + places.take(nearest)).map(me::near)
        cover = null
        var post = 0
        var hut = 100.0
        var still = 0
        while (me.playing && (me.screen.step is Step.Plant || me.screen.step is Step.Defend)) {
            still = if (me.shots || sinceSeen == 0) 0 else still + 1
            if (comesBack && me.screen.word == Word.CLOCK_WAITS && (!quiet || still >= 150)) { plant(SPOTS.size); if (quiet) cover = null }
            val now = me.screen.hutHealth ?: 100.0
            // The bar of the hut falls and he sees nobody from here, so he looks from the next place.
            if (now < hut && sinceSeen > react) {
                post = (post + 1) % posts.size
                cover = null
                hut = 0.0
            }
            val place = cover ?: posts[post]
            if (distance(me.at, place) <= 0.2 || inTrouble) fight() else reach(place)
            if (distance(me.at, place) <= 0.2) hut = now
        }
        while (me.playing && me.screen.step is Step.Collect) {
            me.screen.target?.let { reach(it) }
            act(Input(take = me.screen.button))
            act(Input())
        }
        reach(STAIR_FOOT)
        finish(me)
    }
}

/** When the hut suffers he goes back to the two marks. */
val beginnerByTheMarks: Plan = { me -> with(Beginner(me)) { play(SPOTS.map { it.at }) } }

/** When the hut suffers he goes to stand beside it. */
val beginnerByTheHut: Plan = { me -> with(Beginner(me)) { play(SIDES) } }

/** He places one device, stays in the trench, and reads that a mark is still open when the clock stands at zero. */
val beginnerWhoForgets: Plan = { me -> with(Beginner(me)) { play(SPOTS.map { it.at }, devices = 1) } }

/** The same, but nothing ever makes him leave the trench for the second mark. */
val beginnerWhoNeverComesBack: Plan = { me -> with(Beginner(me)) { play(SPOTS.map { it.at }, devices = 1, comesBack = false) } }

/** MEASURING: the same as beginnerByTheMarks but he answers the heal button. */
val beginnerHeals: Plan = { me -> with(Beginner(me, heals = true)) { play(SPOTS.map { it.at }) } }
val beginnerForgetsQuiet: Plan = { me -> with(Beginner(me)) { play(SPOTS.map { it.at }, devices = 1, quiet = true) } }
val beginnerNoDevice: Plan = { me -> with(Beginner(me)) { play(SPOTS.map { it.at }, devices = 0, comesBack = false) } }

package app.sherdil.rules

import kotlin.math.PI

/** A test player. It reads the world and answers with one tick of controls. */
typealias Pilot = (World) -> Input

/** Asks for nothing. */
val idle: Pilot = { Input() }

/** Holds each input from its tick until the next entry. */
fun script(vararg entries: Pair<Long, Input>): Pilot {
    // The sort is stable, so the later of two entries at one tick stays last and wins.
    val timeline = entries.sortedBy { it.first }
    return { world -> timeline.lastOrNull { it.first <= world.tick }?.second ?: Input() }
}

/** New random controls every second, from the pilot's own seed. */
fun randomPilot(seed: Long): Pilot {
    val rng = Rng(seed)
    var second = -1L
    var input = Input()
    return { world ->
        if (world.tick / TICKS_PER_SECOND != second) {
            second = world.tick / TICKS_PER_SECOND
            input = Input(
                mx = rng.between(-1.0, 1.0),
                my = rng.between(-1.0, 1.0),
                sprint = rng.next() < 0.5,
                stance = rng.pick(listOf(null) + Stance.entries),
                holdFire = rng.next() < 0.5,
                tap = rng.pick(listOf(null) + world.foes.map { it.id }),
                mode = rng.pick(listOf(null) + FireMode.entries),
                swap = rng.pick(listOf(null) + Slot.entries),
                reload = rng.next() < 0.5,
                drop = rng.next() < 0.1,
                take = rng.pick(listOf(null) + world.items.map { it.id }),
                aad = rng.next() < 0.5,
                blind = rng.next() < 0.5,
                roll = rng.next() < 0.1,
                climb = rng.next() < 0.1,
                tie = rng.next() < 0.1,
                dropPack = rng.pick(listOf(null) + world.soldier.bag.map { it.itemId } + Calibre.entries.map { plainRounds(it).id })
                    ?.let { DropPack(it, 1 + (rng.next() * 30).toInt()) },
                heal = rng.next() < 0.1,
            )
        }
        input
    }
}

/**
 * Taps whoever aims, or else the nearest foe, walks up to him until the gun is at its best and the light
 * is good enough, and keeps it loaded.
 * He turns to the pistol when the long gun has nothing left.
 */
val fighter: Pilot = { world ->
    val soldier = world.soldier
    val gun = soldier.gun
    val foe = world.foes.filter { it.hostile }.minWithOrNull(compareBy({ !it.aiming }, { distance(soldier.pos, it.pos) }))
    if (gun == null || foe == null) Input()
    else {
        val way = foe.pos - soldier.pos
        val near = minOf(gun.weapon.bestRange, sightLimit(world, gun.weapon, foe.pos))
        val step = if (way.length > near) way * (1 / way.length) else Vec2(0.0, 0.0)
        val spent = gun.weapon.calibre?.let { soldier.ammo[it] } == 0
        // A tap on a man he cannot see yet would be lost, because only a new press counts.
        val tap = foe.id.takeIf { it in world.visible }
        Input(mx = step.x, my = step.y, tap = tap, swap = if (gun.rounds == 0 && spent) Slot.SIDE else null, reload = gun.rounds == 0)
    }
}

/** Hides for a second, looks and shoots for two, hides again, and rolls away to the west. */
val coverDrill: Pilot = script(
    0L to Input(aad = true),
    1L * TICKS_PER_SECOND to Input(),
    3L * TICKS_PER_SECOND to Input(aad = true),
    4L * TICKS_PER_SECOND to Input(mx = -1.0, roll = true),
    4L * TICKS_PER_SECOND + 1 to Input(),
)

/** The figure of eight in metres, and how many points mark each of its two circles. */
private const val LOOP_RADIUS = 8.0
private const val LOOP_POINTS = 24
private const val POINT_REACH = 0.5

/**
 * Runs a circle to the west and one to the east of where the run began, then rests there.
 * It needs about 16 m free to the west and east, and 8 m to the north and south.
 */
fun figureEight(): Pilot {
    var start = Vec2(0.0, 0.0)
    var point = 0
    return { world ->
        val at = world.soldier.pos
        if (world.tick == 0L || point == 0) {
            start = at
            point = 1
        }
        while (point <= 2 * LOOP_POINTS && distance(at, start + loopPoint(point)) <= POINT_REACH) point++
        if (point > 2 * LOOP_POINTS) Input() else {
            val way = start + loopPoint(point) - at
            Input(mx = way.x / way.length, my = way.y / way.length)
        }
    }
}

private fun loopPoint(point: Int): Vec2 {
    val angle = point * 2 * PI / LOOP_POINTS
    val side = if (point <= LOOP_POINTS) -1 else 1
    return Vec2(side * LOOP_RADIUS * (1 - StrictMath.cos(angle)), LOOP_RADIUS * StrictMath.sin(angle))
}

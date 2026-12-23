package app.sherdil.rules

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min

private const val MOST_BLOOM = 0.6

/** A gun steadies after this many shot intervals without a shot. */
private const val CALM_INTERVALS = 1.5

/** A round that misses lands this far from the target, in metres. */
private const val MISS_NEAR = 0.5
private const val MISS_FAR = 2.0

/** The soldier holds his fire when a civilian or a prisoner is this close to the line, which runs on this far behind the target. */
private const val PROTECTED_ROOM = 1.0
private const val LINE_BEYOND = 3.0

/** One tick of steadying, for a gun whose trigger nobody touches. */
fun recover(gun: Gun) {
    if (gun.weapon.rpm == 0.0 || gun.bloom <= 0.0) return
    gun.bloomIdleTicks++
    // Compare whole ticks, so rounding never moves the start of recovery.
    if (gun.bloomIdleTicks * gun.weapon.rpm < CALM_INTERVALS * 60 * TICKS_PER_SECOND) return
    gun.bloom = max(0.0, gun.bloom - gun.weapon.bloomRecovery * DT)
}

/** A burst cut short still owes its whole pause, counted from its last round. Otherwise tapping would beat the authored rate. */
private fun cutBurst(gun: Gun) {
    if (gun.burstShots == 0) return
    gun.burstShots = 0
    gun.cooldown += gun.weapon.burstPause - 60 / gun.weapon.rpm
}

/** One tick of the trigger, which also steadies the gun. It calls shot for each round that leaves, and stops when shot answers false. */
fun trigger(gun: Gun, held: Boolean, shot: () -> Boolean = { true }): Int {
    val weapon = gun.weapon
    recover(gun)
    gun.cooldown -= DT
    if (!held || weapon.rpm == 0.0) {
        cutBurst(gun)
        gun.cooldown = max(0.0, gun.cooldown)
        return 0
    }
    var fired = 0
    // A round due exactly at the end of this tick belongs to the next one.
    while (gun.cooldown < -1e-12) {
        fired++
        if (weapon.bloom > 0.0) {
            gun.bloom = min(MOST_BLOOM, gun.bloom + weapon.bloom)
            gun.bloomIdleTicks = 0
        }
        if (gun.mode == FireMode.BURST) gun.burstShots++
        if (gun.mode == FireMode.SINGLE || gun.burstShots >= weapon.burstRounds) {
            gun.burstShots = 0
            gun.cooldown += weapon.burstPause
        } else gun.cooldown += 60 / weapon.rpm
        if (!shot()) break
    }
    gun.cooldown = max(0.0, gun.cooldown)
    return fired
}

private fun chooseMode(world: World, gun: Gun) {
    val mode = world.controls.mode ?: return
    if (mode == gun.mode || mode !in gun.weapon.modes) return
    gun.mode = mode
    cutBurst(gun)
}

/**
 * The kind of man he must not shoot at who stands too near this line, or null when it is clear. A man behind the gun does not
 * count. Behind begins past a right angle to the line.
 */
internal fun protectedInLine(world: World, from: Vec2, to: Vec2): Holding? {
    val metres = distance(from, to)
    val end = if (metres == 0.0) to else to + (to - from) * (LINE_BEYOND / metres)
    val ahead = to - from
    fun near(at: Vec2) = ahead.x * (at.x - from.x) + ahead.y * (at.y - from.y) >= 0.0 && distanceToLine(at, from, end) <= PROTECTED_ROOM + HAIR
    return when {
        world.civilians.any { near(it.pos) } -> Holding.CIVILIAN
        world.foes.any { it.surrendered && it.hp > 0.0 && near(it.pos) } || world.tied.any(::near) -> Holding.PRISONER
        else -> null
    }
}

/** The soldier fires by himself: at the target he has, once he is steady, when the chance is good enough. */
internal fun fire(world: World) {
    val weapon = world.soldier.gun?.weapon
    fireWhen(world, weapon?.fireAt ?: 0.0, weapon?.sight?.limit ?: 0.0)
}

/**
 * One tick of his guns, with the chance he waits for and the farthest target by day. The range tool asks for other numbers
 * here, so its trials pass every check of the game. Blind fire keeps the numbers of the gun.
 */
fun fireWhen(world: World, fireAt: Double, limit: Double) {
    val soldier = world.soldier
    soldier.holding = null
    soldier.gun?.let { chooseMode(world, it) }
    settle(world)
    for (slot in Slot.entries) if (slot != soldier.hand) soldier[slot]?.let(::recover)
    val gun = soldier.gun ?: return
    if (blindFire(world, gun)) return
    val foe = if (world.controls.holdFire || gun.rounds <= 0 || soldier.hp <= 0.0 || !soldier.ready) null
    else soldier.aim.target?.let(world::foe)?.takeIf {
        it.hostile && it.id in world.visible && distance(soldier.pos, it.pos) <= limit * world.clearness(it.pos)
    }
    val aim = if (foe == null) 0.0 else aimChance(world, soldier, foe, gun.weapon, gun.bloom, range = gun.range)
    if (foe == null || aim <= 0.0 || aim < fireAt) {
        soldier.holding = lostInTheDark(world, gun, fireAt, limit)
        trigger(gun, held = false)
        return
    }
    // The two differ only for a man who peeks, so nobody else is looked at twice.
    val chance = if (foe.posture == Posture.PEEK) hitChance(world, soldier, foe, gun.weapon, gun.bloom, range = gun.range) else aim
    fireOn(world, gun, soldier, foe, chance)
}

/**
 * Why he does not shoot at a man whom he sees and would shoot by day, or null when there is none. With a target he would shoot in
 * the light he needs no reason, and a tapped man is the only one he waits for. Blind fire looks for a man of its own, so neither
 * counts there. Of several reasons the first in Holding counts.
 */
private fun lostInTheDark(world: World, gun: Gun, fireAt: Double, limit: Double): Holding? {
    val soldier = world.soldier
    if (world.weather == Weather.CLEAR || world.controls.holdFire || gun.rounds <= 0 || soldier.hp <= 0.0 || !soldier.actionAllowsAim) return null
    val shooter = if (soldier.goesDown) blindShooter(world) ?: return null else soldier
    val target = soldier.aim.target?.takeIf { shooter === soldier }?.let(world::foe)
    val chosen = target != null && soldier.aim.tapped != null
    if (target != null && !chosen && wouldShoot(world, target, gun)) return null
    var why: Holding? = null
    for (foe in if (chosen) listOf(target) else world.foes) {
        val metres = distance(shooter.pos, foe.pos)
        if (!foe.hostile || metres > limit || metres <= limit * world.clearness(foe.pos)) continue
        if (aimChance(world, shooter, foe, gun.weapon, gun.bloom, soldier.gait, gun.range) < fireAt || !canSee(world, shooter, foe)) continue
        val reason = protectedInLine(world, shooter.pos, foe.pos) ?: Holding.TOO_DARK
        why = why?.let { minOf(it, reason) } ?: reason
    }
    // His own target may stand in the light, and then only somebody in the line keeps him from firing at that man.
    val blocked = target?.takeIf { aimChance(world, soldier, it, gun.weapon, gait = Gait.STILL, range = gun.range) >= gun.weapon.fireAt }
        ?.let { protectedInLine(world, soldier.pos, it.pos) }
    return why?.let { minOf(it, blocked ?: it) }
}

/**
 * Fires as fast as the gun allows, unless a civilian or a prisoner is in the way. The shooter is the soldier, or a stand-in where he
 * holds his gun out of cover.
 */
internal fun fireOn(world: World, gun: Gun, shooter: Soldier, foe: Foe, chance: Double) {
    val inTheWay = protectedInLine(world, shooter.pos, foe.pos)
    if (inTheWay != null) {
        world.soldier.holding = inTheWay
        trigger(gun, held = false)
        return
    }
    trigger(gun, held = true) {
        cancelReload(world)
        val wasLow = gun.low
        gun.rounds--
        shootAt(world, shooter, gun.weapon, foe, chance, gun)
        if (gun.low && !wasLow && !gun.warned) {
            gun.warned = true
            world.events += Event.LowMagazine(gun.weapon, gun.rounds)
        }
        if (gun.rounds == 0) {
            gun.burstShots = 0
            world.events += Event.Dry(gun.weapon)
        }
        gun.rounds > 0 && foe.hostile
    }
}

/** Sends one round. It draws once for accuracy, twice more for where a miss lands, and once for the head when it reaches him. */
fun shootAt(world: World, shooter: Body, weapon: Weapon, target: Body, chance: Double, gun: Gun? = null) {
    val from = shooter.pos
    val to = target.pos
    world.events += Event.Shot(shooter.id, weapon, from, to, target.id, flash = gun?.suppressed != true)
    world.events += Event.Noise(shooter.id, from, gun?.noise ?: weapon.noise, shooter.raised, height = shooter.eyes - shooter.raised)
    val damage = damageAt(weapon, distance(from, to) / (gun?.range ?: 1.0), heightFactor(world, shooter, target))
    // A round that has lost all its force falls short, however well it was aimed.
    val wide = world.rng.next() >= chance || damage <= 0.0
    var end = to
    if (wide) {
        val aside = forward(world.rng.next() * 2 * PI)
        end = to + aside * world.rng.between(MISS_NEAR, MISS_FAR)
        // Such a round lands so near his man that it keeps half a metre from everybody who is not already touching the gun. Close up
        // it lands nearer still, or it would turn too far aside and reach somebody beside or behind him.
        if (shooter is Soldier && protectedInLine(world, from, end) != null) end = to + aside * min(MISS_NEAR, distance(from, to) / 2)
    }
    val path = bulletPath(world, shooter, target, weapon.penetration, end)
    // Cover takes the whole round, wide or not and however far it flew. The path is already known, so even the round that breaks it is slowed.
    for (piece in path.crossed) damageCover(world, piece.id, weapon.damage)
    if (wide || path.blocked) {
        val at = path.stoppedAt?.let { between(from, end, it) } ?: end
        world.events += Event.Miss(shooter.id, weapon, target.id, at)
        world.events += Event.Impact(at, path.stoppedBy?.kind?.material)
        return
    }
    val head = world.rng.next() < headChance(shooter, weapon)
    val cause = if (weapon.type == WeaponClass.LAUNCHER) Cause.BLAST else Cause.BULLET
    applyHit(world, Hit(target.id, damage, cause, from, shooter.id, weapon, gun?.serial, head, path.scale))
}

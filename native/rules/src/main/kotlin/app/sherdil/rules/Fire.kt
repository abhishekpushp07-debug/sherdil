package app.sherdil.rules

import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

private const val MOST_BLOOM = 0.6

/** A gun steadies after this many shot intervals without a shot. */
private const val CALM_INTERVALS = 1.5
private const val LOW_MAGAZINE = 0.25

/** A round that misses lands this far from the target, in metres. */
private const val MISS_NEAR = 0.5
private const val MISS_FAR = 2.0

internal fun recover(gun: Gun) {
    if (gun.weapon.rpm == 0.0 || gun.bloom <= 0.0) return
    gun.bloomIdleTicks++
    // Compare whole ticks, so rounding never moves the start of recovery.
    if (gun.bloomIdleTicks * gun.weapon.rpm < CALM_INTERVALS * 60 * TICKS_PER_SECOND) return
    gun.bloom = max(0.0, gun.bloom - gun.weapon.bloomRecovery * DT)
}

/** One tick of the trigger. It calls shot for each round that leaves, and stops when shot answers false. */
internal fun trigger(gun: Gun, held: Boolean, shot: () -> Boolean = { true }): Int {
    val weapon = gun.weapon
    recover(gun)
    gun.cooldown -= DT
    if (!held || weapon.rpm == 0.0) {
        gun.cooldown = max(0.0, gun.cooldown)
        gun.burstShots = 0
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
    gun.burstShots = 0
    gun.cooldown = 0.0
}

/** The soldier fires by himself: at the target he has, once he is steady, when the chance is good enough. */
internal fun fire(world: World) {
    val soldier = world.soldier
    soldier.gun?.let { chooseMode(world, it) }
    settle(world)
    val gun = soldier.gun ?: return
    if (blindFire(world, gun)) return
    val foe = if (world.controls.holdFire || gun.rounds <= 0 || soldier.hp <= 0.0 || !soldier.ready) null
    else soldier.aim.target?.let(world::foe)?.takeIf {
        it.hostile && it.id in world.visible && distance(soldier.pos, it.pos) <= gun.weapon.sight.limit
    }
    val chance = if (foe == null) 0.0 else hitChance(world, soldier, foe, gun.weapon, gun.bloom)
    if (foe == null || chance <= 0.0 || chance < gun.weapon.fireAt) {
        trigger(gun, held = false)
        return
    }
    fireOn(world, gun, soldier, foe, chance)
}

/** Fires as fast as the gun allows. The shooter is the soldier, or a stand-in where he holds his gun out of cover. */
internal fun fireOn(world: World, gun: Gun, shooter: Soldier, foe: Foe, chance: Double) {
    val low = floor(gun.weapon.magazine * LOW_MAGAZINE).toInt()
    trigger(gun, held = true) {
        cancelReload(world)
        gun.rounds--
        shootAt(world, shooter, gun.weapon, foe, chance)
        if (gun.weapon.magazine > 1 && gun.rounds == low) world.events += Event.LowMagazine(gun.weapon, low)
        if (gun.rounds == 0) {
            gun.burstShots = 0
            world.events += Event.Dry(gun.weapon)
        }
        gun.rounds > 0 && foe.hostile
    }
}

/** Sends one round. It draws once for accuracy, twice more for where a miss lands, and once for the head when it reaches him. */
fun shootAt(world: World, shooter: Body, weapon: Weapon, target: Body, chance: Double) {
    val from = shooter.pos
    val to = target.pos
    world.events += Event.Shot(shooter.id, weapon, from, to, target.id)
    world.events += Event.Noise(shooter.id, from, weapon.noise)
    if (world.rng.next() >= chance) {
        val angle = world.rng.next() * 2 * PI
        val at = to + forward(angle) * world.rng.between(MISS_NEAR, MISS_FAR)
        world.events += Event.Miss(shooter.id, weapon, target.id, at)
        world.events += Event.Impact(at, material = null)
        return
    }
    val path = bulletPath(world, from, shooter.eyes, to, target.eyes, weapon.penetration)
    if (path.stoppedAt != null) {
        val at = between(from, to, path.stoppedAt)
        world.events += Event.Miss(shooter.id, weapon, target.id, at)
        world.events += Event.Impact(at, path.crossed.last().kind.material)
        return
    }
    val head = world.rng.next() < headChance(shooter, weapon)
    val damage = weapon.damage * path.scale
    target.hp = max(0.0, target.hp - damage)
    world.events += Event.Hit(shooter.id, target.id, to, damage, Cause.BULLET, from, weapon, gun = null, head)
    if (target.hp > 0.0) return
    world.events += Event.Kill(shooter.id, weapon, target.id, to)
    forget(world, target.id)
}

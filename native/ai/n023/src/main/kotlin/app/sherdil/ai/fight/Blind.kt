package app.sherdil.ai.fight

import app.sherdil.rules.Cause
import app.sherdil.rules.CoverMaterial
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Guard
import app.sherdil.rules.Gun
import app.sherdil.rules.Hit
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.between
import app.sherdil.rules.bulletPath
import app.sherdil.rules.damageAt
import app.sherdil.rules.damageCover
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.forward
import app.sherdil.rules.guard
import app.sherdil.rules.headChance
import app.sherdil.rules.heightFactor
import app.sherdil.rules.hitChance
import app.sherdil.rules.insideArc
import app.sherdil.rules.lets
import app.sherdil.rules.plus
import app.sherdil.rules.times
import app.sherdil.rules.tuned
import kotlin.math.PI
import kotlin.math.abs

/** The Shot just before this in the same tick was fired blind, at the last place he knew. */
data class BlindShot(val who: Long, val at: Vec2) : Event

private const val BLIND = 0.15

/** He sprays one place, so only someone this close to it can be hit. */
private const val HIT_METRES = 1.0

/** A round that misses lands this far away, as in the rules. */
private const val MISS_NEAR = 0.5
private const val MISS_FAR = 2.0

/**
 * Orders one blind burst at the last place this man knew. He fires it the next time he rises, warns first as always, and
 * drops it once he sees the soldier. The squad can order again. Answers false when he is not in a fight.
 */
fun fireBlind(world: World, foe: Foe): Boolean {
    val fighter = Fighting.of(world)[foe]
    if (fighter.plan == null) return false
    fighter.blind = true
    return true
}

/** Someone who stands openly at the old place, as high as he saw him there. */
private fun standIn(world: World, foe: Foe, at: Vec2) = Soldier(world.soldier.id, at, world.soldier.hp).also {
    it.raised = Fighting.of(world).fighters[foe.id]?.above?.takeIf { above -> distance(above.at, at) <= HIT_METRES }?.raised ?: 0.0
}

/** His chance to hit someone who still stands openly at the old place. Zero when he cannot even see that place. */
internal fun blindChance(world: World, foe: Foe, gun: Gun, at: Vec2): Double =
    hitChance(world, foe, standIn(world, foe, at), gun.weapon, gun.bloom) *
        tuned(foe.kind, world.options.difficulty).skill * BLIND * steadiness(world, foe)

/** One round at the old place. It always draws four numbers, so nothing gives away where the soldier really is. */
internal fun blindRound(world: World, foe: Foe, gun: Gun, at: Vec2) {
    val weapon = gun.weapon
    val soldier = world.soldier
    val good = world.rng.next() < blindChance(world, foe, gun, at)
    val angle = world.rng.next() * 2 * PI
    val miss = at + forward(angle) * world.rng.between(MISS_NEAR, MISS_FAR)
    val head = world.rng.next() < headChance(foe, weapon)
    world.events += Event.Shot(foe.id, weapon, foe.pos, at, soldier.id)
    world.events += BlindShot(foe.id, at)
    world.events += Event.Noise(foe.id, foe.pos, weapon.noise, foe.raised, height = foe.eyes - foe.raised)

    fun land(place: Vec2, material: CoverMaterial?) {
        world.events += Event.Miss(foe.id, weapon, soldier.id, place)
        world.events += Event.Impact(place, material)
    }
    val old = standIn(world, foe, at)
    val near = distance(soldier.pos, at) <= HIT_METRES && abs(soldier.raised - old.raised) < FLOOR_METRES && soldier.hp > 0.0
    val there = if (near) soldier else old
    val end = there.pos
    val damage = damageAt(weapon, distance(foe.pos, end), heightFactor(world, foe, there))
    if (!good || damage <= 0.0) {
        val wide = bulletPath(world, foe, there, weapon.penetration, miss)
        return land(wide.stoppedAt?.let { between(foe.pos, miss, it) } ?: miss, wide.stoppedBy?.kind?.material)
    }
    val path = bulletPath(world, foe, there, weapon.penetration)
    for (piece in path.crossed) damageCover(world, piece.id, weapon.damage)
    val stop = path.stoppedAt
    when {
        // The ground stops a round without any piece of cover.
        stop != null -> land(between(foe.pos, end, stop), path.stoppedBy?.kind?.material)
        !near -> land(at, null)
        isShut(world, soldier, foe.pos) -> land(end, null)
        else -> applyHit(world, Hit(soldier.id, damage, Cause.BULLET, foe.pos, foe.id, weapon, gun.serial, head, path.scale))
    }
}

/** Nothing comes round the edge of hard cover behind which the soldier ducks. */
private fun isShut(world: World, soldier: Soldier, from: Vec2): Boolean {
    val piece = world.cover.find { it.id == soldier.shelter?.cover } ?: return false
    return soldier.guard == Guard.DUCKED && insideArc(world, soldier, from) && !piece.kind.material.lets(Score.RIFLE)
}

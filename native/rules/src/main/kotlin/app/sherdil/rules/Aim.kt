package app.sherdil.rules

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

/** The numbers of docs/v2/ACCURACY.md that belong to no single weapon. */
internal object Accuracy {
    /** What is left at the weapon's greatest range, and how far past it a lucky round still counts. */
    const val AT_MAX_RANGE = 0.35
    const val BEYOND_MAX = 0.15
    const val LEAST = 0.02
    const val MOST = 0.95
    const val RUNNING = 0.5

    const val CROSSING = 0.8
    const val PRONE = 0.7
    const val PEEKING = 0.5
    const val CROSSING_SPEED = 1.0
    const val SHIELD_HALF_ANGLE = PI / 3
}

/** Foes within the same five metres count as equally near. */
private const val BAND = 5.0

/** Once somebody he must spare has stood before his target this long, he takes another. Before that it is only a person who walks past. */
private const val COVERED_TICKS = TICKS_PER_SECOND / 2

/** A chosen foe stays chosen until he has been hidden this long. */
val TAPPED_HIDDEN_TICKS = 2 * TICKS_PER_SECOND

/** High ground stretches every distance by the boost. */
fun rangeFactor(weapon: Weapon, metres: Double, boost: Double = 1.0): Double {
    val best = weapon.bestRange + weapon.bestRange * (boost - 1)
    if (metres <= best) return 1.0
    // The cutoff grows before the boost, so the exact edge still counts.
    if (metres > (weapon.maxRange + weapon.maxRange * Accuracy.BEYOND_MAX) * boost) return 0.0
    val most = weapon.maxRange + weapon.maxRange * (boost - 1)
    if (metres >= most) return Accuracy.AT_MAX_RANGE
    return 1 - (1 - Accuracy.AT_MAX_RANGE) * (metres - best) / (most - best)
}

fun moveFactor(weapon: Weapon, gait: Gait) = when (gait) {
    Gait.STILL -> 1.0
    Gait.WALK -> weapon.moving
    Gait.RUN -> weapon.moving * Accuracy.RUNNING
    Gait.SPRINT -> 0.0
}

/** How much of the target there is to hit: 1 in the open, less when he peeks, lies or crosses, 0 behind cover. */
fun targetFactor(world: World, shooter: Body, target: Body) = targetFactor(world, shooter, target, peeking = Accuracy.PEEKING)

/** Without a number for peeking, a man who peeks counts for whatever else he does. */
private fun targetFactor(world: World, shooter: Body, target: Body, peeking: Double?): Double {
    if (!lineOfSight(world, shooter, target)) return 0.0
    // Whatever hides the shooter from his target also stops his own shot. On a slope that can happen to a standing man too.
    if (!lineOfSight(world, target, shooter)) return 0.0
    if (shooter is Soldier && shelterFactor(world, shooter, target) == 0.0) return 0.0
    if (target is Soldier) {
        if (target.action is Action.Roll) return 1 - Player.ROLL_DODGE
        // High up and slow, he is no harder to hit from the side than a man who stands still.
        if (target.action is Action.Climb) return 1.0
        shelterFactor(world, target, shooter)?.let { if (it == 0.0 || peeking != null) return it }
    }
    val toShooter = shooter.pos - target.pos
    if (target is Foe) {
        if (target.posture == Posture.SHIELD && toShooter.length > 0.0 &&
            abs(turn(target.heading, headingOf(toShooter))) <= Accuracy.SHIELD_HALF_ANGLE
        ) return 0.0
        if (target.posture == Posture.PEEK && peeking != null) return peeking
    }
    if (target.stance == Stance.PRONE) return Accuracy.PRONE
    val going = target.velocity
    if (going.length <= Accuracy.CROSSING_SPEED) return 1.0
    val across = abs(toShooter.x * going.y - toShooter.y * going.x)
    val along = abs(toShooter.x * going.x + toShooter.y * going.y)
    return if (across > along) Accuracy.CROSSING else 1.0
}

/** Reloading round by round leaves the gun ready between rounds. */
internal val Soldier.actionAllowsAim get() = action == null || action is Action.Reload && gun?.weapon?.feed == Feed.PER_ROUND

/** The rule of docs/v2/ACCURACY.md. Range is what the parts of the gun leave of its ranges. A shot that can hit at all has between 2 and 95 in a hundred. */
fun hitChance(
    world: World, shooter: Body, target: Body, weapon: Weapon, bloom: Double = 0.0,
    gait: Gait = (shooter as? Soldier)?.gait ?: Gait.STILL, range: Double = 1.0,
) = chance(world, shooter, target, weapon, bloom, gait, range, peeking = Accuracy.PEEKING)

/** What decides whether his aim is good enough to fire. A man who peeks is worth a shot although half of them miss. */
fun aimChance(
    world: World, shooter: Body, target: Body, weapon: Weapon, bloom: Double = 0.0,
    gait: Gait = (shooter as? Soldier)?.gait ?: Gait.STILL, range: Double = 1.0,
) = chance(world, shooter, target, weapon, bloom, gait, range, peeking = null)

private fun chance(
    world: World, shooter: Body, target: Body, weapon: Weapon, bloom: Double, gait: Gait, range: Double, peeking: Double?,
): Double {
    if (shooter is Soldier && !shooter.actionAllowsAim) return 0.0
    val high = heightFactor(world, shooter, target)
    val steady = reach(shooter, target, weapon, gait, high, range)
    if (steady <= 0.0) return 0.0
    val seen = targetFactor(world, shooter, target, peeking)
    if (seen <= 0.0) return 0.0
    val chance = weapon.accuracy * high * steady * shooter.stance.row.accuracy * (1 - bloom) * seen
    return chance.coerceIn(Accuracy.LEAST, Accuracy.MOST)
}

/** What movement and range leave of a shot. 0 when nobody can hit from there, whatever the target does. */
private fun reach(shooter: Body, target: Body, weapon: Weapon, gait: Gait, high: Double, range: Double) =
    moveFactor(weapon, gait) * rangeFactor(weapon, distance(shooter.pos, target.pos) / range, high)

/** Someone the soldier may shoot. */
val Foe.hostile get() = hp > 0.0 && !surrendered

/** Above 0 when a comes before b, below 0 when he comes after, and 0 when only a look at them can tell. */
private fun urgency(a: Foe, bandA: Double, b: Foe, bandB: Double, current: Long?): Int {
    if (a.aiming != b.aiming) return if (a.aiming) 1 else -1
    if (a.id == current || b.id == current) return if (a.id == current) 1 else -1
    return bandB.compareTo(bandA)
}

private fun covered(world: World, foe: Foe?, shooter: Soldier = world.soldier) = foe != null && protectedInLine(world, shooter.pos, foe.pos) != null

/**
 * Whether he would fire at this man if he stood still: the chance is good enough and nobody he must spare is in the line. For the
 * man he already has, somebody who has only just walked into the line does not count. He holds his fire all the same. The shooter is
 * the soldier, or a stand-in where he holds his gun out of cover.
 */
internal fun wouldShoot(world: World, foe: Foe, gun: Gun, current: Long? = null, shooter: Soldier = world.soldier) =
    aimChance(world, shooter, foe, gun.weapon, gait = Gait.STILL, range = gun.range) >= gun.weapon.fireAt &&
        (foe.id == current && world.soldier.aim.coveredTicks < COVERED_TICKS || !covered(world, foe, shooter))

/**
 * First the men he would shoot. Among those, and among the rest, first whoever aims at him, then the foe he already has, then the
 * nearest, then the most exposed, then the lowest id. It can also tell whom he would choose with another weapon in his hand.
 */
fun bestTarget(world: World, gun: Gun? = world.soldier.gun, current: Long? = world.soldier.aim.target): Long? {
    val soldier = world.soldier
    val weapon = gun?.weapon ?: return null
    if (soldier.hp <= 0.0 || !soldier.actionAllowsAim) return null
    var best: Foe? = null
    var bestBand = 0.0
    var bestOpen = 0.0
    var bestShot = false
    for (id in world.visible) {
        val foe = world.foe(id)?.takeIf { it.hostile } ?: continue
        val metres = distance(soldier.pos, foe.pos)
        if (metres > sightLimit(world, weapon, foe.pos)) continue
        val band = floor(metres / BAND)
        // Sight costs far more than the rest, so with somebody to shoot he looks only at a man who would come first or level.
        val order = if (best == null) 1 else urgency(foe, band, best, bestBand, current)
        if (bestShot && order < 0) continue
        if (reach(soldier, foe, weapon, soldier.gait, heightFactor(world, soldier, foe), gun.range) <= 0.0) continue
        val open = targetFactor(world, soldier, foe)
        if (open <= 0.0) continue
        val shot = wouldShoot(world, foe, gun, current)
        if (bestShot && !shot) continue
        val level = order == 0 && best != null && (open < bestOpen || open == bestOpen && foe.id > best.id)
        if (shot == bestShot && (order < 0 || level)) continue
        best = foe
        bestShot = shot
        bestBand = band
        bestOpen = open
    }
    return best?.id
}

/**
 * While his gun settles on a man he would shoot, nobody takes that man's place by coming first in the order. Otherwise men who aim
 * by turns would keep a slow gun silent for ever. Once it has settled he has had his chance to fire, and the order counts again.
 * A man in the nearest band is too dangerous to wait for. Five metres is what the order itself calls nearest, so no other number is needed.
 */
private fun settlesOnAnother(world: World, best: Long): Boolean {
    val aim = world.soldier.aim
    val gun = world.soldier.gun
    if (aim.settle == 0 || gun == null || aim.target == best) return false
    val current = aim.target?.let(world::foe) ?: return false
    if (!current.hostile || current.id !in world.visible || distance(world.soldier.pos, world.foe(best)!!.pos) < BAND) return false
    return distance(world.soldier.pos, current.pos) <= sightLimit(world, gun.weapon, current.pos) && wouldShoot(world, current, gun, current.id)
}

internal fun chooseTarget(world: World) {
    val aim = world.soldier.aim
    val tap = world.controls.tap
    if (tap != null && tap != world.lastControls.tap && tap in world.visible && world.foe(tap)?.hostile == true) {
        aim.tapped = tap
        stopHealing(world)
    }
    val chosen = aim.tapped?.let(world::foe)
    if (chosen != null && chosen.hostile) {
        if (chosen.id in world.visible) aim.tappedHiddenTicks = 0 else aim.tappedHiddenTicks++
        if (aim.tappedHiddenTicks < TAPPED_HIDDEN_TICKS) {
            aim.target = chosen.id
            aim.watched = null
            rememberPlace(world, chosen.id)
            return
        }
    }
    aim.tapped = null
    aim.tappedHiddenTicks = 0
    // A magazine or healing keeps him from aiming, so until it is over he only watches the man he aimed at last.
    val watching = world.soldier.healing || world.soldier.action is Action.Reload && !world.soldier.actionAllowsAim
    val watched = (aim.target ?: aim.watched)?.takeIf { watching }?.let(world::foe)?.takeIf { it.hostile }
    aim.watched = watched?.id
    val before = aim.target
    aim.coveredTicks = if (covered(world, before?.let(world::foe))) minOf(aim.coveredTicks + 1, COVERED_TICKS) else 0
    val best = bestTarget(world)
    if (best == null || !settlesOnAnother(world, best)) aim.target = best
    // The half second is only for a man whom he has had clear before him, so a new one starts without it.
    if (aim.target != before) aim.coveredTicks = COVERED_TICKS
    rememberPlace(world, aim.target ?: aim.watched)
}

/** While he sees the man he faces he remembers the place, so a man who hides at any moment is not followed through a wall. */
private fun rememberPlace(world: World, faced: Long?) {
    val aim = world.soldier.aim
    if (faced == null) aim.seenAt = null else if (faced in world.visible) aim.seenAt = world.foe(faced)?.pos
}

/**
 * He faces the man he aims at, or watches while he reloads, so he can walk sideways or backwards. Of a man out of sight he knows
 * only the last place.
 * A roll, a climb, a sprint and a duck each have their own front.
 */
internal fun faceTarget(world: World) {
    val soldier = world.soldier
    if (soldier.gait == Gait.SPRINT || soldier.goesDown || soldier.action is Action.Roll || soldier.action is Action.Climb) return
    val target = (soldier.aim.target ?: soldier.aim.watched)?.let(world::foe) ?: return faceStick(world)
    val at = soldier.aim.seenAt ?: target.pos
    if (at != soldier.pos) soldier.heading = headingOf(at - soldier.pos)
}

private val Soldier.canSettle get() = gun != null && !handsBusy && actionAllowsAim && !goesDown

/** Counts down before the first shot at a new target or from a new gun. Busy hands start it again. */
internal fun settle(world: World) {
    val soldier = world.soldier
    val aim = soldier.aim
    val gun = soldier.gun
    if (gun == null || aim.target == null || !soldier.canSettle) {
        aim.unsettle()
        return
    }
    if (aim.settledOn != aim.target || aim.settledGun != gun.serial) {
        aim.settledOn = aim.target
        aim.settledGun = gun.serial
        aim.settle = ceil(gun.weapon.settle / DT).toInt()
    }
    if (aim.settle > 0) aim.settle--
}

val Soldier.ready: Boolean get() {
    val gun = gun ?: return false
    return aim.target != null && aim.settledOn == aim.target && aim.settledGun == gun.serial && aim.settle == 0 &&
        canSettle && (action == null || gun.rounds > 0)
}

/** Someone who is dead or gone can no longer be aimed at. */
internal fun forget(world: World, id: Long) {
    val aim = world.soldier.aim
    if ((aim.target ?: aim.watched) == id) aim.seenAt = null
    if (aim.target == id) {
        aim.target = null
        aim.unsettle()
    }
    if (aim.tapped == id) aim.tapped = null
    if (aim.watched == id) aim.watched = null
    world.visible -= id
}

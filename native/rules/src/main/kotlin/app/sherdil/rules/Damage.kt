package app.sherdil.rules

import kotlin.math.min

/** How much worse a hit is to the head, before the helmet. From docs/v2/ACCURACY.md. */
const val HEAD_DAMAGE = 2.2

/** The way a hit hurts. It decides what protects against it. */
enum class Cause { BULLET, BLAST, FALL, BLADE }

/**
 * Harm on its way to one person. It is fixed when the round leaves or the blast goes off,
 * so nothing that happens afterwards can change who gets the credit.
 */
data class Hit(
    val target: Long,
    /** After range loss, and before cover, difficulty, the head and armour. Only applyHit applies difficulty, never the caller. */
    val damage: Double,
    val cause: Cause,
    /** The muzzle, or the centre of a blast rather than whoever threw it. */
    val from: Vec2,
    /** Whoever caused it, even if he has died or left since. Null for a fall. */
    val by: Long?,
    /** Null when no weapon of the table did it, as with a grenade. */
    val weapon: Weapon? = null,
    /** The serial of the gun that fired. */
    val gun: Long? = null,
    val head: Boolean = false,
    /** What is left of the damage after the cover it crossed. */
    val scale: Double = 1.0,
)

/** What a round still does this far away. It fades as accuracy does, and high ground stretches the distance by the boost. */
fun damageAt(weapon: Weapon, metres: Double, boost: Double = 1.0) = weapon.damage * rangeFactor(weapon, metres, boost)

/** The chance that a hit is to the head. A shooter who stands still behind a real scope picks his spot. */
fun headChance(shooter: Body, weapon: Weapon): Double {
    val still = if (shooter is Soldier) shooter.gait == Gait.STILL else shooter.velocity.length == 0.0
    val scoped = weapon.type == WeaponClass.DMR || weapon.type == WeaponClass.SNIPER
    return if (still && scoped) weapon.headChance * 2 else weapon.headChance
}

/** Only a level 3 helmet without a scratch can stop a .338 round that would have killed. */
private fun canSave(worn: Armour?, hit: Hit) =
    hit.head && hit.cause == Cause.BULLET && hit.weapon?.calibre == Calibre.MM86 && worn == ArmourLevel.THREE.newHelmet()

/**
 * Bullets and blades are aimed, so they never hurt a man's own side, and the soldier's never hurt whoever gave up.
 * A blast or a fall does not choose, and the game makes the thrower answer for it.
 */
private fun spared(world: World, target: Body, hit: Hit): Boolean {
    if (hit.by == null || hit.cause != Cause.BULLET && hit.cause != Cause.BLADE) return false
    val bySoldier = hit.by == world.soldier.id
    val sameSide = bySoldier == target is Soldier
    return sameSide || bySoldier && target is Foe && target.surrendered
}

/**
 * The only way anyone loses health, so explosions must come through here too. A hit on someone dead or gone, or with no
 * real damage, changes nothing. Neither does a hit on a civilian: he has no health, and this looks only for fighters.
 */
fun applyHit(world: World, hit: Hit) {
    val target = if (hit.target == world.soldier.id) world.soldier else world.foe(hit.target) ?: return
    if (spared(world, target, hit)) return
    // The attacker is not looked up, because a grenade can land after its thrower has died or gone.
    val byFoe = hit.by != null && hit.by != world.soldier.id
    val difficulty = if (byFoe && target is Soldier) world.options.difficulty.damage else 1.0
    val force = hit.damage * hit.scale * difficulty * if (hit.head) HEAD_DAMAGE else 1.0
    // The damage is checked as well, because two negative numbers make a positive force.
    if (target.hp <= 0.0 || !positive(hit.damage) || !positive(force)) return
    // A blast or a blade meets armour as a bullet does. Nothing worn softens a fall.
    val piece = if (hit.head) ArmourPiece.HELMET else ArmourPiece.VEST
    val worn = if (hit.cause == Cause.FALL) null else target[piece]
    val absorbed = if (worn == null) 0.0 else min(worn.left, force * worn.level.share)
    val before = target.hp
    val rest = before - (force - absorbed)
    val kills = rest < DUST
    // The helmet gives its life for his. It leaves him at most one point, and never more than he had.
    val saved = kills && canSave(worn, hit)
    target.hp = when {
        saved -> min(before, 1.0)
        kills -> 0.0
        else -> rest
    }
    if (target is Soldier) target.lowestHp = min(target.lowestHp, target.hp)
    world.events += Event.Hit(
        hit.by, target.id, target.pos, before - target.hp, hit.cause, hit.from, hit.weapon, hit.gun, hit.head,
    )
    if (target is Soldier) stopHealing(world)
    if (worn != null) {
        target[piece] = if (saved) null else worn.after(absorbed)
        if (target[piece] == null) world.events += Event.ArmourBroken(target.id, piece)
    }
    if (target.hp > 0.0) return
    val kill = Event.Kill(hit.by, target.id, target.pos, hit.cause, hit.from, hit.weapon, hit.gun, hit.head)
    world.events += kill
    if (target is Soldier) world.death = kill
    forget(world, target.id)
}

/** The only way the living gain health. It stops at the limit, never lowers whoever is above it, and never brings back the dead. */
fun heal(body: Body, amount: Double, limit: Double) {
    val hurt = body.hp > 0.0 && body.hp < limit
    if (hurt && positive(amount)) body.hp = min(limit, body.hp + amount)
}

/** The only way back for a soldier who is down. His next death must have its own cause, so the old record goes. */
fun revive(world: World, health: Double) {
    if (world.soldier.hp > 0.0 || !positive(health)) return
    world.soldier.hp = min(Player.HP, health)
    world.death = null
}

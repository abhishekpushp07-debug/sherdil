package app.sherdil.rules

import kotlin.math.max
import kotlin.math.min

/** The way a hit hurts. It decides what protects against it. */
enum class Cause { BULLET, BLAST, FALL, BLADE }

/**
 * Harm on its way to one person. It is fixed when the round leaves or the blast goes off,
 * so nothing that happens afterwards can change who gets the credit.
 */
data class Hit(
    val target: Long,
    /** After range loss, and before cover, difficulty, the head and armour. */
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

/** The only way anyone loses health. A hit on someone dead or gone, or with no real damage, changes nothing. */
fun applyHit(world: World, hit: Hit) {
    val target = if (hit.target == world.soldier.id) world.soldier else world.foe(hit.target) ?: return
    val force = hit.damage * hit.scale
    // The damage is checked as well, because two negative numbers make a positive force.
    if (target.hp <= 0.0 || !positive(hit.damage) || !positive(force)) return
    // Blasts and blades strike the body. Nothing worn softens a fall, and a vest does not cover the head.
    val worn = if (hit.cause == Cause.FALL || hit.head) null else target.vest
    val absorbed = if (worn == null) 0.0 else min(worn.left, force * worn.level.share)
    val before = target.hp
    target.hp = max(0.0, before - (force - absorbed))
    world.events += Event.Hit(
        hit.by, target.id, target.pos, before - target.hp, hit.cause, hit.from, hit.weapon, hit.gun, hit.head,
    )
    if (worn != null) {
        target.vest = worn.after(absorbed)
        if (target.vest == null) world.events += Event.ArmourBroken(target.id, ArmourPiece.VEST)
    }
    if (target.hp > 0.0) return
    world.events += Event.Kill(hit.by, hit.weapon, target.id, target.pos)
    forget(world, target.id)
}

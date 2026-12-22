package app.sherdil.rules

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
    TODO("N010.04 takes the first hit")
}

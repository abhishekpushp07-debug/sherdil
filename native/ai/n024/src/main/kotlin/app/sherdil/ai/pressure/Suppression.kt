package app.sherdil.ai.pressure

import app.sherdil.ai.minds.mindOf
import app.sherdil.rules.Body
import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.Gun
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.bulletPath
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.min

/** A round passing this close to a man is near him, in metres. */
private const val NEAR = 1.5

/** What one round adds, and the value from which a man stays down. */
private const val ROUND = 0.2
private const val PINNED = 0.6
private const val DRAIN_SECONDS = 2.0

/** The accuracy one round costs the soldier, and the most he can lose, as in Fire.kt. */
private const val SHAKE = 0.05
private const val MOST_BLOOM = 0.6

/** A belt gun counts double. */
private fun weight(weapon: Weapon) = if (weapon == Weapon.LMG) 2 else 1

/** How suppressed a man was after the last near round, and the first tick after it. */
internal data class Strain(val value: Double, val since: Long)

/** From 0 for a calm man to 1. It is empty two seconds after the last near round. */
fun suppression(world: World, who: Long): Double {
    val strain = Pressure.of(world).strains[who] ?: return 0.0
    return strain.value * fade((world.tick - strain.since).toDouble() / TICKS_PER_SECOND)
}

/** What is left of a fright after some seconds. */
private fun fade(seconds: Double) = 1 - (seconds / DRAIN_SECONDS).coerceIn(0.0, 1.0)

fun pinned(world: World, who: Long) = suppression(world, who) >= PINNED

/** Rounds close by keep a man from turning fast, so he is easier to flank. */
internal fun slowPinned(world: World) {
    for (foe in world.foes) if (pinned(world, foe.id)) mindOf(world, foe).pinned = true
}

/** Only rounds from the other side frighten a man. The soldier's aim shakes as well. */
internal fun suppress(world: World) {
    val soldier = world.soldier
    for ((who, shot) in nearRounds(world)) {
        if ((who == soldier.id) == (shot.who == soldier.id)) continue
        val value = min(1.0, suppression(world, who) + ROUND * weight(shot.weapon))
        Pressure.of(world).strains[who] = Strain(value, world.tick + 1)
        if (who != soldier.id) continue
        soldier.gun?.let { shake(it, SHAKE * weight(shot.weapon)) }
        world.events += Suppressed(value, turn(soldier.heading, headingOf(shot.from - soldier.pos)))
    }
}

/**
 * It does not restart the wait before the gun steadies, or a slow gun would stay silent as long as someone fires past it.
 * A gun with no rate of fire never steadies, so it does not shake.
 */
private fun shake(gun: Gun, bloom: Double) {
    if (gun.weapon.rpm == 0.0) return
    gun.bloom = min(MOST_BLOOM, gun.bloom + bloom)
}

/** One round that passed close to one man. */
data class NearRound(val who: Long, val shot: Event.Shot)

/**
 * The soldier felt a round pass. Strength is all his suppression after that round, so a screen shows the newest or the darkest
 * event and never adds them up. Bearing is the shooter's from where he faces, positive to the right.
 */
data class Suppressed(val strength: Double, val bearing: Double) : Event

/** Every round of this tick beside every living man it passed, whoever fired it. */
fun nearRounds(world: World): List<NearRound> {
    if (world.events.none { it is Event.Shot }) return emptyList()
    val near = mutableListOf<NearRound>()
    var shot: Event.Shot? = null
    fun end(at: Vec2) {
        val done = shot ?: return
        shot = null
        fun check(man: Body) {
            if (man.id != done.who && man.hp > 0.0 && metresToLine(man.pos, done.from, at) <= NEAR) near += NearRound(man.id, done)
        }
        check(world.soldier)
        world.foes.forEach(::check)
    }
    // A round at a man who died a moment before brings no hit. It ends where he was.
    fun endWithoutHit() = shot?.let { end(strayEnd(world, it, it.to)) }
    for (event in world.events) when (event) {
        is Event.Shot -> {
            endWithoutHit()
            shot = event
        }
        // A blast hits as well, but it is no round.
        is Event.Hit -> if (event.cause == Cause.BULLET && event.who == shot?.who) end(event.at)
        is Event.Impact -> shot?.let { end(if (event.material == null) strayEnd(world, it, event.at) else event.at) }
        else -> {}
    }
    endWithoutHit()
    return near
}

private fun World.body(id: Long): Body? = if (id == soldier.id) soldier else foe(id)

/** A stray round lands beside its target without a look at the cover on its way, so the first piece that stops it is found here. */
private fun strayEnd(world: World, shot: Event.Shot, landing: Vec2): Vec2 {
    val shooter = world.body(shot.who) ?: return landing
    val target = world.body(shot.target) ?: return landing
    val stop = bulletPath(world, shot.from, shooter.eyes, landing, target.eyes, shot.weapon.penetration).stoppedAt ?: return landing
    return between(shot.from, landing, stop)
}

private fun metresToLine(point: Vec2, from: Vec2, to: Vec2): Double {
    val line = to - from
    val way = point - from
    val square = line.x * line.x + line.y * line.y
    if (square == 0.0) return distance(point, from)
    return distance(point, between(from, to, ((way.x * line.x + way.y * line.y) / square).coerceIn(0.0, 1.0)))
}

/** How dark each edge of the screen is, from 0 to 1. */
data class EdgeShade(val top: Double, val right: Double, val bottom: Double, val left: Double)

/** The edge towards the shooter darkens most. Strength and bearing are those of Suppressed, and age is the seconds since then. */
fun edgeShade(strength: Double, bearing: Double, age: Double): EdgeShade {
    val dark = strength.coerceIn(0.0, 1.0) * fade(age)
    val side = Math.floorMod(StrictMath.round(bearing / (PI / 2)), 4)
    fun shade(edge: Int) = dark * if (edge == side) 0.6 else 0.2
    return EdgeShade(top = shade(0), right = shade(1), bottom = shade(2), left = shade(3))
}

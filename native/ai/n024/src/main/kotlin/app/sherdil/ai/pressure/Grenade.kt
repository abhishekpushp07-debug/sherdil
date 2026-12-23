package app.sherdil.ai.pressure

import app.sherdil.rules.Body
import app.sherdil.rules.Cause
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Hit
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.between
import app.sherdil.rules.bulletPath
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.math.sqrt

/** The frag row of design2/throwables.json. */
internal object Frag {
    const val DAMAGE = 150.0
    const val RADIUS = 6.0
    const val FUSE_SECONDS = 3.5
    const val NOISE = 150.0
}

private const val FUSE_TICKS = (Frag.FUSE_SECONDS * TICKS_PER_SECOND).toLong()
private const val FLIGHT_TICKS = 9L * TICKS_PER_SECOND / 10
private const val BEEP_TICKS = TICKS_PER_SECOND / 2L

/** How far a throw may land from where it was aimed, in metres. */
internal const val SCATTER = 1.5
private const val SCATTER_TRIES = 20

/** Metres above the floor, so a low wall shelters a man who ducks. */
private const val BLAST_HEIGHT = 0.3
private const val BLAST_PENETRATION = 2

/** One live grenade, whoever threw it. The tick it left the hand decides everything that follows. Raised is the height of the floor it lands on. */
data class Grenade(val by: Long, val from: Vec2, val landing: Vec2, val thrownTick: Long, val raised: Double = 0.0) {
    /** Where it is in the air or on the ground. */
    fun at(tick: Long) = between(from, landing, ((tick - thrownTick).toDouble() / FLIGHT_TICKS).coerceIn(0.0, 1.0))

    internal fun digest(into: Digest) = with(into) {
        add(by)
        add(from)
        add(landing)
        add(thrownTick)
        addRaised(raised)
    }
}

/** A grenade is on its way. The circle on the floor is where it will burst, and it shows from the moment of the throw. */
data class Danger(val by: Long, val at: Vec2, val radius: Double, val thrownTick: Long, val raised: Double = 0.0) : Event

data class Beep(val at: Vec2) : Event

/** The one event of each explosion. It comes before the hits it causes. */
data class Exploded(val by: Long, val at: Vec2, val radius: Double, val thrownTick: Long, val raised: Double = 0.0) : Event

/** Throws a grenade at a place, each end on a floor so high. It lands close by, on the map and outside every piece of cover. */
fun throwGrenade(world: World, by: Long, from: Vec2, target: Vec2, fromRaised: Double = 0.0, raised: Double = 0.0) {
    val landing = scatter(world, from, fromRaised, target, raised)
    release(world, Grenade(by, from, landing, world.tick, world.lies(landing, raised)))
}

/** A grenade falls at someone's feet, with the same fuse and the same warning. */
internal fun dropGrenade(world: World, by: Long, at: Vec2, raised: Double = 0.0) =
    release(world, Grenade(by, at, at, world.tick, world.lies(at, raised)))

private fun release(world: World, grenade: Grenade) {
    Pressure.of(world).live += grenade
    world.events += Danger(grenade.by, grenade.landing, Frag.RADIUS, grenade.thrownTick, grenade.raised)
}

/** Where someone stood is always free, so the target itself will do when nothing else is found. */
private fun scatter(world: World, from: Vec2, fromRaised: Double, target: Vec2, raised: Double): Vec2 {
    repeat(SCATTER_TRIES) {
        // The root spreads the landings evenly over the circle.
        val at = target + forward(world.rng.next() * 2 * PI) * (SCATTER * sqrt(world.rng.next()))
        if (at in world.size && world.cover.none { at in it.shape } && canFly(world, from, fromRaised, at, world.lies(at, raised))) return at
    }
    return target
}

internal fun burnFuses(world: World) {
    val live = Pressure.of(world).live
    for (grenade in live) {
        val age = world.tick - grenade.thrownTick
        if (age == FUSE_TICKS) explode(world, grenade)
        else if (age > 0 && age % BEEP_TICKS == 0L) world.events += Beep(grenade.at(world.tick))
    }
    live.removeAll { world.tick - it.thrownTick >= FUSE_TICKS }
}

private fun explode(world: World, grenade: Grenade) {
    val centre = grenade.landing
    world.events += Exploded(grenade.by, centre, Frag.RADIUS, grenade.thrownTick, grenade.raised)
    world.events += Event.Noise(grenade.by, centre, Frag.NOISE, grenade.raised)
    fun strike(man: Body) {
        // The height between the two floors counts like the distance on the map.
        val metres = StrictMath.hypot(distance(centre, man.pos), grenade.raised - world.lies(man.pos, man.raised))
        if (metres >= Frag.RADIUS || roofBetween(world, centre, grenade.raised + BLAST_HEIGHT, man.pos, man.eyes)) return
        // Floors, stone, sand, earth and steel stop it. Thin cover halves it, as it does a round.
        val scale = bulletPath(world, centre, grenade.raised + BLAST_HEIGHT, man.pos, man.eyes, BLAST_PENETRATION).scale
        applyHit(world, Hit(man.id, Frag.DAMAGE * (1 - metres / Frag.RADIUS), Cause.BLAST, centre, grenade.by, scale = scale))
    }
    strike(world.soldier)
    world.foes.forEach(::strike)
}

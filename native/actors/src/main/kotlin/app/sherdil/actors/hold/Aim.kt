package app.sherdil.actors.hold

import app.sherdil.actors.rig.mix
import app.sherdil.rules.World
import app.sherdil.rules.distance
import kotlin.math.abs
import kotlin.math.atan2
import app.sherdil.rules.turn as shortWay

/** Where the drawn gun points, in degrees: clockwise from north, and up. */
data class Aimed(val heading: Double, val pitch: Double)

/** The gun follows a new target by at most this many degrees in a tick, unless he has to fire sooner. */
private const val QUICKEST = 6.0

/** The gun is on the target this many ticks before the first shot, so he is seen to aim before he fires. */
private const val EARLY = 3

/**
 * The rules turn him to a new target in one tick. The drawn gun takes the time in which he settles, always the short way
 * round. Once he is steady it points exactly where the rules shoot.
 */
internal class DrawnAim {
    private var before: Aimed? = null
    private var now: Aimed? = null

    fun advance(world: World, shot: Boolean) {
        val soldier = world.soldier
        val target = soldier.aim.target?.let(world::foe)
        val pitch = if (target == null) 0.0 else {
            val at = soldier.aim.tappedAt ?: target.pos
            Math.toDegrees(atan2(world.terrain.height(at) - world.terrain.height(soldier.pos), distance(soldier.pos, at)))
        }
        val wanted = Aimed(Math.toDegrees(soldier.heading), pitch)
        val drawn = now
        before = drawn
        val settling = target != null && soldier.aim.settledOn == target.id
        now = when {
            drawn == null || shot -> wanted
            else -> {
                val left = if (settling) (soldier.aim.settle - EARLY + 1).coerceAtLeast(1) else Int.MAX_VALUE
                val aside = degrees(drawn.heading, wanted.heading)
                val up = wanted.pitch - drawn.pitch
                Aimed(drawn.heading + step(aside, left), drawn.pitch + step(up, left))
            }
        }
    }

    fun at(fraction: Double): Aimed? {
        val to = now ?: return null
        val from = before ?: return to
        return Aimed(from.heading + degrees(from.heading, to.heading) * fraction, mix(from.pitch, to.pitch, fraction))
    }

    private fun degrees(from: Double, to: Double) = Math.toDegrees(shortWay(Math.toRadians(from), Math.toRadians(to)))

    /** The part of the way he turns on this tick when he has so many ticks for the whole of it. */
    private fun step(way: Double, ticks: Int): Double {
        val most = maxOf(QUICKEST, abs(way) / ticks)
        return way.coerceIn(-most, most)
    }
}

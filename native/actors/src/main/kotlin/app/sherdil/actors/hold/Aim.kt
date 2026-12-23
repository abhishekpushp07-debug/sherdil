package app.sherdil.actors.hold

import app.sherdil.actors.rig.mix
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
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

    fun advance(world: World, shot: Event.Shot?) {
        val soldier = world.soldier
        val target = soldier.aim.target?.let(world::foe)
        // A round that kills has already cleared the target, so on its tick only the shot knows where he aimed.
        val wanted = when {
            shot != null -> world.line(soldier, shot.from, shot.to, world.foe(shot.target))
            target != null -> world.line(soldier, soldier.pos, soldier.aim.tappedAt ?: target.pos, target).copy(heading = Math.toDegrees(soldier.heading))
            else -> Aimed(Math.toDegrees(soldier.heading), 0.0)
        }
        val drawn = now
        before = drawn
        val settling = target != null && soldier.aim.settledOn == target.id
        now = when {
            drawn == null || shot != null -> wanted
            else -> {
                val left = if (settling) (soldier.aim.settle - EARLY + 1).coerceAtLeast(1) else Int.MAX_VALUE
                val aside = degrees(drawn.heading, wanted.heading)
                val up = wanted.pitch - drawn.pitch
                Aimed(drawn.heading + step(aside, left), drawn.pitch + step(up, left))
            }
        }
    }

    /** From his eyes to the eyes of the other, as the rules send a round. */
    private fun World.line(soldier: Soldier, from: Vec2, to: Vec2, at: Foe?): Aimed {
        val up = terrain.height(to) + (at?.eyes ?: soldier.eyes) - terrain.height(from) - soldier.eyes
        return Aimed(Math.toDegrees(headingOf(to - from)), Math.toDegrees(atan2(up, distance(from, to))))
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

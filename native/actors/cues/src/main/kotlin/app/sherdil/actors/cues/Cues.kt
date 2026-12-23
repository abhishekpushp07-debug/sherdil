package app.sherdil.actors.cues

import app.sherdil.actors.foe.Deed
import app.sherdil.actors.foe.Doing
import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Vec3
import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Acted
import app.sherdil.ai.minds.Mind
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.Pose
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.n026.Morale
import app.sherdil.ai.pressure.Yell
import app.sherdil.ai.senses.Sense
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.squads.Shout
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Stance
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.row
import kotlin.math.ceil
import kotlin.math.roundToInt

/** After the last shot of a burst the gun stays up for so many ticks. */
private const val LINGER = 3

/** A call and its sign take so many ticks. */
private const val SHOUT_TICKS = 36

/**
 * Tells the bodies what the enemies' minds are up to. It only reads the world. Every place it passes on is one that the man
 * himself believes in, so a picture never gives a hidden soldier away.
 */
class Cues {
    /** What one man announced or did last. Later ticks do not tell it again. */
    private class Memory {
        var told: Doing? = null
        var act: Act? = null
        var firesUntil = -1L

        /** The gun he fired last. Until then he has the one of his kind. */
        var gun: Weapon? = null
        var shout: Long? = null
        var now: Doing? = null
    }

    private val men = HashMap<Long, Memory>()
    private var tick = -1L

    /** What he does since the last finished tick. Null for a man nobody knows. */
    operator fun get(foe: Long): Doing? = men[foe]?.now

    /** Call once after every finished tick. The same tick again changes nothing, and before the first tick there is nothing to see. */
    fun observe(world: World) {
        if (world.tick == tick || world.tick == 0L) return
        if (world.tick != tick + 1) men.clear()
        tick = world.tick
        for (event in world.events) when (event) {
            is Tell -> man(event.who).run {
                act = event.act
                told = Doing(deedOf(event.act), tick, (event.seconds * TICKS_PER_SECOND).roundToInt(), weapon = null)
            }
            // A slow gun may not be ready yet when the warning is over. Then he waits for it on the sights.
            is Acted -> man(event.who).run { if (act?.let(::deedOf) == Deed.AIM) firesUntil = tick + LINGER + (gun?.pause ?: 0) }
            is Event.Shot -> man(event.who).run {
                gun = event.weapon
                firesUntil = tick + LINGER + if (event.weapon.burstRounds > 1) event.weapon.pause else 0
            }
            is Shout -> man(event.who).shout = tick
            is Yell -> man(event.who).shout = tick
            else -> {}
        }
        val minds = Minds.of(world)
        val senses = Senses.of(world)
        for (foe in world.foes) man(foe.id).run { now = next(world, foe, minds[foe], senses[foe]) }
        for ((id, left) in (world.parts[Morale.NAME] as? Morale)?.tied.orEmpty()) man(id).run {
            now = go(Deed.TIED, null).copy(place = Placement(Vec3(left.pos.x, world.terrain.height(left.pos), left.pos.y), left.heading))
        }
    }

    private fun man(id: Long) = men.getOrPut(id) { Memory() }

    private fun Memory.next(world: World, foe: Foe, mind: Mind, sense: Sense): Doing {
        if (foe.surrendered) return go(Deed.SURRENDER, null)
        val weapon = gun ?: foe.kind.weapon
        if (mind.out) return go(Deed.FLEE, weapon)
        val fires = foe.aiming || tick <= firesUntil
        if (!mind.telling && !fires) told = null
        val known = told
        if (known != null) return known.copy(target = if (known.deed == Deed.AIM || known.deed == Deed.THROW) target(world, mind, sense) else null, weapon = weapon)
        // A restored game knows that he warns, but not of what or for how long.
        if (fires) return go(Deed.AIM, weapon, target(world, mind, sense))
        shout?.let { if (tick - it < SHOUT_TICKS) return Doing(Deed.SHOUT, it, SHOUT_TICKS, weapon = weapon) }
        return go(
            when (mind.pose) {
                Pose.WARM -> Deed.WARM
                Pose.LIE -> Deed.LIE
                Pose.TALK -> Deed.TALK
                Pose.WORK -> Deed.WORK
                Pose.SIT -> Deed.SIT
                Pose.STAND, Pose.WALK, Pose.AIM, Pose.POINT, Pose.KNEEL -> Deed.WATCH
            },
            weapon,
            // Once he knows of the soldier he keeps his eyes on that place.
            if (mind.state is State.Combat || mind.state is State.Lost) target(world, mind, sense) else null,
        )
    }

    /** The same thing goes on since it began. */
    private fun Memory.go(deed: Deed, weapon: Weapon?, target: Vec3? = null): Doing {
        val since = now?.takeIf { it.deed == deed && it.ticks == null }?.from ?: tick
        return Doing(deed, since, null, target, weapon)
    }

    /** Where he believes the soldier is. A man he does not see stands there, as far as he knows. */
    private fun target(world: World, mind: Mind, sense: Sense): Vec3? {
        val state = mind.state
        val at = (state as? State.Combat)?.lastKnown ?: (state as? State.Lost)?.lastKnown ?: sense.clue ?: return null
        val seen = sense.seesNow && distance(at, world.soldier.pos) < SAME_PLACE
        return Vec3(at.x, world.terrain.height(at) + if (seen) world.soldier.eyes else Stance.STAND.row.eyes, at.y)
    }
}

/** Closer than this the place he knows is where the soldier he sees is. */
private const val SAME_PLACE = 0.5

/** Ticks from one round to the next. */
private val Weapon.pause get() = if (rpm > 0) ceil(60.0 / rpm * TICKS_PER_SECOND).toLong() else 0

private fun deedOf(act: Act) = when (act) {
    Act.SHOT, Act.BURST, Act.LONGBURST, Act.OPEN, Act.SHELL -> Deed.AIM
    Act.THROW -> Deed.THROW
    Act.CALL -> Deed.CALL
    Act.TURN, Act.RUSH, Act.ADVANCE, Act.DIVE, Act.PUSH -> Deed.WATCH
}

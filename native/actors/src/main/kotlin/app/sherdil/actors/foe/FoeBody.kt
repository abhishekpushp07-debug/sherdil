package app.sherdil.actors.foe

import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.walk.Walker
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times

/** A weapon and where it is in the world, in his hands or on the ground. */
class Carried(val weapon: Weapon, val frame: Frame)

/** One drawable moment of a foe. */
class FoeMoment(val pose: Pose, val placement: Placement, val gun: Carried?)

private const val WAYS = 8L

/** Draws one foe from what the finished ticks of the world show. It only reads the world. */
class FoeBody(val id: Long, private val seed: Long = 0) {
    private val walker = Walker(id, seed)
    private val living = Living(id, seed)
    private var known = false
    private var tick = 0L
    private var place = Vec2(0.0, 0.0)
    private var velocity = Vec2(0.0, 0.0)
    private var stance = Stance.STAND
    private var fall: Fall? = null
    private val yields = Yield(seed xor id)

    /** He has left the world, and what he did last must not go on. */
    private var gone = false

    /** The tick in which he died. Null when nobody saw it, and then he already lies still. */
    private var died: Long? = null

    /**
     * Call once after every finished tick. The same tick again changes nothing. What he is doing comes from the enemies' minds.
     * Without it he only shows what the rules know, and his gun points level where he faces.
     */
    fun observe(world: World, doing: Doing? = null) {
        val follows = known && world.tick == tick + 1
        val again = known && world.tick == tick
        val foe = world.foe(id)
        if (foe == null) {
            gone = true
            if (doing?.deed != Deed.TIED) return
            gone = false
            yields.tie(world, if (known && (follows || again)) sample(1.0) else null, doing.place)
            tick = world.tick
            return
        }
        gone = false
        tick = world.tick
        if (foe.hp <= 0) {
            if (fall == null) fall = fall(world, foe, doing, follows)
            yields.look(world)
            return
        }
        fall = null
        val last = if (follows && yields.turns(foe)) sample(1.0) else null
        known = true
        walker.observe(world)
        living.observe(world, foe, doing)
        yields.observe(world, foe, last, ::base)
        // Over a few ticks, so that one short step does not count for his whole speed.
        if (!again) velocity = if (follows) velocity * 0.5 + (foe.pos - place) * (0.5 / DT) else Vec2(0.0, 0.0)
        place = foe.pos
        stance = foe.stance
    }

    /** From here on the walk and the arms are never asked again: they would put him back on his feet. */
    private fun fall(world: World, foe: Foe, doing: Doing?, follows: Boolean): Fall {
        died = if (follows) world.tick else null
        if (!follows) {
            walker.observe(world)
            living.observe(world, foe, doing)
            velocity = Vec2(0.0, 0.0)
            stance = foe.stance
            known = true
            yields.observe(world, foe, null, ::base)
        }
        val kill = world.events.lastOrNull { it is Event.Kill && it.target == id } as Event.Kill?
        val yard = Yard(world.terrain::height, world.cover.toList(), world.size)
        val blow = kill?.let { Blow(it.from - it.at, it.head, it.cause) }
        val last = drawn(1.0)
        yields.dies(world, last)
        // Of a few ways to fall he takes the first that keeps clear of his gun, whether it lies there already or falls with him.
        val rests = yields.rests()
        val start = if (rests == null) last else FoeMoment(last.pose, last.placement, null)
        val ways = (0L until if (stance == Stance.PRONE) 1L else WAYS).asSequence().map { Fall(start, velocity, stance, blow, yard, (seed xor id) + it * 1009) }.map { it to it.at(it.seconds).let { end -> (rests ?: end.gun)?.let { gun -> roomBeside(gun, end) } ?: 1.0 } }
        return ways.firstOrNull { it.second > 0 }?.first ?: ways.maxBy { it.second }.first
    }

    private fun base(fraction: Double) = living.sample(fraction, walker.sample(fraction))
    private fun drawn(fraction: Double) = if (yields.shows) yields.sample(fraction) { base(fraction) } else base(fraction)

    /** A share of the way from the tick before to the last one. Null for a foe who was never in the world. */
    fun sample(fraction: Double): FoeMoment? = moment(if (gone) 1.0 else fraction)

    private fun moment(fraction: Double): FoeMoment? {
        val fall = fall ?: return if (known || yields.shows) drawn(fraction) else null
        val lies = fall.at(died?.let { (tick - it + fraction) * DT } ?: fall.seconds)
        return yields.lying(fraction)?.let { FoeMoment(lies.pose, lies.placement, it) } ?: lies
    }
}

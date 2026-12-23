package app.sherdil.actors.foe

import app.sherdil.actors.hold.AIM_RANGES
import app.sherdil.actors.hold.hips
import app.sherdil.actors.hold.hold
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.foot
import app.sherdil.actors.rig.reachAnkle
import app.sherdil.actors.rig.shin
import app.sherdil.actors.rig.thigh
import app.sherdil.actors.rig.turnY
import app.sherdil.actors.walk.Moment
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Stance
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.eyes
import app.sherdil.rules.row
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

/** The gun is on its target so many ticks before the first shot, so the player sees it there. */
private const val EARLY = 4

/** Without a deadline his gun comes up in so many ticks, sinks in so many, and turns to another place in so many. */
private const val RAISE = 9
private const val SINK = 12
private const val TURN = 6
private const val KNEEL = 8

/** So many ticks before it has to be on the target, the gun shakes off a hit. */
private const val STEADY = 4

/** While he fires the gun goes at most so many degrees in a tick after a man who moves. A shot always has it on the line. */
private const val QUICKEST = 6.0

/** He aims at most this far beside the way he faces, in degrees. The rules turn him first and let him fire within five. */
private const val ASIDE = 10.0

/** His hips keep this much room inside the bearings his arms can reach, in degrees. */
private const val ROOM = 4.0

/** So far his hips turn over his feet, in degrees. */
private const val PIVOT = 45.0

/** A standing man's eyes, for a target of which only the place is known. */
private val STANDING = Stance.STAND.row.eyes

/** Draws what a living foe does with his arms, his trunk and his gun. The walk under it stays as it is. */
internal class Living(private val id: Long) {
    private var tick = -1L
    private var weapon: Weapon? = null
    private var seen = false

    /** Where the gun points, in degrees clockwise from north, going on past 360, and up. */
    private val heading = Channel(0.0)
    private val pitch = Channel(0.0)

    /** From 0 with the gun low to 1 on the sights. */
    private val raised = Channel(0.0)
    private val crouch = Channel(0.0)

    /** How far a hit may take the muzzle off its line. It is 0 for every shot. */
    private val loose = Channel(1.0)

    /** His hips give way on his feet, but not on his belly. */
    private val upright = Channel(1.0)
    private val jolts = Jolts(id)

    fun observe(world: World, foe: Foe, doing: Doing?) {
        if (seen && world.tick == tick) return
        val first = !seen || world.tick != tick + 1
        tick = world.tick
        seen = true
        weapon = if (doing != null) doing.weapon else foe.kind.weapon.takeIf { !foe.surrendered }
        val aims = if (doing != null) doing.deed == Deed.AIM else foe.aiming
        // Ticks until the gun has to be there. A new warning keeps the last of its ticks for a gun that is already still.
        val left = doing?.takeIf { aims }?.run { ticks?.let { (from + it - EARLY - tick).toInt() } }
        val down = if (foe.stance == Stance.STAND) 0.0 else 1.0
        val shot = world.events.lastOrNull { it is Event.Shot && it.who == id } as Event.Shot?
        val facing = Math.toDegrees(foe.heading)
        val target = when {
            shot != null -> Vec3(shot.to.x, heightAt(world, shot, doing), shot.to.y)
            aims -> doing?.target
            else -> null
        }
        val east = (target?.x ?: 0.0) - foe.pos.x
        val south = (target?.z ?: 0.0) - foe.pos.y
        val away = hypot(east, south)
        val near = target == null || away < 0.5
        val straight = if (near) facing else Math.toDegrees(atan2(east, -south))
        val goal = if (shot != null) straight else facing + short(facing, straight).coerceIn(-ASIDE, ASIDE)
        val toward = heading.now + short(heading.now, goal)
        val up = if (near) 0.0 else Math.toDegrees(atan2(target!!.y - world.terrain.height(foe.pos) - foe.eyes, away))
        val stands = if (foe.stance == Stance.PRONE) 0.0 else 1.0
        jolts.observe(world, foe, first)
        when {
            first -> {
                heading.reset(toward)
                pitch.reset(up)
                raised.reset(if (shot != null || aims) 1.0 else 0.0)
                crouch.reset(down)
                loose.reset(1.0)
                upright.reset(stands)
                return
            }
            shot != null -> {
                heading.jump(toward)
                pitch.jump(up)
                raised.jump(1.0)
                loose.jump(0.0)
            }
            aims && left != null && left <= 0 -> {
                heading.follow(toward, QUICKEST)
                pitch.follow(up, QUICKEST)
                raised.toward(1.0, 1)
                loose.toward(0.0, 1)
            }
            else -> {
                heading.toward(toward, if (left == null) TURN else minOf(left, TURN))
                pitch.toward(up, if (left == null) TURN else minOf(left, TURN))
                raised.toward(if (aims) 1.0 else 0.0, if (!aims) SINK else left ?: RAISE)
                loose.toward(if (left != null && left <= STEADY) 0.0 else 1.0, STEADY)
            }
        }
        crouch.toward(down, KNEEL)
        upright.toward(stands, KNEEL)
    }

    /** What he shot at has the height he believes in, if that is the same place. */
    private fun heightAt(world: World, shot: Event.Shot, doing: Doing?): Double {
        val believed = doing?.target
        if (believed != null && hypot(believed.x - shot.to.x, believed.z - shot.to.y) < 1.0) return believed.y
        return world.terrain.height(shot.to) + STANDING
    }

    fun sample(fraction: Double, moment: Moment): FoeMoment {
        val placement = moment.placement
        val jolt = jolts.at(tick - 1 + fraction)
        val point = heading.at(fraction)
        val give = jolt?.let {
            val aim = Math.toRadians(point).let { way -> Vec3(StrictMath.sin(way), 0.0, -StrictMath.cos(way)) }
            val toModel = placement.frame.turn.inverse()
            Give(it, toModel * aim, toModel, upright.at(fraction))
        }
        val weapon = weapon ?: return FoeMoment(moment.pose.moved(0.0, give).also { give?.nod(it) }, placement, null)
        val range = AIM_RANGES.getValue(weapon)
        val bearing = short(Math.toDegrees(placement.heading) + moment.pose.hips, point)
        // His arms reach only so far round, so his hips go first and his feet stay.
        val over = bearing - bearing.coerceIn(range.least + ROOM, range.most - ROOM)
        val legs = moment.pose.moved(over.coerceIn(-PIVOT, PIVOT), give)
        // A tilt turns his hips a little too, and the gun must not follow that.
        val reach = short(Math.toDegrees(placement.heading) + legs.hips, point).coerceIn(range.least + ROOM / 2, range.most - ROOM / 2)
        val up = pitch.at(fraction) + if (jolt == null) 0.0 else jolt.climb - jolt.dip * loose.at(fraction)
        val held = low(weapon, legs, crouch.at(fraction), up, reach, raised.at(fraction).coerceIn(0.0, 1.0))
        give?.nod(held.pose)
        return FoeMoment(held.pose, placement, Carried(weapon, placement.frame * held.gun))
    }
}

/** The short way round from one heading to another, in degrees. */
private fun short(from: Double, to: Double) = Math.IEEEremainder(to - from, 360.0)

/** The same feet under hips that are turned clockwise by so many degrees and give way to a jolt. */
private fun Pose.moved(degrees: Double, give: Give?): Pose {
    if (abs(degrees) < 1e-6 && give == null) return this
    val legs = copy()
    val turn = turnY(-degrees)
    val feet = Side.entries.map { frame(foot(it)) }
    val poles = Side.entries.map { side ->
        val hip = frame(thigh(side)).at
        turnY(-degrees / 2) * (frame(shin(side)).at - (hip + feet[side.ordinal].at) * 0.5)
    }
    legs[Bone.PELVIS] = (give?.tilt ?: Quat.IDENTITY) * turn * this[Bone.PELVIS]
    if (give != null) legs.pelvis = pelvis + give.push
    for (side in Side.entries) {
        val was = feet[side.ordinal]
        legs.reachAnkle(side, was.at, poles[side.ordinal])
        legs[foot(side)] = legs.frame(shin(side)).turn.inverse() * was.turn
    }
    return legs
}

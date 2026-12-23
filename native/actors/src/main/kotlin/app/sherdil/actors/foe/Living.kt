package app.sherdil.actors.foe

import app.sherdil.actors.hold.AIM_RANGES
import app.sherdil.actors.hold.hips
import app.sherdil.actors.hold.hold
import app.sherdil.actors.hold.smooth
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.clamp
import app.sherdil.actors.rig.foot
import app.sherdil.actors.rig.mix
import app.sherdil.actors.rig.reachAnkle
import app.sherdil.actors.rig.shin
import app.sherdil.actors.rig.thigh
import app.sherdil.actors.rig.toe
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.turnY
import app.sherdil.actors.walk.Habits
import app.sherdil.actors.walk.Moment
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Shape
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.row
import app.sherdil.rules.times
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

/** The gun is on its target so many ticks before the first shot, so the player sees it there. */
private const val EARLY = 4

/** Without a deadline his gun comes up in so many ticks, sinks in so many, and turns to another place in so many. */
private const val RAISE = 9
private const val SINK = 12

/** A gun that is not needed goes round by about so many degrees in a tick. */
private const val WHIRL = 12.0

/** A gun that is lower than this when the warning is over still needs its time. */
private const val LATE = 0.9

/** Whoever goes farther than this in a tick walks, in metres. */
private const val STRIDE = 0.01

/** After a shot the gun rests on its line for so many ticks. */
private const val REST = 3

/** Behind cover it is out of the way before he is down. */
private const val DUCK = 7
private const val TURN = 6
private const val KNEEL = 8

/** So many ticks before it has to be on the target, the gun shakes off a hit. */
private const val STEADY = 4

/** Ticks to bring the gun close to him when he comes to cover. */
private const val TUCK = 7

/** Where a lowered barrel can be: this far round to his left, in radians, and this far from the middle of him, in metres. */
private val BARREL_WAYS = doubleArrayOf(-0.4, 0.0, 0.4, 0.8, 1.2)
private val BARREL_METRES = doubleArrayOf(0.45, 0.75, 1.0)
private const val ROOMY = 1.0

/** So much lower he stands when he aims, in metres. His knees bend for the push and it shows that he means it. */
private const val SINK_IN = 0.06

/** While he fires the gun goes at most so many degrees in a tick after a man who moves. A shot always has it on the line. */
private const val QUICKEST = 6.0

/** He aims at most this far beside the way he faces, in degrees. The rules turn him first and let him fire within five. */
private const val ASIDE = 10.0

/** His hips keep this much room inside the bearings his arms can reach, in degrees. */
private const val ROOM = 4.0

/** A lowered gun goes at most so many degrees round to either side of his chest. */
private const val BEFORE = 30.0

/** From so many degrees on a bearing is behind him. */
private const val BEHIND = 60.0

/** So far his hips turn over his feet, in degrees. */
private const val PIVOT = 20.0

/** The same for a man on his belly, whose boots lie on the ground. He turns the rest of the way as a whole. */
private const val LYING_PIVOT = 12.0

/** The most that stiff ankles keep the hips above where they would sink, in metres for every degree they lack. A heel does the rest. */
private const val HIGHER = 0.006
private const val HEEL_ROUNDS = 4

/** An ankle this little past its limit is whole, in degrees. */
private const val FITS = 0.02

/** A boot this far up carries nothing, in metres. */
private const val IN_THE_AIR = 0.035

/** A standing man's eyes, for a target of which only the place is known. */
private val STANDING = Stance.STAND.row.eyes

/** Draws what a living foe does with his arms, his trunk and his gun. The walk under it stays as it is. */
internal class Living(private val id: Long, seed: Long) {
    private var tick = -1L
    private var weapon: Weapon? = null
    private var seen = false
    private var fired = -1000L
    private var by = 0L

    /** Where the gun points, in degrees clockwise from north, going on past 360, and up. */
    private val heading = Channel(0.0)
    private val pitch = Channel(0.0)

    /** From 0 with the gun low to 1 on the sights. */
    private val raised = Channel(0.0)
    private val crouch = Channel(0.0)

    /** How far a hit may take the muzzle off its line. It is 0 for every shot. */
    private val loose = Channel(1.0)

    private val jolts = Jolts(id)

    /** From 0 for a man who suspects nothing to 1 for one who knows where to look. */
    private val alert = Channel(0.0)

    /** From 0 in the open to 1 with cover right before him, where a lowered gun would go into it. */
    private val tuck = Channel(0.0)

    /** From 1 when his feet are still to 0 when he walks. His ankles have nothing to spare in a stride, so he sinks and turns his hips only on still feet. */
    private val footing = Channel(1.0)
    private var was: Vec2? = null
    private val carry = Carry(id, seed)
    private val habits = Habits(id, seed)

    fun observe(world: World, foe: Foe, doing: Doing?) {
        if (seen && world.tick == tick) return
        val first = !seen || world.tick != tick + 1
        tick = world.tick
        seen = true
        weapon = if (doing != null) doing.weapon else foe.kind.weapon.takeIf { !foe.surrendered }
        val close = if (blocked(world, foe)) 1.0 else 0.0
        // A man who ducks behind cover has fired his last round, and his gun goes down with him.
        val ducks = close == 1.0 && foe.stance != Stance.STAND
        val aims = !ducks && if (doing != null) doing.deed == Deed.AIM else foe.aiming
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
        val knows = if (doing?.target != null || aims) 1.0 else 0.0
        val firm = if (was.let { it == null || distance(it, foe.pos) < STRIDE }) 1.0 else 0.0
        was = foe.pos
        jolts.observe(world, foe, first, aims)
        when {
            first -> {
                heading.reset(toward)
                pitch.reset(up)
                raised.reset(if (shot != null || aims) 1.0 else 0.0)
                crouch.reset(down)
                loose.reset(1.0)
                alert.reset(knows)
                tuck.reset(close)
                footing.reset(firm)
                return
            }
            shot != null -> {
                fired = tick
                heading.jump(toward)
                pitch.jump(up)
                raised.jump(1.0)
                loose.jump(0.0)
            }
            // He keeps the line for a moment, or it would seem that the round went elsewhere.
            tick - fired <= REST && (left == null || left <= 0) -> {
                heading.jump(heading.now)
                pitch.jump(pitch.now)
                raised.jump(raised.now)
                loose.jump(0.0)
            }
            aims && left != null && left <= 0 -> {
                heading.follow(toward, QUICKEST)
                pitch.follow(up, QUICKEST)
                // It is up already, unless a warning that was broken off goes on.
                if (by < tick && raised.now < LATE) by = tick + maxOf(STEADY, ((1 - raised.now) * RAISE).toInt())
                raised.toward(1.0, maxOf(1, (by - tick).toInt()))
                loose.toward(0.0, 1)
            }
            else -> {
                heading.toward(toward, if (left != null) minOf(left, TURN) else maxOf(TURN, (abs(toward - heading.now) / WHIRL).toInt()))
                pitch.toward(up, if (left == null) TURN else minOf(left, TURN))
                raised.toward(if (aims) 1.0 else 0.0, if (!aims) (if (close == 1.0) DUCK else SINK) else left ?: RAISE)
                loose.toward(if (left != null && left <= STEADY) 0.0 else 1.0, STEADY)
            }
        }
        crouch.toward(down, KNEEL)
        alert.toward(knows, KNEEL)
        tuck.toward(close, TUCK)
        footing.toward(firm, STEADY)
    }

    /** Whether cover stands where the barrel of a lowered gun would be: ahead of him or before his left side. */
    private fun blocked(world: World, foe: Foe): Boolean {
        for (piece in world.cover) {
            if (!piece.shape.near(foe.pos)) continue
            for (turn in BARREL_WAYS) for (metres in BARREL_METRES) {
                if (foe.pos + forward(foe.heading - turn) * metres in piece.shape) return true
            }
        }
        return false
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
        val lift = raised.at(fraction).coerceIn(0.0, 1.0)
        val lead = 1 - (1 - lift) * (1 - lift) * (1 - lift)
        // A man who lies down goes through a crouch.
        val low = crouch.at(fraction).coerceIn(0.0, 1.0)
        val flat = moment.pose.flat
        val give = jolt?.let {
            val aim = Math.toRadians(point).let { way -> Vec3(StrictMath.sin(way), 0.0, -StrictMath.cos(way)) }
            val toModel = placement.frame.turn.inverse()
            Give(it, 1 - (1 - low) * (1 - 0.4 * lead), toModel * aim, toModel, flat)
        }
        val weapon = weapon ?: return FoeMoment(moment.moved(0.0, give, 0.0, footing.at(fraction).coerceIn(0.0, 1.0)).also {
            if (jolt != null) it.twist(jolt.twist * mix(1.0, LYING_TURNS, flat))
            give?.nod(it)
        }, placement, null)
        val range = AIM_RANGES.getValue(weapon)
        val bearing = short(Math.toDegrees(placement.heading) + moment.pose.hips, point).turnedBack()
        // His arms reach only so far round. To aim farther his hips go first and his feet stay. A lowered gun is not worth that.
        val over = bearing - bearing.coerceIn(range.least + ROOM, range.most - ROOM)
        // He sinks a little into the shot, unless he is low already.
        val firm = footing.at(fraction).coerceIn(0.0, 1.0)
        val sink = SINK_IN * lead * (1 - low) * (1 - flat) * firm
        // On his belly he cannot turn in the back, so what is left goes to his hips.
        val pivot = mix(over.coerceIn(-PIVOT, PIVOT) * lift * firm, bearing.coerceIn(-LYING_PIVOT, LYING_PIVOT), flat)
        // A walk that turns fast leaves his chest behind, farther than a spine can bend.
        val legs = moment.moved(pivot, give, sink, firm).copy().also { it.wholeTrunk() }
        // A tilt turns his hips a little too, and the gun must not follow that.
        val round = short(Math.toDegrees(placement.heading) + legs.hips, point).turnedBack()
        val reach = round.coerceIn(range.least + ROOM / 2, range.most - ROOM / 2)
        // A lowered gun stays before his chest and only his eyes go farther round.
        val chest = legs.chestTurned
        val carried = mix(chest + short(Math.toDegrees(placement.heading) + legs.hips + chest, point).let { it.coerceIn(-BEFORE, BEFORE) * it.ahead }, reach, lift)
        val up = pitch.at(fraction) + (jolt?.climb ?: 0.0)
        val free = loose.at(fraction)
        val breath = mix(habits.breath(tick - 1), habits.breath(tick), fraction)
        val held = carry.draw(weapon, legs, turnY(-(legs.hips + carried)), Carrying(turnY(-(legs.hips + reach)), mix(lift, smooth(lift), 0.75), lead, breath, alert.at(fraction), jolt?.dip ?: 0.0, jolt?.twist ?: 0.0, free, give?.off ?: 0.0, tuck.at(fraction).coerceIn(0.0, 1.0)), flat, up) {
            hold(weapon, legs, low, up, reach, it)
        }
        give?.nod(held.pose)
        return FoeMoment(held.pose, placement, Carried(weapon, placement.frame * held.gun))
    }
}

/** A quick look whether any barrel could reach it. */
private fun Shape.near(at: Vec2) = when (this) {
    is Shape.Circle -> hypot(at.x - x, at.y - y) < r + ROOMY
    is Shape.Box -> at.x > x - ROOMY && at.x < x + w + ROOMY && at.y > y - ROOMY && at.y < y + h + ROOMY
}

/** The short way round from one heading to another, in degrees. */
private fun short(from: Double, to: Double) = Math.IEEEremainder(to - from, 360.0)

/**
 * A place behind his back he looks for over neither shoulder. Without this he would throw his gun from one side to the other
 * in the moment in which the other way round becomes the shorter one.
 */
private fun Double.turnedBack() = this * ahead

/** 1 for a bearing before him, and down to 0 for one right behind his back. */
private val Double.ahead get() = 1 - smooth(((abs(this) - BEHIND) / (180 - BEHIND)).coerceIn(0.0, 1.0))

/**
 * The same feet under hips that are turned clockwise by so many degrees, sink and give way to a jolt. Every man stands in his own way, so
 * his ankles decide how low he comes: the hips stay as high as the shin needs that leans furthest over its boot, and what is still
 * missing the heel gives. [firm] is 0 for a man who walks, because his ankles change with every step and would shake him. There, and in
 * the air, a boot that cannot follow bends with the shin.
 */
private fun Moment.moved(degrees: Double, give: Give?, sink: Double, firm: Double): Pose {
    if (abs(degrees) < 1e-6 && give == null && sink < 1e-6) return pose
    val legs = pose.copy()
    val feet = Side.entries.map { pose.frame(foot(it)) }
    val poles = Side.entries.map { side ->
        val hip = pose.frame(thigh(side)).at
        turnY(-degrees / 2) * (pose.frame(shin(side)).at - (hip + feet[side.ordinal].at) * 0.5)
    }
    legs[Bone.PELVIS] = (give?.tilt ?: Quat.IDENTITY) * turnY(-degrees) * pose[Bone.PELVIS]
    val low = pose.pelvis + (give?.push ?: Vec3.ZERO) - Vec3.UP * sink
    /** Puts a leg under hips this much higher. Returns by how many degrees its ankle would have to bend past its limit. */
    fun past(side: Side, higher: Double): Double {
        legs.pelvis = low + Vec3.UP * higher
        val was = feet[side.ordinal]
        legs.reachAnkle(side, was.at, poles[side.ordinal])
        val asked = legs.frame(shin(side)).turn.inverse() * was.turn
        legs[foot(side)] = asked
        legs.clamp(foot(side))
        return asked.degreesTo(legs[foot(side)])
    }
    val over = Side.entries.map { past(it, 0.0) }
    if (firm <= 0 || over.all { it < FITS }) return legs
    val balls = Side.entries.map { (feet[it.ordinal] * toe(it).offset).y }
    val stands = Side.entries.map { if (loaded(it).isNotEmpty()) firm else firm * (1 - smooth(((balls[it.ordinal] - balls.min()) / IN_THE_AIR).coerceAtMost(1.0))) }
    val higher = Side.entries.maxOf { side ->
        var least = 0.0
        var most = over[side.ordinal] * HIGHER
        if (over[side.ordinal] >= FITS && past(side, most) < FITS) repeat(8) {
            val middle = (least + most) / 2
            if (past(side, middle) < FITS) most = middle else least = middle
        }
        most * stands[side.ordinal]
    }
    for (side in Side.entries) if (past(side, higher) >= FITS) legs.raiseHeel(side, feet[side.ordinal], pose[toe(side)], poles[side.ordinal], stands[side.ordinal])
    return legs
}

/** Lifts the heel as far as an ankle needs that is at its end. The toes stay where they stand. */
private fun Pose.raiseHeel(side: Side, was: Frame, toes: Quat, pole: Vec3, firm: Double) {
    val ball = was * toe(side).offset
    var heel = 0.0
    repeat(HEEL_ROUNDS) {
        val boot = was.turn * turnX(-heel)
        reachAnkle(side, ball - boot * toe(side).offset, pole)
        val asked = frame(shin(side)).turn.inverse() * boot
        this[foot(side)] = asked
        clamp(foot(side))
        this[toe(side)] = boot.inverse() * was.turn * toes
        heel += asked.degreesTo(this[foot(side)]) * firm
    }
    clamp(toe(side))
}

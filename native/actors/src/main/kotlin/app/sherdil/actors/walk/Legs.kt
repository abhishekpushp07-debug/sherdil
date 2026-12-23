package app.sherdil.actors.walk

import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.DT
import app.sherdil.rules.Gait
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** A foot swings home in this many ticks once he has stopped. */
private const val HOME_TICKS = 6.0

/** The longest swing. Past this the foot comes down wherever it is. */
private const val LONGEST_SWING = 14.0

/** A hip can leave a standing boot by this many metres to the side, and by this much more where its toes point or straight back. */
private const val REACH_ASIDE = 0.29
private const val REACH_AHEAD = 0.28
private const val REACH_BACK = 0.10

/** The hips come down by this many metres at most to help a leg that is short. */
private const val DEEPEST = 0.08

private const val DEEPEST_ON_SLOPE = 0.14

/** For every metre that the ground rises in a metre, a foot lands farther ahead by this share, or nearer where it falls. */
private const val LONGER_UPHILL = 1.1
private const val SHORTER_DOWNHILL = 0.7

/** A standing boot that is lower than he is falls out of reach sooner. A metre down counts as this much to the side. */
private const val LOW_COUNTS = 0.5

/** Downhill the ground behind him is high, so his heel kicks up less. */
private const val LOWER_KICK = 1.6

/** A boot that waits for the other one lets go at this share of the tick at the latest, so that it need not leap off the ground. */
private const val LATEST = 0.5

/** A boot in the air points its toes down by this much at most. */
private const val STEEPEST = -1.3

/** Crouched, a boot lands at most this much further ahead than in a steady stride. */
private const val CREEPS_AHEAD = 0.05

/** Below an edge a boot waits for the ground for so many ticks at most, and in one tick it comes down by this many metres. */
private const val WAITS = 3
private const val FASTEST_DROP = 0.3

/** A swinging ankle passes the standing one at this distance. */
private const val PASS = 0.12

/** A swinging boot stays this far above the ground until its last tick. */
private const val CLEAR = 0.045

/** On stairs a standing walker goes up or down by this many metres in one step at most, about two treads. A longer step down would let go of the upper tread too early. */
private const val HIGHEST_UP = 0.40
private const val HIGHEST_DOWN = 0.30

/** How far to either side the ground has to go on rising, so that it is a stair and not a single edge. */
private const val STAIR_AHEAD = 0.8

/** How hard a leg can drive a boot, in metres and in radians for each tick and tick. */
private const val DRIVE = 0.52
private const val TWIST_DRIVE = 0.50
private const val ROLL_DRIVE = 0.50

/** One leg's place in its cycle. */
internal class Leg(val side: Side, var foot: Foot) {
    /** Steps since this foot landed. It lands again at 2. The two legs stay exactly one step apart, so there is only one beat. */
    var cycle = 0.0

    /** How much of its swing is done, from 0 to 1. */
    var swing = 0.0

    /** The leg could not reach its boot any more, so this swing began with the boot already clear of the ground. */
    var snatched = false

    /** For how many ticks it has waited to come down below an edge. */
    var late = 0
    val planted get() = foot.planted

    /** For how many steps it stays down and how it rolls. These belong to the plant, not to the gait that follows. */
    var stay = 1.0
    var strike = 0.0
    var toeOff = 0.0
}

/** Both legs. They plant, roll, lift and swing with the ground that the body covers. */
internal class Legs(private val course: Course, private val feet: Feet, terrain: Terrain, from: Handover?) {
    val left = Leg(Side.LEFT, from?.left ?: home(terrain, Side.LEFT))
    val right = Leg(Side.RIGHT, from?.right ?: home(terrain, Side.RIGHT))
    private val both = listOf(left, right)

    /** The hips are this much lower while a leg is short. */
    var sink = 0.0
        private set

    /** The hips hang back by this much toward a standing foot that they would leave too early. */
    var cling = Vec2(0.0, 0.0)
        private set

    /** Where the feet landed in this tick. */
    val landed = mutableListOf<Pair<Side, Vec3>>()

    fun other(leg: Leg) = if (leg === left) right else left

    /** Where a foot lands ahead of the hips: farther uphill, so that the hind leg need not reach far down, and nearer downhill. */
    private var ahead = 0.0

    /** Whether he walks crouched, neither uphill nor downhill. */
    private val creeps get() = course.low.at > 0 && course.goal.stand > 1 && rise == 0.0

    /** How steeply the ground rises the way he goes. */
    var rise = 0.0
        private set

    /** The share of the usual lift that a swinging boot has room for. */
    private var kick = 1.0

    /** An edge is near. */
    private var ledge = false

    fun move(terrain: Terrain, setsOff: Boolean) {
        landed.clear()
        // Standing still he may face along an edge.
        ledge = terrain.ledge(course.root, course.travel) || course.gait == Gait.STILL && terrain.ledge(course.root, Vec2(-course.travel.y, course.travel.x))
        fun steep(by: Double) = (terrain.ramp(course.root + course.travel * by, course.travel) - terrain.ramp(course.root - course.travel * by, course.travel)) / (2 * by)
        rise = steep(STEP_AHEAD).coerceIn(-0.5, 0.5)
        if (ledge && course.goal.stand > 1) steep(STAIR_AHEAD).let { if (it != 0.0 && course.low.at == 0.0) course.shorten((if (it > 0) HIGHEST_UP else HIGHEST_DOWN) / abs(it)) }
        ahead = course.stride.ahead * (1 + rise * if (rise > 0) LONGER_UPHILL else SHORTER_DOWNHILL)
        if (course.gait == Gait.STILL) {
            for (leg in both) settle(terrain, leg)
            return
        }
        if (setsOff) setOff()
        for (leg in both) leg.cycle += course.steps
        // The foot that lands comes first, so that the other one knows it may go.
        val first = if (left.cycle > right.cycle) left else right
        stepOn(terrain, first)
        stepOn(terrain, other(first))
    }

    /** Where a boot rests beside the root. While his hips still have far to turn, that is a place from which they can follow. */
    private fun home(terrain: Terrain, side: Side): Foot {
        val far = course.toTurn
        val most = course.hipTurn - 0.2
        val facing = course.face - far + far.coerceIn(-most, most)
        val beside = course.root + right(facing) * (side.sign * (course.stride.width + feet.wider))
        // On a hill his feet stay side by side until his first steps there can start with one foot ahead (N019.14).
        val on = if (level(terrain)) feet.on(side) else side.sign * -0.03
        return terrain.rest(beside + forward(facing) * on, facing + side.sign * min(most, feet.out(side)), course.travel, terrain.height(course.root))
    }

    /** The height that his hips go by at rest on steps: his lower boot, and crouched his upper one, or that knee would not bend enough. Null where no edge is near. */
    fun rests(terrain: Terrain): Double? {
        if (!ledge) return null
        val (low, high) = both.map { home(terrain, it.side).heelY }.sorted()
        return low + (high - low) * min(1.0, course.low.at)
    }

    /** Whether the ground around him is level. */
    private fun level(terrain: Terrain): Boolean {
        fun tilts(by: Vec2) = abs(terrain.height(course.root + by) - terrain.height(course.root - by)) > 0.01
        return terrain.level || !tilts(Vec2(APART / 2, 0.0)) && !tilts(Vec2(0.0, APART / 2))
    }

    /** Where a boot should meet the ground, so many steps from now. */
    private fun landing(terrain: Terrain, side: Side, stepsLeft: Double): Foot {
        val stride = course.stride
        val own = right(course.hips.at) * side.sign
        val place = course.root + course.travel * (stepsLeft * course.stepMetres + ahead) + own * (stride.width + 0.04 * min(1.0, abs(course.twist)))
        // It comes down on its own side of the standing foot. In a turn he rather stands wide than crosses his legs.
        val stands = other(if (side == Side.LEFT) left else right).foot
        val wide = if (stands.planted) (PASS - ((place - stands.at) dot own)).coerceIn(0.0, 0.18) else 0.0
        // Where his hips face aside, a part of that points ahead, and in a squat his leg does not reach as far.
        val far = own * (stride.width + 0.04 * min(1.0, abs(course.twist)) + wide) dot course.travel
        val at = place + own * wide - course.travel * (if (creeps) max(0.0, far - CREEPS_AHEAD) else 0.0)
        // Crouched on a slope he still sets his boots down further round than his hips can follow (N019.14).
        val most = if (rise != 0.0) 0.75 else course.footTurn
        val yaw = course.hips.at + (course.toTurn + course.splay).coerceIn(-most, most)
        return terrain.tread(at, yaw + side.sign * 0.09, course.travel, max(stands.heelY, stands.ballY))
    }

    /** Chooses the foot that goes first. The other one carries him and leaves the ground in the new gait's own time. */
    private fun setOff() {
        val target = course.goal
        val sideways = course.travel dot right(course.hips.at)
        val first = both.filter { !it.planted }.maxByOrNull { it.swing }
            ?: if (abs(sideways) > 0.5) (if (sideways > 0) right else left)
            else both.minBy { (it.foot.at - course.root) dot course.travel }
        val stands = other(first)
        // The hips are over the standing foot. A runner takes a shorter first step, so that he does not start with a leap.
        val early = max(0.0, (1 - target.stand) * 0.6)
        stands.cycle = target.ahead / course.stepMetres + early - course.steps
        stands.stay = target.stand + early
        stands.toeOff = target.toeOff
        // One tick to move his weight over, then the foot goes.
        first.cycle = stands.cycle + 1
        first.stay = first.cycle + course.steps * 1.5
        first.toeOff = target.toeOff * 0.6
    }

    /** Moves one foot through its cycle by the ground covered. */
    private fun stepOn(terrain: Terrain, leg: Leg) {
        val steps = course.steps
        val other = other(leg)
        val walks = course.goal.stand > 1
        var flown = 1.0
        if (leg.planted) {
            roll(leg, rolled(leg), 0.35)
            // A walker never lets go before the other foot carries, nor in the same tick.
            val over = leg.cycle - max(leg.stay, course.goal.stand)
            if (leg.cycle > 0.3) leg.late = 0
            if (over < 0 || walks && (!other.planted || landed.isNotEmpty())) return
            flown = min(1.0, over / steps)
            lift(leg)
        }
        var ticks = flown + (2 - leg.cycle) / steps
        if (walks) {
            // He comes down before the other leg has to let go, and if it is too late for that, as soon as he can.
            if (other.planted) ticks = min(ticks, flown + ticksOver(terrain, other)) else if (leg.cycle > other.cycle) ticks = min(ticks, flown + ticksToTurn(leg.foot))
            // When he brakes, the boot in front of him is there already and comes down at once.
            if (abs(course.toTurn) < 0.5 && ((leg.foot.at - course.root) dot course.travel) > ahead - 0.08) ticks = min(ticks, if (leg.foot.lift > 0.13) 2.0 else 1.0)
        }
        ticks = max(ticks, 0.2)
        fly(terrain, leg, ticks, flown) { landing(terrain, leg.side, (it - flown) * steps) }
        if (leg.planted) {
            // A landing sets the beat for both legs.
            leg.cycle = (1 - leg.foot.since) * steps
            other.cycle = leg.cycle + 1
            leg.stay = course.goal.stand
            leg.toeOff = course.goal.toeOff
        }
    }

    /** A boot that points too far from the hips could not carry him, so it turns before it comes down. */
    private fun ticksToTurn(foot: Foot): Double {
        val over = abs(turn(foot.yaw, course.hips.at)) - course.hipTurn
        return if (over > 0) sqrt(6 * over / TWIST_DRIVE) else 0.0
    }

    /** For how many ticks the hip stays within reach of a standing foot. */
    private fun ticksOver(terrain: Terrain, leg: Leg): Double {
        val foot = leg.foot
        val hip = course.root + right(course.hips.at) * (leg.side.sign * HIP_ASIDE)
        var ticks = 0.0
        while (ticks < LONGEST_SWING) {
            val gap = hip + course.moved * ticks - foot.at
            val along = (forward(foot.yaw) dot gap) / max(0.01, gap.length)
            val low = max(0.0, terrain.ramp(course.root + course.moved * ticks, course.travel) - foot.heelY)
            if (gap.length + LOW_COUNTS * low > REACH_ASIDE + (if (along > 0) REACH_AHEAD else REACH_BACK) * along * along) return ticks
            ticks += 0.25
        }
        return ticks
    }

    /** The roll of a planted boot: down from the heel, flat, then up from the heel onto the toe. */
    private fun rolled(leg: Leg): Double {
        val share = leg.cycle / leg.stay
        if (share < 0.2) return leg.strike * (1 - max(0.0, share) / 0.2)
        val push = ((share - 0.5) / 0.5).coerceIn(0.0, 1.0)
        // The more he goes the way the toes point, the higher the heel comes. When he goes back, the toes come up.
        val along = forward(leg.foot.yaw) dot course.travel
        // When he turns back over a boot behind him, its heel stays up until he is above it.
        val behind = (course.root - leg.foot.at) dot forward(leg.foot.yaw)
        if (along < 0 && leg.foot.pitch < 0 && behind > 0.1) return leg.foot.pitch * min(1.0, (behind + along * course.moved.length) / behind)
        return (if (along < 0) -0.35 * along else leg.toeOff * along) * push * (0.4 + 0.6 * push)
    }

    private fun roll(leg: Leg, to: Double, most: Double) {
        val pitch = leg.foot.pitch
        val next = pitch + (to - pitch).coerceIn(-most, most)
        // The sole meets the ground before the other end of the boot lifts.
        val held = if (pitch * next < 0) 0.0 else next
        leg.foot = leg.foot.copy(pitch = held, roll = held - pitch, since = 0.0, climb = 0.0)
    }

    private fun lift(leg: Leg) {
        leg.swing = 0.0
        leg.snatched = false
        leg.foot = leg.foot.copy(planted = false, roll = leg.foot.roll * along(leg))
    }

    /** How far a boot points the way he goes, from 0 to 1. Only such a boot rolls on over its toes. One that stands across it simply lifts. */
    private fun along(leg: Leg) = if (course.gait == Gait.STILL) 0.0 else max(0.0, forward(leg.foot.yaw) dot course.travel)

    /**
     * A leg that cannot reach its boot any more takes it off the ground at once, or it would drag it along. A heel that rose for nothing
     * since it lay at this [pitch] goes back.
     */
    private fun snatch(leg: Leg, pitch: Double) {
        val rose = (leg.foot.pitch - pitch) * (1 - along(leg))
        leg.foot = leg.foot.copy(pitch = leg.foot.pitch - rose, roll = leg.foot.roll - rose)
        val soon = ledge && landed.any { it.first == leg.side } && leg.late++ < WAITS
        lift(leg)
        leg.snatched = true
        leg.foot = leg.foot.copy(lift = CLEAR)
        if (!soon) return
        // Below an edge the ground is still a little too far away, so the boot stays over its place and comes down in the next tick.
        landed.removeAll { it.first == leg.side }
        leg.swing = 0.9
        leg.cycle = 2.0 - course.steps
    }

    /** After a stop, and while he only creeps, single short steps bring each boot home. */
    private fun settle(terrain: Terrain, leg: Leg) {
        val home = home(terrain, leg.side)
        if (leg.planted) {
            val other = other(leg)
            fun error(leg: Leg) = home(terrain, leg.side).let { distance(leg.foot.at, it.at) + 0.2 * abs(turn(leg.foot.yaw, it.yaw)) }
            // Where a heel or the toes do not come down he does not stay.
            fun stays(leg: Leg) = error(leg) < if (leg.foot.pitch == 0.0) 0.06 else 0.02
            if (stays(leg) || !other.planted || landed.isNotEmpty() || !stays(other) && error(leg) < error(other)) return roll(leg, 0.0, 0.2)
            lift(leg)
        }
        fly(terrain, leg, max(1.0, (1 - leg.swing) * HOME_TICKS), 1.0) { home }
    }

    /**
     * Swings a boot on for a part of a tick. From where it is and how fast it moves, it follows the one smooth path that comes to rest
     * on the goal in time. A goal that is too far for the time left is not chased: he lands short of it, or takes a little longer where his leg
     * could not carry him there.
     */
    private fun fly(terrain: Terrain, leg: Leg, wanted: Double, flown: Double, goalAfter: (Double) -> Foot) {
        val foot = leg.foot
        var ticks = wanted
        var goal = goalAfter(ticks)
        var at = within(foot, goal.at, ticks)
        val longest = if (course.goal.stand > 1) LONGEST_SWING else (1 - leg.swing) * LONGEST_SWING
        fun seat() = if (ledge && course.gait == Gait.STILL && distance(at, goal.at) < 0.04) goal else terrain.tread(at, goal.yaw, course.travel, -1e9)
        // Down to a lower tread he does not reach far ahead. He rather comes down a little later, when his hips are nearer.
        val latest = wanted + 1
        fun far() = ledge && course.gait != Gait.STILL && course.goal.stand > 1 && ticks < latest && goal.heelY < other(leg).foot.heelY - 0.05 && ((at - course.root - course.moved * (ticks - flown)) dot course.travel) > ahead + 0.01
        while (ticks < longest && (!carries(at, goal.at, ticks - flown) || distance(at, seat().at) > 0.04 || far())) {
            ticks += 0.5
            // He goes on meanwhile, and the goal with him.
            goal = goalAfter(ticks)
            at = within(foot, goal.at, ticks)
        }
        at = seat().at
        // Down an edge a boot needs time to fall.
        val drop = if (ledge) foot.heelY - seat().heelY else 0.0
        // The heel has to be past the edge before he comes down.
        val down = max(if (drop > FASTEST_DROP) flown * drop / FASTEST_DROP else 0.0, if (drop > 0.05 && terrain.highest(foot.at, foot.yaw) > seat().heelY + 0.05) flown + 0.5 else 0.0)
        if (ticks < down && leg.late++ < WAITS) ticks = down
        fun near(from: Double, speed: Double, to: Double, drive: Double): Double {
            val coast = from + speed * ticks * 2 / 3
            val most = drive * ticks * ticks / 6
            return coast + (to - coast).coerceIn(-most, most)
        }
        val yaw = near(foot.yaw, foot.spin, foot.yaw + turn(foot.yaw, goal.yaw), TWIST_DRIVE)
        // Ahead of him it comes down on the heel, under him flat, and behind him on the toes.
        val ahead = ((at - course.root - course.moved * (ticks - flown)) dot forward(yaw)) / max(0.1, course.stride.ahead)
        val strike = if (course.gait == Gait.STILL) 0.0 else if (ahead > 0) course.stride.heelStrike * min(1.0, ahead) else 0.25 * max(-1.0, ahead)
        // Uphill the ground already lifts his toes, so he lands flatter or on the ball.
        val pitch = near(foot.pitch, foot.roll, strike - max(0.0, goal.slope), ROLL_DRIVE).coerceIn(-1.2, 0.5)

        if (ticks <= flown + 1e-9) {
            leg.foot = print(terrain, at, yaw).copy(pitch = pitch, since = min(1.0, 1 - flown + ticks), climb = -CLEAR)
            leg.strike = pitch
            landed += leg.side to boot(leg.foot).let { if (pitch < 0) it.ball else it.heel }
            return
        }
        val share = flown / ticks
        fun place(from: Double, to: Double, speed: Double) = bend(from, to, speed * ticks, 0.0, share)
        fun speed(from: Double, to: Double, speed: Double) =
            6 * share * (1 - share) * (to - from) / ticks + (1 - share) * (1 - 3 * share) * speed
        val aside = around(leg.side, foot, at, other(leg).foot, ticks)
        val before = leg.swing
        leg.swing += (1 - before) * share
        val left = ticks - flown
        // A boot on higher ground than he is himself has less room under the hip.
        kick = if (ledge) (1 - (foot.heelY - terrain.ramp(course.root, course.travel)) / 0.3).coerceIn(0.0, 1.0) else 1.0
        val height = height(leg, leg.swing, left)
        val soon = 0.1 * min(1.0, left)
        // Right before a wall it goes up first and then on.
        val wall = if (ledge) terrain.highest(foot.at + course.travel * 0.05, foot.yaw) - max(foot.heelY, foot.ballY) else 0.0
        val on = if (wall > 0.05) foot.at else Vec2(place(foot.at.x, at.x, foot.speed.x), place(foot.at.y, at.y, foot.speed.y)) + aside * (flown * flown / 2)
        val turned = place(foot.yaw, yaw, foot.spin)
        // It rises and falls with the way it has gone, and over a ridge it keeps above the ground there.
        val way = distance(foot.at, at)
        val gone = if (way < 0.05) share else min(1.0, distance(foot.at, on) / way)
        val under = print(terrain, on, turned)
        val target = terrain.tread(at, yaw, course.travel, -1e9)
        val over = if (wall > 0.05) max(foot.heelY, foot.ballY) + min(wall, 0.2) else terrain.over(foot, target, distance(foot.at, on), share)?.let { max(it, terrain.highest(on, turned)) }
        leg.foot = Foot(
            on, turned,
            over ?: max(under.heelY, foot.heelY + (target.heelY - foot.heelY) * gone), over ?: max(under.ballY, foot.ballY + (target.ballY - foot.ballY) * gone),
            place(foot.pitch, pitch, foot.roll).coerceAtLeast(STEEPEST), height, planted = false, since = 1 - flown,
            speed = if (wall > 0.05) Vec2(0.0, 0.0) else Vec2(speed(foot.at.x, at.x, foot.speed.x), speed(foot.at.y, at.y, foot.speed.y)) + aside * flown, spin = speed(foot.yaw, yaw, foot.spin),
            roll = speed(foot.pitch, pitch, foot.roll),
            climb = (height(leg, leg.swing + (1 - leg.swing) * soon / left, left - soon) - height) / soon,
        )
    }

    /** A push to the side that brings a swinging boot past the standing one. */
    private fun around(side: Side, foot: Foot, goal: Vec2, stands: Foot, ticks: Double): Vec2 {
        val way = goal - foot.at
        val long = way.length
        if (!stands.planted || long < 0.05) return Vec2(0.0, 0.0)
        val gap = stands.at - foot.at
        val along = (gap dot way) / long
        if (along < 0 || along > long) return Vec2(0.0, 0.0)
        // Each foot goes past on its own side.
        val own = right(course.hips.at) * side.sign
        val out = Vec2(-way.y / long, way.x / long).let { if (it dot own < 0) it * -1.0 else it }
        val time = max(1.0, ticks * along / long)
        // In a runner's long swing what it already goes that way counts, or the pushes of many ticks would add up.
        val goes = if (course.goal.stand > 1) 0.0 else max(0.0, foot.speed dot out) * time
        val push = max(0.0, PASS + (gap dot out) - goes) * 2 / (time * time)
        return out * min(push, 0.08)
    }

    /** The place nearest the goal that the leg can bring this boot to in so many ticks. */
    private fun within(foot: Foot, goal: Vec2, ticks: Double): Vec2 {
        fun Vec2.atMost(most: Double) = if (length > most) this * (most / length) else this
        val coast = foot.speed * (ticks * 2 / 3)
        val way = coast + (goal - foot.at - coast).atMost(DRIVE * ticks * ticks / 6)
        val fastest = ((if (course.goal.stand > 1) 3.2 else 2.75) * course.moved.length / DT).coerceIn(7.0, 14.2 - 1.4 * min(1.0, abs(course.toTurn))) * DT
        return foot.at + way.atMost(fastest * ticks / 1.5)
    }

    /** Whether the leg could take his weight at this place after so many ticks. */
    private fun carries(at: Vec2, goal: Vec2, ticks: Double): Boolean {
        if (course.gait == Gait.STILL) return distance(at, goal) < 0.04
        // The goal goes on with him, so waiting would not bring him nearer than this.
        if (creeps && distance(at, goal) < 0.01) return true
        val gap = at - (course.root + course.moved * ticks)
        val along = gap dot course.travel
        // A runner who lands behind himself must let go too soon, and floats after it.
        val behind = if (course.goal.stand > 1 || abs(course.toTurn) > 0.5) -0.10 else -0.03
        return along > behind && along < ahead + 0.12 && abs(gap dot Vec2(-course.travel.y, course.travel.x)) < 0.30
    }

    /** How high a boot swings. It stays clear of the ground until its last tick, so that it comes down instead of scraping. */
    private fun height(leg: Leg, swing: Double, ticksLeft: Double) =
        course.stride.lift * kick * (1 + LOWER_KICK * min(0.0, rise)) * 6.75 * swing * (1 - swing) * (1 - swing) + CLEAR * (if (leg.snatched) 1.0 else min(1.0, swing / 0.15)) * min(1.0, ticksLeft)

    /** The first moment of a man who was not there before. On a hill his boots tip as his ankles need. */
    fun stand(plan: () -> Plan): Plan {
        for (leg in both) {
            fun misses() = plan().alone(leg.side).misses()
            if (leg.foot.slope != 0.0 && misses()) tip(leg) { !misses() }
        }
        return plan()
    }

    /** Keeps both legs within reach. The hips give a little, then a heel rises, and at last the boot lets go. */
    fun fit(last: Plan, now: Plan, plan: () -> Plan): Plan {
        cling *= 0.75
        // He bends his knees while he turns, so that his feet can stand wide.
        val deepest = min(DEEPEST, sink + if (course.goal.stand > 1) 0.018 else 0.010)
        var most = min(sink + 0.01, 0.045 * min(1.0, abs(course.toTurn)))
        val pitches = both.associateWith { it.foot.pitch }
        for (leg in both) if (leg.planted) {
            val hip = hips(plan()).of(leg.side) + Vec3.UP * sink
            fun short() = tooHigh(hip, boot(leg.foot).ankle)
            // On a slope one boot of a walker may be far below him, and his hips come down for it faster.
            val deepest = if (ledge) min(DEEPEST_ON_SLOPE, sink + 0.04) else if (course.goal.stand > 1 && (rise != 0.0 || leg.foot.slope != 0.0)) min(DEEPEST_ON_SLOPE, sink + 0.07) else deepest
            // With a heel to rise on, his hips stay level.
            val give = if (abs(forward(leg.foot.yaw) dot course.travel) > 0.8) sink else deepest
            while (short() > give && rock(leg)) Unit
            if (short() <= deepest) most = max(most, short()) else snatch(leg, pitches.getValue(leg))
        }
        sink = max(most, sink - 0.010)
        for (leg in both) if (leg.planted) {
            // Only his own boot and the cling change in here, so the same question need not be asked twice.
            var asked: Foot? = null
            var clung = cling
            var answer = false
            fun misses(): Boolean {
                if (asked !== leg.foot || clung !== cling) answer = plan().misses(leg.side)
                asked = leg.foot
                clung = cling
                return answer
            }
            fun strains(eighths: IntRange = 1..7) = now.foot(leg.side).planted && eighths.any { blend(last, now, plan(), it / 8.0).misses(leg.side) }
            // A boot that lands in this tick does not carry him before the end of it.
            val lonely = !other(leg).planted || other(leg).foot.since > 0
            // His weight stays with a walker's only standing foot until the other one is down.
            val alone = course.goal.stand > 1 && course.gait != Gait.STILL && !other(leg).planted
            val back = leg.foot.at - course.root
            var pulls = 0
            // An ankle that bends no further brings the heel up.
            var rocks = 0
            // A man at rest steps home instead, but never takes away the only boot that carries him, and on steps or a hill a heel may stay up.
            val most = if (course.gait != Gait.STILL) 6 else if (lonely || ledge || leg.foot.slope != 0.0) 14 else 0
            // Crouched on a hill a boot before him may have to come down on its heel instead, so he takes the nearest way it can stand.
            if (course.low.at > 0 && leg.foot.slope != 0.0 && misses()) tip(leg) { !misses() }
            while (rocks++ < most && misses() && rock(leg, course.gait == Gait.STILL)) Unit
            // On a slope it has to bend further, and all through the tick, so the heel may rise twice as far.
            val bends = leg.foot.slope > 0 || leg.foot.slope < 0 && course.goal.stand <= 1
            while ((bends || ledge && course.gait != Gait.STILL) && rocks++ < 13 && (misses() || strains(if (course.goal.stand > 1 && rise > 0) 4..4 else 1..7)) && rock(leg, course.gait == Gait.STILL)) Unit
            // Where that is not enough, a runner's boot, or a walker's downhill, takes the nearest way it can stand all through the tick.
            if (course.gait != Gait.STILL && leg.foot.slope != 0.0 && (course.goal.stand <= 1 || rise < 0) && (misses() || strains())) tip(leg) { !misses() && !strains() }
            // Crouched, his only boot rises on its toes before he lets it go.
            var rises = 0
            while (alone && creeps && rises++ < 12 && misses()) rock(leg, true)
            while (alone && pulls++ < 12 && cling.length < 0.14 && misses()) cling += back * (0.01 / back.length)
            // On the way through the tick he can be out of reach too, when the heel comes up fast.
            if (misses() || now.foot(leg.side).planted && blend(last, now, plan(), 0.5).misses(leg.side, 0.006)) snatch(leg, pitches.getValue(leg))
        }
        // A swinging boot does not have to lie along the hill, so it tips as far as his ankle needs, or it would whip.
        if (rise >= 0 && course.gait != Gait.STILL || course.low.at > 0) for (leg in both) if (!leg.planted && leg.foot.slope != 0.0) {
            fun held() = !plan().with(leg.side, leg.foot.copy(planted = true)).misses(leg.side)
            if (!held()) tip(leg, ::held)
        }
        val next = plan()
        return meet(right, now, next, last).let { meet(left, now, it, last) }
    }

    /** A boot behind him rises on its toes. Backing off, a boot before him rocks back on its heel. The heel also rises where the ankle [bends] no further. Answers false when it rocks no further. */
    private fun rock(leg: Leg, bends: Boolean = false): Boolean {
        val foot = leg.foot
        val ahead = forward(foot.yaw)
        val along = ahead dot course.travel
        val by = when {
            bends -> -0.04
            foot.slope > 0 && along > -0.5 -> -0.04
            (course.root - foot.at) dot ahead > (if (along > -0.5) -0.1 else 0.1) -> -0.04
            along < 0 -> 0.04
            else -> return false
        }
        if (foot.pitch !in -1.15..0.45) return false
        leg.foot = foot.copy(pitch = foot.pitch + by, roll = foot.roll + by)
        return true
    }

    /** Tips a boot as little as it takes to stand, forward or back. When nothing helps it stays as it was. */
    private fun tip(leg: Leg, stands: () -> Boolean) {
        val foot = leg.foot
        for (n in 1..29) for (by in listOf(-0.04 * n, 0.04 * n)) if (foot.pitch + by in -1.15..0.45) {
            leg.foot = foot.copy(pitch = foot.pitch + by, roll = foot.roll + by)
            if (stands()) return
        }
        leg.foot = foot
    }

    private fun Plan.misses(side: Side, most: Double = 0.002) = missOf(this, side) > most

    /** A boot meets the ground no sooner, and leaves it no later, than its leg can reach. */
    private fun meet(leg: Leg, now: Plan, next: Plan, last: Plan): Plan {
        val lands = leg.planted
        if (lands == now.foot(leg.side).planted) return next
        val held = if (lands) leg.foot else now.foot(leg.side)
        fun reaches(at: Double): Boolean {
            val moment = blend(last, now, next, at)
            return !moment.with(leg.side, held.copy(pitch = moment.foot(leg.side).pitch)).misses(leg.side)
        }
        // Where the other boot lands in this tick, this one holds on for as long as it reaches.
        val waits = !lands && other(leg).planted && !now.foot(other(leg).side).planted
        var since = if (waits) max(leg.foot.since, LATEST) else leg.foot.since
        while ((if (lands) since < 1.0 else since > 0.0) && !reaches(since)) since = (since + if (lands) 0.125 else -0.125).coerceIn(0.0, 1.0)
        leg.foot = leg.foot.copy(since = since)
        return next.with(leg.side, leg.foot)
    }

    private fun Plan.with(side: Side, foot: Foot) = if (side == Side.LEFT) copy(left = foot) else copy(right = foot)
}

package app.sherdil.actors.walk

import app.sherdil.rules.Body
import app.sherdil.rules.DT
import app.sherdil.rules.Gait
import app.sherdil.rules.Player
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.Steps
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

enum class Side(internal val sign: Double) { LEFT(-1.0), RIGHT(1.0) }

/** A foot met the ground during this tick. Sound and snow prints use it. */
data class Contact(val foot: Side, val at: P3, val surface: Surface, val tick: Long)

/** No legal move covers more ground in one tick. Anything longer is a new place. */
private const val LONGEST_MOVE = 0.35

/** Below this many metres per second he shuffles, because a full stride would leave a foot in the air for seconds. */
private const val SHUFFLE = 0.4

/** A foot swings home in this many ticks once he has stopped. */
private const val HOME_TICKS = 6

/** Moves one body's limbs by what the finished ticks of the world show. It only reads the world. */
class Walker(val id: Long, private val build: Build = Build(), seed: Long = 0) {
    private val habits = Habits(id, seed)

    /** Steps covered since the start. It grows only with ground really covered. */
    var phase = 0.0
        private set

    /** The feet that landed in the last observed tick. */
    var contacts: List<Contact> = emptyList()
        private set

    private var tick = -1L
    private var before: Plan? = null
    private lateinit var last: Plan
    private lateinit var now: Plan

    private var root = Vec2(0.0, 0.0)
    private var step = Vec2(0.0, 0.0)
    private var travel = Vec2(0.0, -1.0)
    private var gait = Gait.STILL
    private var backwards = false
    private var aim = 0.0

    /** The turn from the aim to the way the legs work. Backing off, they work the other way round. */
    private var twist = 0.0
    private var stride = strideOf(Stance.STAND, Gait.STILL)
    private val left = Leg(Side.LEFT)
    private val right = Leg(Side.RIGHT)
    private val legs = listOf(left, right)

    private val driftX = Spring(0.0, 12.0)
    private val driftY = Spring(0.0, 12.0)
    private val leanX = Spring(0.0, 9.0)
    private val leanY = Spring(0.0, 9.0)
    private val hips = Spring(0.0, 13.0)
    private val chest = Spring(0.0, 15.0)
    private val head = Spring(0.0, 18.0)
    private val ground = Spring(0.0, 14.0)
    private val shift = Spring(0.0, 14.0)
    private var bob = 0.0
    private var sway = 0.0
    private var calm = 0.0

    /** One leg's place in its cycle. */
    private inner class Leg(val side: Side) {
        var foot = Foot(Vec2(0.0, 0.0), 0.0, 0.0, 0.0)

        /** Steps since this foot landed. It lands again at 2. */
        var cycle = 0.0
        var swing = 0.0
        val planted get() = foot.planted

        /** How far ahead of the hips it landed, how long it may stay and how it rolls. These belong to the plant, not to the gait that follows. */
        var ahead = 0.0
        var stay = 0.0
        var toeOff = 0.0

        /** Metres since the hips were as far behind this foot as when it landed. */
        val used get() = ahead + ((root - foot.at) dot travel)

        fun error(home: Foot) = distance(foot.at, home.at) + 0.2 * abs(turn(foot.yaw, home.yaw))
    }

    private fun other(leg: Leg) = if (leg === left) right else left

    /** Call once after every finished tick. The same tick again changes nothing. */
    fun observe(world: World) {
        val body = (if (world.soldier.id == id) world.soldier else world.foe(id)) ?: return
        if (before != null && world.tick == tick && body.pos == root) return
        val moved = body.pos - root
        val follows = before != null && world.tick == tick + 1 && moved.length <= LONGEST_MOVE
        tick = world.tick
        contacts = emptyList()
        if (!follows) return standAt(world, body)

        root = body.pos
        val metres = moved.length
        val started = readTravel(body, moved, metres)
        val stepMetres = Steps.length(body.stance, gait)
        val steps = metres / stepMetres
        phase += steps
        aim = aimOf(world, body)
        face()
        val target = strideOf(body.stance, gait)
        stride = stride.toward(target, 0.3)
        if (started) setOff(target, metres, stepMetres)
        // The foot that lands comes first, so that the other one knows it may go.
        for (leg in if (left.cycle > right.cycle) legs else legs.asReversed()) {
            if (gait == Gait.STILL) settle(world, leg) else stepOn(world, leg, steps, stepMetres)
        }
        balance(world)
        val plan = withinReach()
        before = last
        last = now
        now = plan
    }

    /** The figure a share of the way from the tick before to the last one. */
    fun sample(fraction: Double): Figure {
        val start = checkNotNull(before) { "Observe a tick first" }
        return build.solve(blend(start, last, now, fraction))
    }

    private fun standAt(world: World, body: Body) {
        root = body.pos
        step = Vec2(0.0, 0.0)
        travel = forward(body.heading)
        aim = aimOf(world, body)
        twist = 0.0
        gait = Gait.STILL
        backwards = false
        stride = strideOf(body.stance, gait)
        for (spring in listOf(driftX, driftY, shift)) spring.jumpTo(0.0)
        for (spring in listOf(hips, chest, head)) spring.jumpTo(aim)
        leanX.jumpTo(travel.x * stride.lean)
        leanY.jumpTo(travel.y * stride.lean)
        ground.jumpTo(world.terrain.height(root))
        bob = 0.0
        sway = 0.0
        calm = 0.0
        for (leg in legs) {
            leg.foot = home(world, leg.side)
            leg.cycle = 0.0
        }
        now = plan()
        last = now
        before = now
    }

    /** Reads speed and direction from the ground covered. Answers whether he has just set off. */
    private fun readTravel(body: Body, moved: Vec2, metres: Double): Boolean {
        val change = moved - step
        step = moved
        // The hips keep some of their old speed for a moment. That is his weight.
        driftX.speed = (driftX.speed - change.x / DT * 0.6).coerceIn(-3.6, 3.6)
        driftY.speed = (driftY.speed - change.y / DT * 0.6).coerceIn(-3.6, 3.6)
        val speed = metres / DT
        val was = gait
        // A little slack, so that a speed on the border does not flicker.
        fun atLeast(limit: Double, from: Gait) = speed >= if (was >= from) limit * 0.93 else limit * 1.07
        gait = when {
            !atLeast(SHUFFLE, Gait.WALK) -> Gait.STILL
            atLeast((Player.RUN + Player.SPRINT) / 2, Gait.SPRINT) -> Gait.SPRINT
            atLeast((Player.WALK + Player.RUN) / 2, Gait.RUN) -> Gait.RUN
            else -> Gait.WALK
        }
        if (gait != Gait.STILL) travel = moved * (1 / metres)
        calm = if (gait == Gait.STILL && !(body is Soldier && body.aim.target != null)) (calm + 0.05).coerceAtMost(1.0) else (calm - 0.15).coerceAtLeast(0.0)
        return was == Gait.STILL && gait != Gait.STILL
    }

    private fun aimOf(world: World, body: Body): Double {
        val target = (body as? Soldier)?.aim?.target?.let(world::foe) ?: return body.heading
        return if (target.pos == body.pos) body.heading else headingOf(target.pos - body.pos)
    }

    /** Hips, chest and neck share the turn between where he goes and where he aims. */
    private fun face() {
        val off = turn(aim, headingOf(travel))
        if (gait == Gait.STILL) backwards = false
        else backwards = abs(off) > if (backwards) 1.6 else 1.85
        twist = if (gait == Gait.STILL) 0.0 else if (backwards) turn(PI, off) else off
        hips.turnTo(aim + 0.62 * twist)
        chest.turnTo(aim + 0.2 * twist)
        head.turnTo(aim + calm * habits.glance(tick))
    }

    /** Where a boot rests beside the root. */
    private fun home(world: World, side: Side): Foot {
        val at = root + right(aim) * (side.sign * stride.width) + forward(aim) * (side.sign * -0.03)
        return print(world.terrain, build, at, aim + side.sign * 0.12)
    }

    /** Where a boot will meet the ground, as many steps from now as are left of its swing. */
    private fun landing(world: World, side: Side, stepsLeft: Double, metres: Double): Foot {
        val yaw = aim + 0.92 * twist
        val at = root + travel * (stepsLeft * metres + stride.ahead) + right(hips.at) * (side.sign * stride.width)
        return print(world.terrain, build, at, yaw + side.sign * 0.09)
    }

    /** Chooses the foot that goes first. The other one carries him and leaves the ground in the new gait's own time. */
    private fun setOff(target: Stride, metres: Double, stepMetres: Double) {
        val sideways = travel dot right(hips.at)
        val first = legs.filter { !it.planted }.maxByOrNull { it.swing }
            ?: if (abs(sideways) > 0.5) (if (sideways > 0) right else left)
            else legs.minBy { (it.foot.at - root) dot travel }
        val other = if (first === left) right else left
        first.ahead = target.ahead
        first.toeOff = target.toeOff * 0.6
        // One tick to move his weight over, then the foot goes.
        first.stay = first.used + metres * 0.5
        other.ahead = target.ahead
        other.toeOff = target.toeOff
        other.stay = target.stand * stepMetres
        // The first step is a short one, and it lands just before the other foot has to go.
        val left = if (other.planted) (other.stay - other.used) / stepMetres + 1 - target.stand else (1 - first.swing) * 0.8
        first.cycle = 2 - (left - 0.13).coerceIn(0.4, 1.0)
        other.cycle = first.cycle - 1
    }

    /** Moves one foot through its cycle by the ground covered. */
    private fun stepOn(world: World, leg: Leg, steps: Double, stepMetres: Double) {
        leg.cycle += steps
        var fresh = steps
        if (leg.planted) {
            // A walker never lets go before the other foot carries.
            val alone = stride.stand > 1 && !other(leg).planted
            if (leg.used < leg.stay || alone) return roll(leg, rolled(leg), 0.45)
            roll(leg, rolled(leg), 0.45)
            leg.swing = 0.0
            fresh = min(steps, (leg.used - leg.stay) / stepMetres)
            // It lands a whole step after the other foot, so a disturbed rhythm heals. However late it leaves, it needs time in the air.
            if (other(leg).planted) leg.cycle = other(leg).cycle + 1
            leg.cycle = min(leg.cycle, 1.75)
        }
        val left = 2 - leg.cycle
        val swing = 1 - (1 - leg.swing) * left / (left + fresh)
        if (left <= 0) leg.cycle -= 2
        val since = if (left <= 0) 1 + left / steps else 1 - fresh / steps
        carry(world, leg, if (left <= 0) 1.0 else swing, landing(world, leg.side, left, stepMetres), since)
        if (leg.planted) {
            leg.ahead = stride.ahead
            leg.stay = stride.stand * stepMetres
            leg.toeOff = if (backwards) 0.2 else stride.toeOff
        }
    }

    /** The roll of a planted boot: down from the heel, flat, then up from the heel onto the toe. */
    private fun rolled(leg: Leg): Double {
        val share = leg.used / leg.stay
        val push = ((share - 0.5) / 0.5).coerceIn(0.0, 1.0)
        return if (share < 0.17) leg.foot.pitch else leg.toeOff * push * (0.4 + 0.6 * push)
    }

    private fun roll(leg: Leg, to: Double, most: Double) {
        val pitch = leg.foot.pitch
        val next = pitch + (to - pitch).coerceIn(-most, most)
        // The sole meets the ground before the other end of the boot lifts.
        leg.foot = leg.foot.copy(pitch = if (pitch * next < 0) 0.0 else next)
    }

    /** After a stop, and while he only creeps, single short steps bring each boot home. */
    private fun settle(world: World, leg: Leg) {
        val home = home(world, leg.side)
        if (leg.planted) {
            val error = leg.error(home)
            val other = other(leg)
            if (error < 0.06 || !other.planted || error < other.error(home(world, other.side))) return roll(leg, 0.0, 0.2)
            leg.swing = 0.0
        }
        // From far behind it takes a little longer, because a boot has a top speed.
        val ticks = max((1 - leg.swing) * HOME_TICKS, distance(leg.foot.at, home.at) / 0.13)
        val swing = if (ticks <= 1.01) 1.0 else leg.swing + (1 - leg.swing) / ticks
        carry(world, leg, swing, home, if (leg.planted) 0.0 else 1.0)
    }

    /**
     * Moves a swinging boot by its share of the way that is left. So a goal that moves bends the path and never makes the boot jump.
     */
    private fun carry(world: World, leg: Leg, swing: Double, goal: Foot, late: Double) {
        val foot = leg.foot
        val done = glide(leg.swing)
        val share = if (swing > 0.999) 1.0 else (glide(swing) - done) / (1 - done)
        val way = (goal.at - foot.at) * share
        val at = foot.at + way * min(1.0, FASTEST_BOOT / max(way.length, FASTEST_BOOT))
        val yaw = foot.yaw + (turn(foot.yaw, goal.yaw) * share).coerceIn(-FASTEST_TWIST, FASTEST_TWIST)
        leg.swing = swing
        // The last piece of a long way still takes its time.
        val since = if (swing > 0.999) max(late, min(1.0, way.length / FASTEST_BOOT)) else late
        if (swing > 0.999) {
            val strike = if (gait == Gait.STILL) 0.0 else if (backwards) -0.25 else stride.heelStrike
            leg.foot = print(world.terrain, build, at, yaw).copy(pitch = strike, since = since)
            val sole = build.sole(leg.foot)
            val touch = if (strike < 0) sole.ball else sole.heel
            contacts = contacts + Contact(leg.side, touch, world.terrain.surface(Vec2(touch.x, touch.z)), tick)
            return
        }
        val strike = if (gait == Gait.STILL) 0.1 else if (backwards) -0.25 else stride.heelStrike
        leg.foot = Foot(
            at, yaw,
            foot.heelY + (goal.heelY - foot.heelY) * share,
            foot.ballY + (goal.ballY - foot.ballY) * share,
            foot.pitch + (strike - foot.pitch) * share,
            height(swing, distance(at, goal.at)),
            planted = false, since = since,
        )
    }

    /** How high a boot swings. It stays clear of the ground until the last moment, so that it comes down instead of scraping. */
    private fun height(swing: Double, far: Double) =
        stride.lift * 6.75 * swing * (1 - swing) * (1 - swing) + 0.03 * min(1.0, min(swing / 0.15, max((1 - swing) / 0.1, far / 0.1)))

    /** Settles the hips and the trunk over the feet. */
    private fun balance(world: World) {
        ground.follow(world.terrain.height(root))
        val beat = 2 * PI * (left.cycle + 0.05)
        bob += (stride.bob * StrictMath.cos(beat) + stride.bobLate * StrictMath.sin(beat) - bob) * 0.7
        // Over the foot that has just landed, and there before the other one lifts.
        sway += (stride.sway * StrictMath.sin(PI * (right.cycle + 0.1)) - sway) * 0.7
        shift.follow(if (gait == Gait.STILL && left.planted != right.planted) (if (left.planted) -0.035 else 0.035) else 0.0)
        driftX.follow(0.0)
        driftY.follow(0.0)
        val lean = stride.lean * if (backwards) -0.3 else 1.0
        leanX.follow(travel.x * lean)
        leanY.follow(travel.y * lean)
    }

    private fun plan(): Plan {
        val drift = Vec2(driftX.at, driftY.at)
        // The shoulders stay behind when the hips run on, and go first when he sets off.
        val lean = Vec2(leanX.at, leanY.at) - drift * 1.1
        return Plan(
            root, drift + right(hips.at) * (sway + shift.at), ground.at + stride.hips + bob, hips.at, chest.at, head.at, lean,
            habits.breath(tick) * 0.05, stride.arms, stride.elbow, left.foot, right.foot,
        )
    }

    /** Keeps both legs within reach. A heel rises first, then the hips give a little, and at last the boot lets go. */
    private fun withinReach(): Plan {
        var plan = plan()
        var drop = 0.0
        for (leg in legs) if (leg.planted) {
            val hip = build.hips(plan).of(leg.side)
            fun gap() = hip - build.sole(leg.foot).ankle
            val behind = (root - leg.foot.at) dot forward(leg.foot.yaw) > 0
            while (behind && gap().length > build.reach && leg.foot.pitch > -1.25) leg.foot = leg.foot.copy(pitch = min(0.0, leg.foot.pitch) - 0.04)
            val gap = gap()
            val level = min(build.reach, Vec2(gap.x, gap.z).length)
            val short = gap.y - sqrt(build.reach * build.reach - level * level)
            if (short < 0.03) drop = max(drop, short)
            else {
                leg.swing = 0.0
                leg.foot = leg.foot.copy(planted = false, since = 1.0)
            }
        }
        plan = plan()
        plan = plan.copy(height = plan.height - drop)
        for (leg in legs) plan = plan.meeting(leg)
        return plan
    }

    /** A boot meets the ground no sooner, and leaves it no later, than its leg can reach. */
    private fun Plan.meeting(leg: Leg): Plan {
        val landing = foot(leg.side).planted
        if (landing == now.foot(leg.side).planted) return this
        val held = if (landing) foot(leg.side) else now.foot(leg.side)
        fun reaches(at: Double): Boolean {
            val moment = blend(last, now, this, at)
            val ankle = build.sole(held.copy(pitch = moment.foot(leg.side).pitch)).ankle
            return (build.hips(moment).of(leg.side) - ankle).length <= build.reach + 0.003
        }
        var since = leg.foot.since
        while ((if (landing) since < 1.0 else since > 0.0) && !reaches(since)) since = (since + if (landing) 0.125 else -0.125).coerceIn(0.0, 1.0)
        leg.foot = leg.foot.copy(since = since)
        return if (leg.side == Side.LEFT) copy(left = leg.foot) else copy(right = leg.foot)
    }
}

/** The fastest a boot can move in one tick, in metres. */
private const val FASTEST_BOOT = 0.5

/** And the furthest it can turn. */
private const val FASTEST_TWIST = 0.6

/** The way of a swinging boot. It leaves and lands with little speed over the ground. */
private fun glide(swing: Double) = ease((swing - 0.03) / 0.97)

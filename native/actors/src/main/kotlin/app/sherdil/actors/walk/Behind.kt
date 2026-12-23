package app.sherdil.actors.walk

import app.sherdil.actors.rig.Side
import app.sherdil.rules.Action
import app.sherdil.rules.Body
import app.sherdil.rules.Gait
import app.sherdil.rules.Guard
import app.sherdil.rules.Shelter
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign

/** One quick flat step takes so many ticks. */
private const val STEP_TICKS = 3

/** Out of high cover and back he has to be faster, and in his first step along the wall too. */
private const val DART_TICKS = 2

/** Along the wall his feet pass each other. Each step takes so many ticks, and his first one is quicker. */
private const val WALK_TICKS = 6
private const val FIRST_TICKS = 3

/** While his hips still turn his steps are shorter. */
private const val TURNING_TICKS = 4

/** For that he turns his hips so far into the way he goes, and his chest less, in radians. His eyes hardly leave the wall. */
private const val HIPS_ALONG = 1.0
private const val CHEST_ALONG = 0.35
private const val GAZE_ALONG = 0.17

/** Then neither boot is the hind one: both stand this far to the side and behind the middle of him. */
private const val WALK_WIDE = 0.095
private const val WALK_BEHIND = 0.095

/** His shoulders turn against his hips, in radians for each metre between his boots. */
private const val CHEST_SWINGS = 0.4

/** He rises this much over the boot that carries him. */
private const val WALK_RISE = 0.065

/** How high the boot goes on the way. */
private const val STEP_LIFT = 0.055

/** Where his boots stand from the middle of him: to each side, the left one ahead and the right one behind. */
private const val WIDE = 0.14
private const val LEFT_AHEAD = 0.01
private const val RIGHT_BEHIND = 0.20

/** The heel of the hind boot comes up when he tucks in, in radians. */
private const val HIND_HEEL = -0.55

/** He bends his elbows this much more for each step down, in radians, so that his hands stay clear of the wall. */
internal const val HANDS_IN = 0.45

/** How he sets that boot, seen from a place where he looks north. */
internal fun tucked(side: Side) =
    if (side == Side.LEFT) Foot(Vec2(-WIDE, -LEFT_AHEAD), -0.10, 0.0, 0.0) else Foot(Vec2(WIDE, RIGHT_BEHIND), 0.30, 0.0, 0.0, HIND_HEEL)

/** So much further his back bends once he is down, in radians. It takes the end of the drop and brings the helmet below the edge. */
internal const val GIVES = 0.31
private const val GIVE_SPEED = 4.2

/** How far he leans out round the edge of high cover, in radians. */
private const val ROUND_THE_EDGE = 0.26

/**
 * A man behind cover. He faces it with one boot behind the other. Along the wall he turns his hips into the way he goes and
 * walks low, one foot passing the other. A boot leaves the ground only while the other one carries him.
 */
internal class Behind : Floor() {
    private class Boot(val side: Side, var foot: Foot) {
        /** Ticks until it lands. */
        var left = 0

        /** Ticks the whole step takes. */
        var whole = STEP_TICKS
        var landed = false
    }

    override var owns = false
        private set
    override var contacts: List<Contact> = emptyList()
        private set
    override val handover get() = now.let { Handover(it.left, it.right, (it.root + it.drift + right(it.hips) * it.sway).at(it.height), it.hips, it.lean, it.bow, it) }

    private val low = Lowering()
    private lateinit var before: Plan
    private lateinit var last: Plan
    private lateinit var now: Plan
    private var boots = emptyList<Boot>()
    private var moved = Vec2(0.0, 0.0)
    private var leaned = Vec2(0.0, 0.0)
    private var pace = STEP_TICKS
    private var runs = false

    /** Where a boot lands so many ticks from now. */
    private var goes: (Boot, Int) -> Foot = { boot, _ -> boot.foot }

    /** How much he walks along the wall: 1 to the right, -1 to the left, 0 not at all. */
    private var along = Spring(0.0, 20.0)
    private var bob = Spring(0.0, 14.0)
    private var chest = Spring(0.0, 16.0)
    private var gaze = Spring(0.0, 20.0)
    private var starts = false

    /** Ticks since he last moved. */
    private var rests = 0
    private var hips = Spring(0.0, 13.0)
    private var driftX = Spring(0.0, 12.0)
    private var driftY = Spring(0.0, 12.0)
    private var leanX = Spring(0.0, 14.0)
    private var leanY = Spring(0.0, 14.0)
    private var height = Spring(0.0, 14.0)
    private var sway = Spring(0.0, 16.0)
    private var give = Spring(0.0, 14.0)
    private var wasDown = false
    private lateinit var habits: Habits

    override fun observe(world: World, body: Body, from: Handover) {
        contacts = emptyList()
        low.observe(body)
        val shelter = (body as? Soldier)?.shelter
        val walksOff = shelter == null || shelter.guard == Guard.PEEKING && shelter.ticks == 0 && body.gait != Gait.STILL
        val wasMine = owns
        // He pushes himself up and turns before he walks off. Whoever takes him next finds both boots on the ground.
        val rises = low.at > RISEN || abs(turn(hips.at, body.heading)) > TURNED
        val upright = body.stance != Stance.PRONE && (body as? Soldier)?.change?.to != Stance.PRONE && (body as? Soldier)?.action !is Action.Roll && (body as? Soldier)?.action !is Action.Climb
        owns = !walksOff || wasMine && upright && (rises || boots.any { !it.foot.planted })
        if (!owns) return
        if (!wasMine) take(from, body)
        else {
            before = last
            last = now
        }
        val old = last.root
        val change = (body.pos - old) - moved
        moved = body.pos - old
        val dart = aim(shelter)
        // His weight stays behind for a moment when the rest of him goes.
        val lag = if (dart != null) 38.0 else 12.0
        driftX.speed -= change.x * lag
        driftY.speed -= change.y * lag
        starts = dart == null && change.length > SETS_OFF
        rests = if (moved.length < 0.005) rests + 1 else 0
        runs = walksOff && moved.length > RUNS
        val aside = moved dot right(body.heading)
        val walks = shelter != null && dart == null && !walksOff && abs(aside) > 0.005 && low.at > 1
        along.follow(if (walks) sign(aside) else 0.0)
        pace = if (walks) if (starts) FIRST_TICKS else abs(turn(hips.at, body.heading + HIPS_ALONG * sign(aside))).let { if (it > 0.3) TURNING_TICKS else if (it > 0.1) WALK_TICKS - 1 else WALK_TICKS } else if (dart != null || starts || walksOff) DART_TICKS else STEP_TICKS
        // Out of the crouch he turns no faster than his feet can follow.
        val faced = hips.at
        val wish = body.heading + HIPS_ALONG * along.at
        hips.turnTo(wish)
        if (abs(hips.at - faced) > MOST_TURN) {
            hips.at = faced + sign(hips.at - faced) * MOST_TURN
            hips.speed = 0.0
        }
        for (boot in boots) boot.landed = false
        waits(faced)
        step(world, body, dart, wish)
        waits(faced)
        now = pose(world, body, shelter?.lean ?: Vec2(0.0, 0.0))
    }

    override fun sample(fraction: Double) = solve(blend(before, last, now, fraction))

    /** Somebody else moves him in this tick, and leaves him standing or crouched. From there he goes on down behind his cover. */
    fun release(body: Body) {
        owns = false
        low.leftAt(body)
    }

    private fun take(from: Handover, body: Body) {
        val plan = from.plan()
        before = plan
        last = plan
        now = plan
        moved = Vec2(0.0, 0.0)
        leaned = (body as? Soldier)?.shelter?.lean ?: Vec2(0.0, 0.0)
        habits = Habits(body.id, 0)
        boots = Side.entries.map { side -> Boot(side, plan.foot(side)).also { if (!it.foot.planted) it.left = STEP_TICKS - 1 } }
        hips = Spring(plan.hips, 13.0)
        // What the walker had on top of a man who simply is this low fades away.
        val bow = forward(plan.hips)
        val drift = plan.drift + bow * backAt(low.at)
        driftX = Spring(drift.x, 12.0)
        driftY = Spring(drift.y, 12.0)
        val lean = plan.lean - bow * plan.bow
        leanX = Spring(lean.x, 14.0)
        leanY = Spring(lean.y, 14.0)
        height = Spring(0.0, 14.0)
        sway = Spring(plan.sway, 16.0)
        give = Spring(plan.stoop, 14.0)
        along = Spring(0.0, 20.0)
        bob = Spring(0.0, 14.0)
        chest = Spring(plan.chest, 16.0)
        rests = 0
        gaze = Spring(plan.head, 20.0)
        wasDown = low.at >= 2
    }

    /** How far he still has to go to the side to look round the edge, or back again. */
    private fun aim(shelter: Shelter?): Vec2? {
        val lean = shelter?.lean ?: Vec2(0.0, 0.0)
        val was = leaned
        leaned = lean
        val by = lean - was
        return when {
            by.length < 1e-9 -> null
            (by dot lean) > 0 -> by * (max(0.0, OUT - lean.length) / by.length)
            else -> lean * -1.0
        }
    }

    private fun home(terrain: Terrain, side: Side, at: Vec2, heading: Double, walk: Double): Foot {
        val ahead = mixed(if (side == Side.LEFT) LEFT_AHEAD else -RIGHT_BEHIND, -WALK_BEHIND, walk)
        val yaw = mixed(if (side == Side.LEFT) -0.10 else 0.30, side.sign * 0.08, walk)
        return print(terrain, at + right(heading) * (side.sign * mixed(WIDE, WALK_WIDE, walk)) + forward(heading) * ahead, heading + yaw)
    }

    private fun step(world: World, body: Body, toGo: Vec2?, wish: Double) {
        val terrain = world.ground(body)
        // His feet go ahead of his hips when he turns, but not so far between his walk along the wall and his rest.
        val turns = abs(turn(hips.at, body.heading)) > 0.1 && abs(along.at) > 0.01
        val most = if (turns) 0.35 else 0.6
        val facing = hips.at + turn(hips.at, wish).coerceIn(-most, most)
        val walk = if (abs(along.at) < 0.01) 0.0 else (abs(turn(body.heading, facing)) / HIPS_ALONG).coerceAtMost(1.0)
        fun goal(boot: Boot, ticks: Int): Foot {
            // On a longer way he lands ahead of where he belongs by half of what he covers until the next step.
            val stride = moved * (ticks + (pace + 1) / 2.0)
            val way = if (toGo != null && toGo.length < stride.length) toGo else stride
            val ideal = home(terrain, boot.side, body.pos + way, facing, walk)
            // No further from his hips than he can spread his legs this low, and never past the other boot.
            val across = right(facing)
            val ahead = forward(facing)
            val hip = body.pos + moved * ticks.toDouble() + Vec2(driftX.at, driftY.at)
            val spread = SPREAD + SPREAD_UP * (2 - low.at) - if (starts) 0.05 else 0.0
            var place = ((ideal.at - hip) dot across).coerceIn(-spread, spread)
            val other = boots.first { it !== boot }
            if (other.foot.planted && abs(along.at) < 0.3) place = boot.side.sign * max(boot.side.sign * place, boot.side.sign * ((other.foot.at - hip) dot across) + APART)
            val by = place - ((ideal.at - hip) dot across)
            // Forward and back his legs reach further the higher he is.
            val far = (ideal.at - hip) dot ahead
            val on = far.coerceIn(-RIGHT_BEHIND - 0.03 - REACH_UP * (2 - low.at), LEFT_AHEAD + 0.05 + REACH_UP * (2 - low.at)) - far
            // Nor does it come down with its toes further round than the leg can hold.
            val out = turn(hips.at, ideal.yaw) * boot.side.sign
            val yaw = ideal.yaw + (out.coerceIn(INWARD + SPARE, outward - SPARE) - out) * boot.side.sign
            return if (abs(by) + abs(on) + abs(yaw - ideal.yaw) < 1e-9) ideal else print(terrain, ideal.at + across * by + ahead * on, yaw)
        }
        goes = ::goal
        for (boot in boots) if (!boot.foot.planted) swing(world, body, boot, goal(boot, boot.left - 1))
        if (boots.all { it.foot.planted && !it.landed }) {
            val moves = moved.length > 0.005
            fun error(boot: Boot) = home(terrain, boot.side, body.pos + (toGo ?: moved), facing, walk).let { distance(it.at, boot.foot.at) + 0.2 * abs(turn(boot.foot.yaw, it.yaw)) }
            // The boot on the side he goes to makes the first step, so his feet never cross.
            fun leads(boot: Boot) = if (moves && (moved dot right(hips.at)) * boot.side.sign > 0) 0.02 else 0.0
            // A boot that already stands on its toes has been left behind and cannot carry him much longer.
            fun strained(boot: Boot) = if (walk > 0) 0.25 * max(0.0, -boot.foot.pitch - 0.3) else 0.0
            val next = boots.maxByOrNull { error(it) + leads(it) + strained(it) }
            if (next != null && error(next) > if (moves) 0.03 else 0.05) {
                next.left = pace
                next.whole = pace
                next.foot = next.foot.copy(planted = false, roll = 0.0, since = 0.0, speed = Vec2(0.0, 0.0), spin = 0.0, climb = 0.0)
                swing(world, body, next, goal(next, pace - 1))
            }
        }
        val hind = boots.first { it.side == Side.RIGHT }
        for (boot in boots) if (boot.foot.planted) {
            val pitch = boot.foot.pitch
            val tucked = (low.at - 1).coerceIn(0.0, 1.0)
            val wish = if (boot === hind) HIND_HEEL * tucked * (1 - abs(along.at).coerceAtMost(1.0)) else 0.0
            val next = pitch + (wish - pitch).coerceIn(-0.25, 0.25)
            boot.foot = boot.foot.copy(pitch = next, roll = next - pitch, since = if (boot.landed) boot.foot.since else 0.0)
        }
    }

    /** One tick on the smooth way that comes to rest on the goal in time. */
    private fun swing(world: World, body: Body, boot: Boot, wish: Foot) {
        val n = boot.left.toDouble()
        val foot = boot.foot
        // When he stops in the middle of a step, the boot comes down near where it is and does not fly back.
        val way = wish.at - foot.at
        val goal = if (rests > 0 && abs(along.at) > 0.02 && (way dot foot.speed) < 0 && way.length > n * TURNS_BACK) print(world.ground(body), foot.at + way * (n * TURNS_BACK / way.length), wish.yaw) else wish
        boot.left--
        val tucked = (low.at - 1).coerceIn(0.0, 1.0)
        val pitch = if (boot.side == Side.RIGHT) HIND_HEEL * tucked * (1 - abs(along.at).coerceAtMost(1.0)) else 0.0
        if (boot.left == 0) {
            boot.landed = true
            boot.foot = goal.copy(pitch = pitch, roll = 0.0, since = 1.0, climb = -4 * STEP_LIFT / boot.whole)
            contacts = contacts + Contact(boot.side, goal.at.at(goal.ballY), world.ground(body).surface(goal.at), world.tick)
            return
        }
        val share = 1 / n
        fun place(from: Double, to: Double, speed: Double) = bend(from, to, speed * n, 0.0, share)
        fun speed(from: Double, to: Double, speed: Double) = 6 * share * (1 - share) * (to - from) / n + (1 - share) * (1 - 3 * share) * speed
        val yaw = foot.yaw + turn(foot.yaw, goal.yaw)
        val left = boot.left.toDouble() / boot.whole
        boot.foot = Foot(
            Vec2(place(foot.at.x, goal.at.x, foot.speed.x), place(foot.at.y, goal.at.y, foot.speed.y)), place(foot.yaw, yaw, foot.spin),
            mixed(foot.heelY, goal.heelY, share), mixed(foot.ballY, goal.ballY, share), place(foot.pitch, pitch, foot.roll),
            max(foot.lift * (n - 1) / n, 4 * STEP_LIFT * left * (1 - left)), planted = false, since = 0.0,
            speed = Vec2(speed(foot.at.x, goal.at.x, foot.speed.x), speed(foot.at.y, goal.at.y, foot.speed.y)), spin = speed(foot.yaw, yaw, foot.spin),
            roll = speed(foot.pitch, pitch, foot.roll), climb = 4 * STEP_LIFT * (2 * left - 1) / boot.whole,
        )
    }

    private val outward get() = OUTWARD + (OUTWARD_LOW - OUTWARD) * (low.at - 1).coerceIn(0.0, 1.0)

    /** His hips turn no further over a boot that carries him than the leg can twist. They wait until it stands anew. */
    private fun waits(from: Double) {
        val by = hips.at - from
        var share = 1.0
        for (boot in boots) if (boot.foot.planted && !boot.landed) {
            // How far his toes point outward, before and after this turn.
            val before = turn(from, boot.foot.yaw) * boot.side.sign
            val change = -by * boot.side.sign
            val most = if (change < 0) before - INWARD else outward - before
            if (abs(change) > 1e-9) share = min(share, max(0.0, most) / abs(change))
        }
        if (share >= 1) return
        hips.at = from + by * share
        hips.speed *= share
    }

    private fun mixed(a: Double, b: Double, t: Double) = a + (b - a) * t

    private fun pose(world: World, body: Body, out: Vec2): Plan {
        val left = boots.first { it.side == Side.LEFT }.foot
        val right = boots.first { it.side == Side.RIGHT }.foot
        val stride = strideAt(low.at, Gait.STILL)
        val ahead = forward(hips.at)
        // The drop ends in his back: it goes on giving way for a moment when his hips are down already.
        val down = low.at >= if (wasDown) HIDDEN else 1.6
        val stoop = give.follow(if (down && wasDown) GIVES else 0.0)
        // His hips have stopped, but his shoulders still have the speed of the fall.
        if (down && !wasDown) give.speed = GIVE_SPEED
        wasDown = down
        val bow = bowAt(low.at)
        // It straightens as he rises.
        val bent = stoop * (low.at - 1).coerceIn(0.0, 1.0)
        val carries = if (left.planted == right.planted) 0.0 else if (left.planted) -0.04 else 0.04
        sway.follow(carries)
        val drift = Vec2(driftX.follow(0.0), driftY.follow(0.0))
        val up = (2 - low.at).coerceIn(0.0, 1.0)
        val edge = out * (ROUND_THE_EDGE / OUT * up)
        val lean = Vec2(leanX.follow(edge.x), leanY.follow(edge.y))
        val ground = world.ground(body).height(body.pos)
        // Only when his hips have turned into the walk does it lift him.
        val walk = (abs(turn(body.heading, hips.at)) / HIPS_ALONG * abs(along.at)).coerceAtMost(1.0)
        // He rises while the other boot passes the one that carries him.
        val across = right(body.heading)
        val passing = max(0.0, 1 - abs(across dot (right.at - left.at)) / 0.2)
        chest.turnTo(body.heading + CHEST_ALONG * along.at - CHEST_SWINGS * (across dot (right.at - left.at)) * along.at)
        gaze.turnTo(body.heading + GAZE_ALONG * along.at)
        val rise = bob.follow((walk * walk * walk) * WALK_RISE * passing)
        var plan = Plan(
            body.pos, ground, drift - ahead * backAt(low.at), sway.at, ground + stride.hips + rise, hips.at, chest.at, gaze.at,
            lean + ahead * bow, bow, habits.breath(world.tick) * 3.0, stride.arms, stride.elbow + HANDS_IN * min(low.at, 2.0), left, right, bent,
        )
        // His hips come down to a leg that would be too short.
        val short = Side.entries.filter { plan.foot(it).planted }.maxOfOrNull { tooHigh(hips(plan).of(it), boot(plan.foot(it)).ankle) } ?: 0.0
        height.at = max(short, height.follow(0.0))
        plan = plan.copy(height = plan.height - max(0.0, height.at))
        val misses = boots.map { boot ->
            if (boot.foot.planted) plan = settle(plan, boot) else missed = 0.0
            // A boot that comes down in this tick can still come down nearer to him.
            var nearer = 0
            while (boot.landed && missed > HELD && nearer++ < 16) {
                val under = plan.root + plan.drift + right(plan.hips) * (boot.side.sign * APART) + forward(plan.hips) * EASY
                val way = under - boot.foot.at
                if (way.length < 0.02) break
                boot.foot = print(world.ground(body), boot.foot.at + way * (0.02 / way.length), boot.foot.yaw).copy(pitch = boot.foot.pitch, roll = boot.foot.roll, since = 1.0, climb = boot.foot.climb)
                plan = settle(plan, boot)
            }
            if (boot.landed && missed > HELD) plan = around(world.ground(body), plan, boot)
            if (boot.foot.planted && missed > HELD && boots.none { it !== boot && it.foot.planted }) {
                plan = yields(plan, boot)
                if (missed > HELD) plan = seeks(plan, boot)
                // The other boot hurries to take over.
                if (missed > HELD) boots.first { it !== boot }.let { it.left = min(it.left, HURRIES) }
                // Whoever runs has both boots in the air for a moment.
                if (missed > LOST && !boot.landed && runs) {
                    leaves(boot)
                    swing(world, body, boot, goes(boot, pace - 1))
                    boot.foot = boot.foot.copy(since = 0.0)
                    plan = if (boot.side == Side.LEFT) plan.copy(left = boot.foot) else plan.copy(right = boot.foot)
                    missed = 0.0
                }
            }
            missed
        }
        // A boot that he cannot hold any more goes, as long as the other one carries him.
        if (boots.all { it.foot.planted }) {
            val worst = misses.max()
            val boot = boots[misses.indexOf(worst)]
            val other = boots.first { it !== boot }
            if (worst > LOST && !boot.landed && (!other.landed || misses.min() <= LOST)) {
                if (other.landed && !runs) {
                    // The other boot is down only when this tick is over, so his hips give way to this one once more.
                    if (abs(along.at) < 0.02) {
                        missed = worst
                        plan = settle(yields(plan, boot), other)
                    }
                    leaves(boot)
                } else {
                    boot.left = pace
                    boot.whole = pace
                    boot.foot = boot.foot.copy(planted = false, roll = 0.0, since = 0.0, speed = Vec2(0.0, 0.0), spin = 0.0, climb = 0.0)
                    swing(world, body, boot, goes(boot, pace - 1))
                }
                plan = if (boot.side == Side.LEFT) plan.copy(left = boot.foot) else plan.copy(right = boot.foot)
            }
        }
        return plan
    }

    private var missed = 0.0

    private fun leaves(boot: Boot) {
        boot.left = pace
        boot.whole = pace
        boot.foot = boot.foot.copy(planted = false, since = 1.0, speed = Vec2(0.0, 0.0), spin = 0.0, roll = 0.0, climb = 0.0)
    }

    /** When that is not enough, his hips look for a place to every side and further down from which the boot is held. */
    private fun seeks(plan: Plan, boot: Boot): Plan {
        val side = right(plan.hips)
        val ahead = forward(plan.hips)
        val foot = boot.foot
        var best = plan
        var aside = 0.0
        var on = 0.0
        var lower = 0.0
        var tilt = 0.0
        var step = SEEKS / 2
        fun tried(a: Double, o: Double, l: Double, t: Double): Plan {
            val rolled = foot.copy(pitch = (foot.pitch + t).coerceIn(-1.1, 0.0)).let { it.copy(roll = foot.roll + it.pitch - foot.pitch) }
            val moved = plan.copy(drift = plan.drift + side * a + ahead * o, height = plan.height - l)
            return if (boot.side == Side.LEFT) moved.copy(left = rolled) else moved.copy(right = rolled)
        }
        repeat(LOOKS) {
            if (missed <= HELD) return@repeat
            val from = doubleArrayOf(aside, on, lower, tilt)
            var better = false
            for (n in 0 until 8) {
                val to = from.copyOf()
                to[n / 2] += (if (n % 2 == 0) step else -step) * if (n / 2 == 3) TILTS else 1.0
                if (to[0] * to[0] + to[1] * to[1] > SEEKS * SEEKS || to[2] !in 0.0..SEEKS) continue
                val next = tried(to[0], to[1], to[2], to[3])
                val miss = missOf(next, boot)
                if (miss < missed) {
                    missed = miss
                    best = next
                    aside = to[0]; on = to[1]; lower = to[2]; tilt = to[3]
                    better = true
                }
            }
            if (!better) step /= 2
        }
        boot.foot = best.foot(boot.side)
        driftX.at += best.drift.x - plan.drift.x
        driftY.at += best.drift.y - plan.drift.y
        height.at += lower
        return best
    }

    /** How far this boot is from its place, whatever the other one does. */
    private fun missOf(plan: Plan, boot: Boot) =
        solve(if (boot.side == Side.LEFT) plan.copy(right = plan.right.copy(planted = false)) else plan.copy(left = plan.left.copy(planted = false))).miss

    /** His hips give way by a little to or from the only boot that carries him, so that it can stay where it is. */
    private fun yields(plan: Plan, boot: Boot): Plan {
        val way = boot.foot.at - (plan.root + plan.drift)
        if (way.length < 1e-6) return plan
        val was = boot.foot
        var best = plan
        var least = missed
        for (by in YIELDS) for (toward in listOf(by, -by)) if (least > HELD) {
            boot.foot = was
            val tried = settle(plan.copy(drift = plan.drift + way * (toward / way.length)), boot)
            if (missed < least) {
                least = missed
                best = tried
            }
        }
        boot.foot = best.foot(boot.side)
        missed = least
        driftX.at += best.drift.x - plan.drift.x
        driftY.at += best.drift.y - plan.drift.y
        return best
    }

    /** When a boot can be held neither where it comes down nor on the way to his hips, he feels round that place for the best one. */
    private fun around(terrain: Terrain, plan: Plan, boot: Boot): Plan {
        val from = boot.foot
        var best = plan
        var least = missed
        for (far in FEELS) for (n in 0 until 8) if (least > HELD) {
            boot.foot = print(terrain, from.at + forward(plan.hips + n * PI / 4) * far, from.yaw).copy(pitch = from.pitch, since = from.since, climb = from.climb)
            val tried = settle(plan, boot)
            if (missed < least) {
                least = missed
                best = tried
            }
        }
        boot.foot = best.foot(boot.side)
        missed = least
        return best
    }

    /** Folded up this low, each place of a boot allows only some angles of it. He takes the nearest one that he can hold. */
    private fun settle(plan: Plan, boot: Boot): Plan {
        fun rolled(by: Double): Plan {
            val foot = boot.foot.copy(pitch = boot.foot.pitch + by, roll = boot.foot.roll + by)
            return if (boot.side == Side.LEFT) plan.copy(left = foot) else plan.copy(right = foot)
        }
        fun miss(by: Double) = missOf(rolled(by), boot)
        var best = 0.0
        var least = miss(0.0)
        for (n in 1..ROLLS) {
            if (least < if (boot.landed) LANDS else HELD) break
            for (by in listOf(-n * ROLL, n * ROLL)) if (boot.foot.pitch + by in -1.1..1e-9) {
                val miss = miss(by)
                if (miss < least) {
                    least = miss
                    best = by
                }
            }
        }
        missed = least
        return rolled(best).also { boot.foot = it.foot(boot.side) }
    }

    private companion object {
        /** The rules take him so far out past the edge, in metres. */
        const val OUT = 0.6

        /** A boot within so many metres of its place is held. */
        const val HELD = 0.003

        /** A boot that has just come down is seen to touch the ground, so it comes closer still. */
        const val LANDS = 0.001
        const val LOST = 0.004

        /** So far to the side of his hips a boot can stand while he is tucked in, and so much further for each step up. */
        const val SPREAD = 0.20
        const val SPREAD_UP = 0.10
        const val APART = 0.12

        /** A boot that stands so far ahead of his hips is the easiest to hold. */
        const val EASY = 0.14

        /** So much more way in one tick than in the one before is a start, in metres. */
        const val SETS_OFF = 0.02

        /** When he leaves, the walker takes him from this height on, once he nearly faces where he goes. */
        const val RISEN = 0.30
        const val TURNED = 0.7

        /** In one tick, in radians. */
        const val MOST_TURN = 0.5
        const val REACH_UP = 0.12
        val FEELS = listOf(0.03, 0.06, 0.09, 0.12, 0.16)

        /** A boot in the air goes back on its way by no more than this in a tick, in metres. */
        const val TURNS_BACK = 0.05

        /** His hips go no further than this in one tick to hold a boot, in metres, and he looks round so often. */
        const val SEEKS = 0.02
        const val LOOKS = 14

        /** A boot turns by so many radians where his hips would move by a metre. */
        const val TILTS = 4.0

        /** So far his toes can point inward and outward while a boot carries him, in radians. */
        const val INWARD = -0.3
        const val OUTWARD = 0.9
        const val OUTWARD_LOW = 0.6
        const val SPARE = 0.05

        /** So many ticks are left to a boot in the air when the other one cannot be held any more. */
        const val HURRIES = 1

        /** Faster than this he runs, in metres a tick. */
        const val RUNS = 0.1
        val YIELDS = listOf(0.005, 0.010, 0.015, 0.020)
        const val ROLL = 0.05
        const val ROLLS = 20
    }
}

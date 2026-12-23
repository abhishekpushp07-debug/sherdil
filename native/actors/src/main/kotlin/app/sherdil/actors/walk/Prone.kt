package app.sherdil.actors.walk

import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.mix
import app.sherdil.actors.rig.slerp
import app.sherdil.actors.rig.smooth
import app.sherdil.rules.Body
import app.sherdil.rules.DT
import app.sherdil.rules.Gait
import app.sherdil.rules.Guard
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.StanceChange
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.forward
import app.sherdil.rules.guard
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** His body turns no faster than this along the ground, in radians a tick. */
private const val FASTEST_TURN = 0.12

/** And no more than this in all on the way down or up, in radians. The rest he turns when he lies. */
private const val MOST_TURN = 0.2

/** Lying he turns no faster than this in a tick, and he makes up for a place he has missed by this share of the way he covers. */
private const val LYING_TURN = 0.06
private const val CATCHES_UP = 0.6

/** So far his body may point away from the boot he kneels down over. */
private const val MOST_TWIST = 0.35

private fun Quat.heading() = (this * Vec3.FORWARD).let { headingOf(Vec2(it.x, it.z)) }

/** Before a wall his first knee goes back by up to this much more, and then it steps a second time and goes so far. */
private const val FIRST_STEP = 0.33
private const val SECOND_STEP = 0.58

/** On his way up the first knee stops this far behind the place that he rises to. */
private const val RISES_BEHIND = 0.05

/** On his way up a hand that has let go follows his trunk by this share in a tick. */
private const val HANDS_FOLLOW = 0.4

/** An arm or a leg. */
private data class ArmOrLeg(val side: Side, val arm: Boolean)

private val LIMBS = Side.entries.flatMap { listOf(ArmOrLeg(it, true), ArmOrLeg(it, false)) }

private fun Low.holds(limb: ArmOrLeg) = held(
    if (limb.arm) arms.getValue(limb.side).let { max(it.palmHeld, it.elbowHeld) } else legs.getValue(limb.side).let { max(it.toeHeld, it.kneeHeld) },
)

/** Moves him between his boots and his belly. */
internal class Prone : Floor() {
    /**
     * One finished tick. [down] counts from 0, on his boots, to 18, on his belly. Up there he belongs to the place [high] and down here to [low].
     * The [body] goes over from one to the other, and so does each limb while it is free. While a limb holds on to the ground its anchor stays.
     * The knee that goes back first comes down at [mid]. That is [low] unless a wall makes him lie further back than one step takes him.
     */
    private class Tick(
        val root: Vec3, val step: Vec3, val axis: Double, val down: Double, val way: Way,
        val high: Frame, val low: Frame, val mid: Frame = low, val body: Frame = high, val anchors: Map<ArmOrLeg, Frame> = LIMBS.associateWith { body },
        val glides: Boolean = false,
    )

    private var last: Tick? = null
    private var now: Tick? = null
    private var change: StanceChange? = null
    private var start: Moment? = null
    private var isNew = true

    /** How low he is when he is up again: 0 stands, 1 crouches and 2 tucks in behind his cover. */
    private var top = 0.0
    private lateinit var terrain: Terrain
    private lateinit var world: World

    /** How he sets his feet when he is up again. */
    private var feet = Feet()

    override var owns = false
        private set

    override fun observe(world: World, body: Body, from: Handover) {
        this.world = world
        terrain = world.terrain
        val root = Vec3(body.pos.x, terrain.height(body.pos), body.pos.y)
        val wanted = (body as? Soldier)?.change?.to ?: body.stance
        val goal = if (wanted == Stance.PRONE) DOWN else 0.0
        val known = now?.takeIf { it.down > 0 }
        owns = known != null || goal > 0
        start = null
        if (owns) {
            top = if ((body as? Soldier)?.guard == Guard.DUCKED) 2.0 else if (wanted == Stance.CROUCH) 1.0 else 0.0
            if (known == null) feet = from.feet
            now = follow(body, root, known ?: if (isNew && body.stance == Stance.PRONE) found(body, root) else entry(body, root, from), goal)
        }
        isNew = false
    }

    private fun follow(body: Body, root: Vec3, before: Tick, goal: Double): Tick {
        last = before
        val left = ticksLeft(body, abs(goal - before.down))
        val axis = before.axis + turn(before.axis, body.heading).coerceIn(-FASTEST_TURN, FASTEST_TURN)
        if (goal == DOWN && before.down == DOWN) return glide(body, root, before, axis)
        val down = goal + (before.down - goal) * left / (left + 1)
        // Flat on the ground nothing of him shows yet how he will stand.
        val way = if (goal == 0.0) before.way.toward(up(top), if (before.down == DOWN) 1.0 else 1.0 / (left + 1), down) else before.way
        val end = Placement(root + step(body) * left.toDouble(), axis).frame
        val wish = end * back(way.room.back)
        val second = if (way.room.again) SECOND_STEP else 0.0
        val goesDown = goal > 0
        val steps = goesDown && !way.kneels(down)
        // Once a boot or a knee stands in the new place, he goes there and nowhere else.
        val mid = when {
            steps -> way.near(before.high, wish, landed = before.anchors.getValue(way.standing).takeIf { way.at(before.down).holds(way.standing) })
            // On his way up the first knee goes ahead again.
            !goesDown && way.crawls(down) -> before.low * back(((before.low.inverse() * end.at).z + RISES_BEHIND).coerceIn(-second, 0.0))
            else -> before.mid
        }
        val low = if (steps) mid * back((mid.inverse() * wish.at).z.coerceIn(0.0, second)) else before.low
        val high = if (!goesDown && !way.stands(down)) way.near(mid, end, rises = true) else before.high
        val trunk = if (way.goesBack(down)) mid.toward(low, way.backShare(down)) else before.body.toward(if (goesDown) mid else high, way.trunkShare(before.down, down))
        val anchors = before.anchors.mapValues { (limb, anchor) ->
            val step = way.stepShare(limb, before.down, down)
            if (step != null) anchor.toward(if (limb == way.standing && !goesDown) high else if (goesDown) low else mid, step)
            else if (before.way.at(before.down).holds(limb) || way.at(down).holds(limb)) anchor
            else {
                val place = if (limb == way.leading && goesDown) mid else if (goesDown) low else if (limb.arm) trunk else high
                val share = way.freeShare(limb, before.down, down)
                anchor.toward(place, if (limb.arm && !goesDown) max(share, HANDS_FOLLOW) else share)
            }
        }
        return Tick(root, root - before.root, axis, down, way, high, low, mid, trunk, anchors)
    }

    /** Until he can crawl he glides along on his belly, and then nothing that he lies on counts as a hold. */
    private fun glide(body: Body, root: Vec3, before: Tick, axis: Double): Tick {
        val moved = root - before.root
        val turned = before.low.turn.heading().let { turn(it, body.heading) }.coerceIn(-LYING_TURN, LYING_TURN)
        val facing = before.low.turn.heading() + turned
        val pace = moved.length + abs(turned)
        if (pace < 1e-6) return Tick(root, moved, axis, DOWN, before.way, before.low, before.low)
        // Before a wall he comes no nearer, and his forearms turn no faster than he moves.
        val room = before.way.room.clear.let { it + (roomOf(world, body.pos, facing).clear - it).coerceIn(-pace, pace) }.let(::Room)
        val missed = (Placement(root, facing).frame * back(room.back)).at - before.low.at
        val place = Placement(before.low.at + missed * (1 / max(1.0, missed.length / (pace * (1 + CATCHES_UP)))), facing).frame
        return Tick(root, moved, axis, DOWN, before.way.within(room), place, place, glides = true)
    }

    private fun back(by: Double) = Frame(Vec3(0.0, 0.0, by))

    private fun Frame.toward(goal: Frame, share: Double) = Frame(mix(at, goal.at, share), slerp(turn, goal.turn, share))

    private fun step(body: Body) = Vec3(body.velocity.x, 0.0, body.velocity.y) * DT

    private fun entry(body: Body, root: Vec3, from: Handover): Tick {
        start = from.moment
        val at = root - step(body)
        val frame = Placement(at, from.heading).frame
        val top = from.moment.low(frame)
        // The boot that is behind goes back.
        val first = Side.entries.maxBy { top.legs.getValue(it).print.z }
        return Tick(at, step(body), from.heading, 0.0, Way(top, first, roomOf(world, body.pos, body.heading)), frame, frame)
    }

    /** After a jump he may be lying already. */
    private fun found(body: Body, root: Vec3): Tick {
        val room = roomOf(world, body.pos, body.heading)
        val frame = Placement(root, body.heading).frame * back(room.back)
        return Tick(root, Vec3.ZERO, body.heading, DOWN, Way(up(1.0), Side.RIGHT, room), frame, frame)
    }

    /** How many ticks he still needs. The rules count for the soldier. A foe and a man who changes his mind take as long as the way is. */
    private fun ticksLeft(body: Body, way: Double): Int {
        val before = change
        change = (body as? Soldier)?.change
        change?.let { return it.ticksLeft }
        return if (before?.ticksLeft == 1 && before.to == body.stance) 0 else max(0, StrictMath.ceil(way).toInt() - 1)
    }

    /** How he stands when he is up again, seen from his root. */
    private fun up(low: Double) = standing(Placement(), low) { side ->
        if (low > 1) tucked(side) else Foot(right(0.0) * (side.sign * (strideAt(low, Gait.STILL).width + feet.wider)) + forward(0.0) * feet.on(side), side.sign * feet.out(side), 0.0, 0.0)
    }.moment.low(Frame(Vec3.ZERO))

    private fun standing(place: Placement, low: Double, boot: (Side) -> Foot): Handover {
        val still = strideAt(low, Gait.STILL)
        val ahead = forward(place.heading)
        val root = Vec2(place.feet.x, place.feet.z)
        val back = ahead * -(backAt(low) + if (low == 1.0) SITS else 0.0)
        val bow = bowAt(low)
        val man = Handover(boot(Side.LEFT), boot(Side.RIGHT), (root + back).at(place.feet.y + still.hips), place.heading, ahead * (still.lean + bow), bow)
        // His arms are where the walker will hold them, and his hips are behind his place and not his place itself.
        return Handover(man.left, man.right, man.hips, man.heading, man.lean, bow, man.plan().copy(root = root, drift = back, arms = still.arms, elbow = still.elbow + if (low > 1) HANDS_IN * low else 0.0, stoop = if (low > 1) GIVES else 0.0))
    }

    /** Both boots stand where the last limb of the way put them. Before that nobody asks. */
    override val handover: Handover get() = now!!.let { end ->
        standing(Placement(end.body.at, end.body.turn.heading()), top) { side ->
            val leg = end.way.top.legs.getValue(side).from(end.anchors.getValue(ArmOrLeg(side, arm = false)))
            val ahead = leg.turn * Vec3.FORWARD
            print(terrain, Vec2(leg.print.x, leg.print.z), headingOf(Vec2(ahead.x, ahead.z))).copy(pitch = if (top > 1) tucked(side).pitch else 0.0)
        }
    }

    override fun sample(fraction: Double): Moment {
        val from = last!!
        val to = now!!
        start?.let { if (fraction <= 0) return it }
        if (to.down == 0.0 && fraction >= 1) return handover.moment
        fun along(of: (Vec3) -> Double) = bend(of(from.root), of(to.root), of(from.step), of(to.step), fraction)
        val way = if (from.way === to.way || fraction >= 1) to.way else from.way.toward(to.way.top, fraction)
        val down = mix(from.down, to.down, fraction)
        val shape = way.at(down)
        fun anchor(side: Side, arm: Boolean) = ArmOrLeg(side, arm).let {
            val step = to.way.stepShare(it, from.down, to.down) ?: 0.0
            val share = if (step > 0) to.way.stepShare(it, from.down, down)!! / step else fraction
            from.anchors.getValue(it).toward(to.anchors.getValue(it), share)
        }
        val root = Vec3(along { it.x }, along { it.y }, along { it.z })
        val axis = mix(from.axis, to.axis, fraction)
        return Low(
            root, axis, Placement(root, axis).frame.inverse() * from.body.toward(to.body, fraction) * shape.hips, shape.back, shape.neck,
            shape.legs.mapValues { (side, leg) -> leg.kneeling().from(anchor(side, arm = false)) },
            shape.arms.mapValues { (side, arm) -> arm.from(anchor(side, arm = true)) },
        ).solve(loaded = !to.glides)
    }
}

/** The way between his boots and his belly, from [top] and with the [first] boot going back, into the [room] he has. */
private class Way(val top: Low, private val first: Side, val room: Room) {
    private val keys = descent(top, first, room)

    fun within(room: Room) = Way(top, first, room)

    /** The hips of a standing man fall further, so everything else waits for them. */
    private val tall = tallness(top)

    /** The leg that carries him while the other one goes back. */
    val standing = ArmOrLeg(first.other, arm = false)

    /** The leg that goes back first. */
    val leading = ArmOrLeg(first, arm = false)

    /** Before a wall his legs have further to go. They then use all the time in which they are free, and not only whole ticks of it. This is their share of what is left. */
    fun stepShare(limb: ArmOrLeg, from: Double, to: Double): Double? {
        val (begins, ends) = when {
            !room.again || min(time(from), time(to)) < STANDS -> return null
            limb == standing -> STANDS to BOTH_KNEEL
            limb == leading -> BOTH_KNEEL to CRAWLS
            else -> return null
        }
        fun left(down: Double) = smooth(begins, ends, time(down)).let { if (to > from) 1 - it else it }
        val before = left(from)
        return if (before > 0) 1 - left(to) / before else 0.0
    }

    /** One boot stands where it stood. */
    fun stands(down: Double) = time(down) <= STANDS

    /** The first leg is down. */
    fun kneels(down: Double) = time(down) >= KNEELS

    /** Both knees are where he lies. */
    fun crawls(down: Double) = time(down) >= CRAWLS

    /** His trunk goes back over his knees if they have to step twice. */
    fun goesBack(down: Double) = time(down) > 2 * STANDS
    fun backShare(down: Double) = smooth(2 * STANDS, CRAWLS, time(down))

    /**
     * The place nearest to [wish] where he can go from [here]. One boot is still up, and it can stand only just behind the place he lies down in.
     * On the way up that boot comes down there. It also lets him turn only a little. A boot that was in the air can still land anywhere before him, until it has [landed].
     */
    fun near(start: Frame, wish: Frame, landed: Frame? = null, rises: Boolean = false): Frame {
        val boot = top.legs.getValue(standing.side)
        val here = if (held(boot.toeHeld)) start else landed ?: start
        val way = here.inverse() * wish.at
        val foot = keys.first { it.first == STANDS }.second.legs.getValue(standing.side).print.z
        val more = if (room.again) FIRST_STEP else 0.0
        val ahead = if (rises) -0.10 - foot - more..0.05 - foot else if (held(boot.toeHeld)) boot.print.z - 0.05..boot.print.z + more else if (landed != null) -0.12..0.0 else -0.35..0.0
        val most = turn(0.0, (here.turn.inverse() * wish.turn).heading()).coerceIn(-MOST_TURN, MOST_TURN)
        // Over a boot that points elsewhere his knee would not bend.
        val twist = if (held(boot.toeHeld)) turn(0.0, boot.turn.heading()) else 0.0
        return Frame(here * Vec3(0.0, way.y, way.z.coerceIn(ahead)), here.turn * Quat.about(Vec3.UP, -most.coerceIn(twist - MOST_TWIST, twist + MOST_TWIST)))
    }

    /** Which part of its way to the other place the trunk goes between two moments. It begins with a push and comes to rest. */
    fun trunkShare(from: Double, to: Double): Double {
        fun left(down: Double) = if (to > from) (STANDS - time(down)) / STANDS else time(down) / (2 * STANDS)
        val before = left(from)
        return if (before <= 0) 1.0 else if (before > 1) 0.0 else 1 - (max(0.0, left(to)) / before).let { it * it }
    }

    private fun time(down: Double) = (down / DOWN).let { DOWN * (it - 0.4 * tall * it * (1 - it)) }

    /** The way that begins nearer to another [goal] by that share. A boot that stands at [down] stays where it is. */
    fun toward(goal: Low, share: Double, down: Double? = null): Way {
        val stands = down != null && stands(down)
        val legs = goal.legs.mapValues { (side, leg) -> if (stands && side != first) top.legs.getValue(side).let { leg.copy(print = it.print, turn = it.turn) } else leg }
        val wanted = Low(goal.root, goal.axis, goal.hips, goal.back, goal.neck, legs, goal.arms)
        return Way(low(top) { of -> mix(of(top), of(wanted), share) }, first, room)
    }

    fun at(down: Double): Low {
        val time = time(down)
        val i = keys.indexOfLast { it.first <= time }.coerceIn(0, keys.size - 2)
        val (from, start) = keys[i]
        val (to, end) = keys[i + 1]
        val length = to - from
        return low(like = start) { of ->
            fun slope(k: Int): Double {
                if (k == 0 || k == keys.size - 1) return 0.0
                val before = (of(keys[k].second) - of(keys[k - 1].second)) / (keys[k].first - keys[k - 1].first)
                val after = (of(keys[k + 1].second) - of(keys[k].second)) / (keys[k + 1].first - keys[k].first)
                // It never goes past a key and comes back, so what is held stays put.
                return if (before * after <= 0) 0.0 else 2 * before * after / (before + after)
            }
            if (of(start) == of(end)) of(end) else bend(of(start), of(end), slope(i) * length, slope(i + 1) * length, (time - from) / length)
        }
    }

    /**
     * Which share of its way a free limb goes in the tick between two moments. It arrives at the end of the last tick before the one
     * in which it takes hold, so it comes straight down on its place.
     */
    fun freeShare(limb: ArmOrLeg, from: Double, to: Double): Double {
        val down = to > from
        val here = time(from)
        val hold = (if (down) keys else keys.asReversed()).firstOrNull { (at, low) -> (if (down) at > here else at < here) && low.holds(limb) }
        val end = hold?.first ?: if (down) DOWN else 0.0
        val next = time((to + to - from).coerceIn(0.0, DOWN))
        val left = abs(end - here) - abs(next - time(to))
        return if (left <= 0) 1.0 else (abs(time(to) - here) / left).coerceAtMost(1.0)
    }
}

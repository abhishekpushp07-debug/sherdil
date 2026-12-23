package app.sherdil.actors.walk

import app.sherdil.actors.rig.Side
import app.sherdil.rules.Action
import app.sherdil.rules.Body
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverHeight
import app.sherdil.rules.Gait
import app.sherdil.rules.Soldier
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.max
import kotlin.math.min

/** He finds the edges of the piece in steps of this many metres. */
private const val LOOK = 0.01

/** His hips above the piece while he is on it. He stays folded up and is over it quickly. */
private const val FOLDED = 0.50

/** A swinging boot clears the top by this much. */
private const val ABOVE = 0.06

/** Folded up like that he is on the ball of his boot, and in a swing the heel comes up too. In radians. */
private const val ON_TOP = -0.6
private const val TUCK = 0.5

/** Each boot is tried at places this far apart, as a share of his way. */
private const val TRIED = 0.01

/** He bends forward by this much more on top, in radians. */
private const val HUNCH = 0.15

/**
 * A man who climbs over low cover: one boot goes up on the piece, the other one passes over it to the far side, and the first one follows.
 * Every place on his way has one pose, so a man who has to turn back does the same the other way round. Anyone else goes on with [inner].
 */
internal class Over(private val inner: Floor) : Floor() {
    /** One climb: how he began it, the way, and where along it the piece begins and ends. All shares are of the whole way. */
    private class Climb(val start: Plan, val terrain: Terrain, val from: Vec2, val to: Vec2, low: List<Cover>) {
        val long = distance(from, to)
        val way = (to - from) * (1 / long)
        val heading = start.hips + turn(start.hips, headingOf(way))
        private val on = (0..(long / LOOK).toInt()).map { it * LOOK }.filter { at -> low.any { from + way * at in it.shape } }
        val near = on.firstOrNull() ?: (long / 2)
        val far = on.lastOrNull() ?: (long / 2)

        /** The boot that goes first is the one in the air, or the one ahead. */
        val first = Side.entries.maxBy { side -> start.foot(side).let { ((it.at - from) dot way) + if (it.planted) 0.0 else 1.0 } }

        val second = if (first == Side.LEFT) Side.RIGHT else Side.LEFT

        val middle = (near + far) / 2 / long

        /** When the first boot meets the top and leaves it again, and when the second one leaves the ground. */
        var up = middle
        var off = 0.0
        var gone = 0.0
        val top = foot(first, near + max(HEEL_BACK + 0.02, min((far - near - TIP_AHEAD + HEEL_BACK) / 2, 0.3))).let { it.copy(heelY = it.heelY + CoverHeight.LOW.metres, ballY = it.ballY + CoverHeight.LOW.metres, pitch = ON_TOP) }

        fun foot(side: Side, along: Double) =
            print(terrain, from + way * along + right(heading) * (side.sign * strideAt(1.0, Gait.STILL).width), heading + side.sign * 0.1)
    }

    private var climb: Climb? = null
    private var ends = false

    /** The climb that ended in the tick before. The walker goes on from it. */
    private var done: Climb? = null
    private var before = 0.0
    private var share = 0.0
    private var root = Vec2(0.0, 0.0)
    private var place = Vec2(0.0, 0.0)
    private var breath = 0.0
    override var contacts: List<Contact> = emptyList()
        private set
    override val owns get() = climb != null || inner.owns
    override val handover get() = (climb ?: done)?.let { climb -> climb.plan(share, place).let { Handover(it.left, it.right, (it.root + it.drift).at(it.height), it.hips, it.lean, it.bow, it) } } ?: inner.handover

    override fun observe(world: World, body: Body, from: Handover) {
        val way = ((body as? Soldier)?.action as? Action.Climb)?.way
        val known = climb.takeIf { !ends }
        done = climb.takeIf { ends }
        inner.observe(world, body, from)
        contacts = inner.contacts
        climb = when {
            way == null || known != null -> known
            else -> {
                val (start, end) = if (way.back) way.to to way.from else way.from to way.to
                before = 0.0
                share = 0.0
                place = start
                Climb(from.plan(), world.ground(body), start, end, world.cover.filter { it.kind.height == CoverHeight.LOW }).settle()
            }
        }
        ends = way == null
        val now = climb ?: return
        before = share
        root = place
        place = body.pos
        // At the end he is down, on one side or the other.
        share = (((place - now.from) dot now.way) / now.long).coerceIn(0.0, 1.0).let { if (ends) (if (it < now.middle) 0.0 else 1.0) else it }
        breath = Habits(body.id, 0).breath(world.tick) * 3.0
        val (old, new) = now.plan(before, root) to now.plan(share, place)
        contacts = Side.entries.filter { new.foot(it).planted && !old.foot(it).planted }
            .map { side -> Contact(side, new.foot(side).let { it.at.at(it.heelY) }, world.ground(body).surface(new.foot(side).at), world.tick) }
    }

    override fun sample(fraction: Double) =
        climb?.let { solve(it.plan(before + (share - before) * fraction, root + (place - root) * fraction)) } ?: inner.sample(fraction)

    private fun ease(at: Double) = at.coerceIn(0.0, 1.0).let { it * it * (3 - 2 * it) }
    private fun mix(a: Double, b: Double, t: Double) = a + (b - a) * t

    /** A boot on its way from one place to another: up in the first part, across in the middle, and down in the last. */
    private fun swing(from: Foot, to: Foot, peak: Double, at: Double, up: Double, across: ClosedFloatingPointRange<Double>, down: Double, low: Double = 1.0): Foot {
        if (at <= 0.0) return from
        if (at >= 1.0) return to
        val gone = ease((at - across.start) / (across.endInclusive - across.start))
        fun height(a: Double, b: Double) = if (at < down) mix(a, peak, ease(at / up)) else mix(peak, b, ease((at - down) / (low - down)))
        return Foot(
            from.at + (to.at - from.at) * gone, from.yaw + turn(from.yaw, to.yaw) * gone,
            height(from.heelY + from.lift, to.heelY), height(from.ballY + from.lift, to.ballY),
            mix(from.pitch, to.pitch, at) - TUCK * ease(at * 2) * ease((1 - at) * 2), planted = false,
        )
    }

    /** Lets each boot stand for as long as its leg can hold it there. */
    private fun Climb.settle() = apply {
        fun holds(at: Double) = solve(plan(at, from + way * (at * long))).miss < 0.002
        fun last(since: Double, by: Double) = generateSequence(since) { it + by }.takeWhile { it in 0.0..1.0 && holds(it) }.lastOrNull() ?: since
        off = 1.0
        off = min(last(middle, TRIED), middle)
        // Until then the second boot stands and the first one is on its way.
        gone = middle
        gone = last(0.0, TRIED)
        val latest = up
        up = 0.0
        up = generateSequence(latest) { it - TRIED }.takeWhile { holds(it) }.lastOrNull() ?: latest
    }

    private fun Climb.plan(at: Double, root: Vec2): Plan {
        val peak = top.heelY + ABOVE
        val leader = if (at < off) swing(start.foot(first), top, peak, at / up, 0.75, 0.60..1.0, 0.90)
        else swing(top, foot(first, long + 0.03), peak, (at - off) / (0.98 - off), 0.10, 0.0..0.50, 0.36, 0.85)
        val rest = start.foot(second).let { if (it.planted) it else swing(it, foot(second, -0.05), it.heelY + it.lift, at / 0.1, 0.1, 0.0..1.0, 0.1) }
        val other = if (at < gone) rest else swing(rest, foot(second, long - 0.03), peak, (at - gone) / (0.92 - gone), 0.45, 0.30..0.70, 0.55)
        return body(at, root).copy(left = if (first == Side.LEFT) leader else other, right = if (first == Side.LEFT) other else leader)
    }

    /** Everything but his boots. */
    private fun Climb.body(at: Double, root: Vec2): Plan {
        val low = strideAt(1.0, Gait.STILL)
        val eased = ease(at / 0.3)
        val hips = mix(start.hips, heading, eased)
        val floor = print(terrain, root, heading).heelY
        val high = min(ease(at / (0.9 * middle)), ease((1 - at) / (0.92 - middle)))
        val height = mix(mix(start.height, floor + low.hips, eased), top.heelY + FOLDED, high)
        val bow = mix(start.bow, bowAt(1.0) + HUNCH * high, eased)
        val lean = forward(heading) * bow
        return Plan(
            root, mix(start.ground, floor, eased) + CoverHeight.LOW.metres * high, start.drift * (1 - eased) + forward(heading) * (-backAt(1.0) * eased), start.sway * (1 - eased), height,
            hips, mix(start.chest, heading, eased), mix(start.head, heading, eased), start.lean * (1 - eased) + lean * eased, bow,
            breath, mix(start.arms, low.arms, eased), mix(start.elbow, low.elbow, eased),
            start.left, start.right,
        )
    }
}

package app.sherdil.actors.walk

import app.sherdil.actors.hold.AIM_RANGES
import app.sherdil.actors.hold.Recent
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Body
import app.sherdil.rules.DT
import app.sherdil.rules.Gait
import app.sherdil.rules.Soldier
import app.sherdil.rules.Surface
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

/** A foot met the ground during this tick. Sound and snow prints use it. */
data class Contact(val foot: Side, val at: Vec3, val surface: Surface, val tick: Long)

/** No legal move covers more ground in one tick. Anything longer is a new place. */
private const val LONGEST_MOVE = 0.35

/** So many ticks ahead he sees a slope. The height of his hips lags by as much. */
private const val LEAD_TICKS = 2 / (14 * DT)

/** A foot lands about this far ahead, and his hips take up this share of the way down between both feet. */
internal const val STEP_AHEAD = 0.3
private const val DIP = 0.45

/** How far he leans back when he brakes, in radians for each metre that his hips run on. Two centimetres of it are only a slower walk. */
private const val BRAKING = 4.0

/** Crouched at rest he sits this much further back, so that the heel of his rear foot stays down. */
internal const val SITS = 0.07

/** Uphill his hips take up this share for the boot behind him, and across a slope they give half the fall between both boots, which are this far apart. */
private const val DIP_UPHILL = 0.2
internal const val APART = 0.3

/** Crouched his legs are folded and have length to spare, but his ankles have not. So uphill his hips stay higher by this share, and less far back. */
private const val CROUCH_UPHILL = 1.0
private const val CROUCH_BACK = 2.0

/** Downhill too they come up instead of going down, or the hind boot would be pressed into the stair that he leaves. */
private const val CROUCH_DOWNHILL = 1.5

/** The floor may leave him this far behind, in metres. From further away he makes it up by his own steps, faster by this share, and at most at this many metres per second. */
private const val FAR_BEHIND = 0.45
private const val HURRIES = 1.0
private const val FASTEST = 7.6

/** Moves one body's limbs by what the finished ticks of the world show. It only reads the world. */
class Walker internal constructor(val id: Long, seed: Long, private val newFloor: () -> Floor) {
    constructor(id: Long, seed: Long = 0) : this(id, seed, { Over(Grounded()) })

    private val habits = Habits(id, seed)

    /** Steps covered since the start. It grows only with ground really covered. */
    var phase = 0.0
        private set

    /** The feet that landed in the last observed tick. */
    var contacts: List<Contact> = emptyList()
        private set

    private var tick = 0L
    private var place = Vec2(0.0, 0.0)
    private var man: Man? = null
    private var floor = newFloor()

    /** The floor he is on above the ground of the map. He walks on it as he would on the ground, so a change of floor changes nothing else. */
    private var raised = 0.0

    /** Call once after every finished tick. With [recent], which has to observe the tick first, his hips stay where his arms reach the gun. The same tick again changes nothing. After a tick that was left out he simply stands there. */
    fun observe(world: World, recent: Recent? = null) {
        val body = (if (world.soldier.id == id) world.soldier else world.foe(id)) ?: return
        val known = man
        if (known != null && world.tick == tick && body.pos == place) return
        raised = world.floorUnder(body)
        val follows = known != null && world.tick == tick + 1 && distance(place, body.pos) <= LONGEST_MOVE
        tick = world.tick
        contacts = emptyList()
        if (follows) follow(world, body, known!!, recent)
        else {
            // After a jump or a restored game he simply is at the new place.
            floor = newFloor()
            man = Man(world, body, body.pos, null).also { floor.observe(world, body, it.handover) }
        }
        place = body.pos
    }

    private fun follow(world: World, body: Body, known: Man, recent: Recent?) {
        val from = if (floor.owns) floor.handover else null
        floor.observe(world, body, from ?: known.handover)
        if (floor.owns) {
            contacts = floor.contacts.map { it.raised() }
            return
        }
        // He gets back on his feet where the floor left him.
        val walks = if (from == null) known else Man(world, body, place, floor.handover).also { man = it }
        phase += walks.move(world, body, recent?.let { reach(body, it) })
        contacts = walks.landed.map { (foot, at) -> Contact(foot, at, world.ground(body).surface(Vec2(at.x, at.z)), tick).raised() }
    }

    /** What the gun asks of his hips while he has somebody to aim at. */
    private fun reach(body: Body, recent: Recent): Reach? {
        if (body !is Soldier || body.gait == Gait.SPRINT || body.aim.target == null && body.aim.watched == null) return null
        return Reach(Math.toRadians((recent.aim() ?: return null).heading), AIM_RANGES.getValue((body.gun ?: return null).weapon))
    }

    private fun Contact.raised() = copy(at = at + Vec3.UP * raised)

    /** The body a share of the way from the tick before to the last one. */
    fun sample(fraction: Double) = sample(fraction, arms = true)

    /** Without the [arms] they hang as at rest. That is enough under a hold, which sets both of them. */
    internal fun sample(fraction: Double, arms: Boolean): Moment {
        val known = checkNotNull(man) { "Observe a tick first" }
        return (if (floor.owns) floor.sample(fraction) else solve(known.plan(fraction), arms)).raised(raised)
    }

    /** Everything that carries on from tick to tick. */
    private inner class Man(world: World, body: Body, place: Vec2, from: Handover?) {
        private val facing = from?.heading ?: body.heading

        /** Where the floor left him, seen from where he should be. He runs after himself until he has made it up. */
        private var behind = from?.let { Vec2(it.hips.x, it.hips.z) - place }?.takeIf { it.length > FAR_BEHIND } ?: Vec2(0.0, 0.0)
        private var hurry = 0.0
        private val course = Course(body, place + behind, facing)
        private val feet = if (body is Soldier) Feet() else habits.feet
        private val legs = Legs(course, feet, world.ground(body), from)
        private val driftX = Spring(0.0, 12.0)
        private val driftY = Spring(0.0, 12.0)
        private val leanX = Spring(forward(facing).x * course.stride.lean, 9.0)
        private val leanY = Spring(forward(facing).y * course.stride.lean, 9.0)
        private val chest = Spring(facing, 15.0)
        private val head = Spring(facing, 18.0)
        private val ground = Spring(world.ground(body).height(place), 14.0)

        /** On a slope his hips are this much lower than on level ground, for the boot that stands lowest. */
        private val dip = Spring(0.5 * tilt(world.ground(body), place, facing, forward(facing)), 11.0)

        /** The hips are this much higher than his stride asks for, because the floor left them there. */
        private val rise = Spring(0.0, 12.0)
        private val shift = Spring(0.0, 14.0)
        /** 1 while he rests and 0 while he walks. */
        private val rests = Spring(1.0, 14.0)
        private var bob = 0.0
        private var sway = 0.0

        /** Grows from 0 to 1 while nothing happens. A calm man looks around. */
        private var calm = 0.0
        private var now = from?.let(::takeOver) ?: legs.stand(::pose)
        private var last = now
        private var before = now

        /** The end of the last tick. */
        val handover: Handover get() = now.let { end ->
            val hips = end.root + end.drift + right(end.hips) * end.sway
            Handover(end.left, end.right, hips.at(end.height), end.hips, end.lean, end.bow, end, feet) { solve(end) }
        }

        val landed: List<Pair<Side, Vec3>> get() = legs.landed

        fun plan(fraction: Double) = blend(before, last, now, fraction)

        /** Follows the body through one tick and answers with the steps it covered. */
        fun move(world: World, body: Body, gun: Reach?): Double {
            val speed = course.moved
            val goes = distance(body.pos, place)
            hurry = min(hurry + 0.015, minOf(max(0.04, HURRIES * goes), max(0.0, FASTEST * DT - goes), behind.length / 4))
            if (behind.length < 0.01) behind = Vec2(0.0, 0.0) else behind *= 1 - hurry / behind.length
            val setsOff = course.follow(body, body.pos + behind, gun)
            // The hips keep some of their old speed for a moment. That is his weight.
            val change = (course.moved - speed) * (0.8 / DT)
            val push = Vec2(driftX.speed, driftY.speed) - change
            val most = min(1.0, 2.8 / max(1e-9, push.length))
            driftX.speed = push.x * most
            driftY.speed = push.y * most
            course.turnHips(legs.left.foot, legs.right.foot)
            legs.move(world.ground(body), setsOff)
            balance(world, body)
            val next = legs.fit(last, now, ::pose)
            before = last
            last = now
            now = next
            return course.steps
        }

        /** Settles the hips and the trunk over the feet. */
        private fun balance(world: World, body: Body) {
            val still = course.gait == Gait.STILL
            val stride = course.stride
            calm = if (still && abs(course.toTurn) < 0.1 && (body as? Soldier)?.aim?.target == null) min(1.0, calm + 0.05) else max(0.0, calm - 0.15)
            // The chest goes round with the hips and the head with the chest, so that his back and neck never wring.
            fun Spring.near(base: Spring, heading: Double, most: Double) = follow(base.at + turn(base.at, heading).coerceIn(-most, most))
            chest.near(course.hips, course.aim + 0.2 * course.twist, 0.57)
            head.near(chest, course.aim + calm * habits.glance(tick), 1.2)
            // His hips follow the ground that he is about to reach, or they would trail behind every slope.
            val soon = course.root + course.moved * LEAD_TICKS
            val step = course.travel * STEP_AHEAD
            fun under(at: Vec2) = world.ground(body).ramp(at, if (still) forward(course.hips.at) else course.travel)
            // His hips go down for the lower foot: the next one downhill, the one behind him uphill, and the one on the low side.
            val fall = if (still) 0.0 else under(soon - step) - under(soon + step)
            val tilt = tilt(world.ground(body), soon, course.hips.at, if (still) forward(course.hips.at) else course.travel)
            val folded = min(1.0, course.low.at)
            // At rest on steps his hips go by the boots he stands on.
            val rest = if (still) legs.rests(world.ground(body)) else null
            ground.follow(rest ?: under(soon))
            dip.follow(if (rest != null) 0.0 else (if (fall > 0) DIP * (1 - CROUCH_DOWNHILL * folded) else (DIP_UPHILL + CROUCH_UPHILL) * folded - DIP_UPHILL) * fall + 0.5 * (1 - folded) * tilt)
            val beat = 2 * PI * (legs.left.cycle + 0.05)
            bob += (stride.bob * StrictMath.cos(beat) + stride.bobLate * StrictMath.sin(beat) - bob) * 0.7
            // Over the foot that has just landed, and there before the other one lifts.
            sway += (stride.sway * StrictMath.sin(PI * (legs.right.cycle + 0.1)) - sway) * 0.7
            val left = legs.left.planted
            shift.follow(if (still && left != legs.right.planted) (if (left) -0.035 else 0.035) else calm * habits.shift(tick))
            rise.follow(0.0)
            rests.follow(if (still) 1.0 else 0.0)
            driftX.follow(0.0)
            driftY.follow(0.0)
            val lean = stride.lean * if (course.backwards) -0.3 else 1.0
            leanX.follow(course.travel.x * lean)
            leanY.follow(course.travel.y * lean)
        }

        /** How much higher the ground is under one of his boots than under the other. */
        private fun tilt(ground: Terrain, at: Vec2, heading: Double, travel: Vec2): Double {
            val out = right(heading) * (APART / 2)
            return abs(ground.ramp(at - out, travel) - ground.ramp(at + out, travel))
        }

        /** Brings the hips and the trunk to the place where the floor left them, so that the next tick goes on from there. */
        private fun takeOver(from: Handover): Plan {
            val own = pose()
            val drift = Vec2(from.hips.x, from.hips.z) - course.root
            driftX.at += drift.x - own.drift.x
            driftY.at += drift.y - own.drift.y
            // Where his legs are too short for that height, he starts from as high as they let him be drawn.
            val end = from.plan()
            val height = end.height - Side.entries.maxOf { max(0.0, tooHigh(hips(end).of(it), boot(end.foot(it)).ankle)) }
            rise.at = height - own.height
            leanX.at += from.lean.x - pose().lean.x
            leanY.at += from.lean.y - pose().lean.y
            return end.copy(height = height, root = course.root, ground = own.ground, drift = drift)
        }

        private fun pose(): Plan {
            val drift = Vec2(driftX.at, driftY.at) + legs.cling - forward(course.hips.at) * (backAt(course.low.at) * (1 - CROUCH_BACK * max(0.0, legs.rise)) + SITS * rests.at * min(1.0, course.low.at))
            val bow = bowAt(course.low.at)
            val aside = sway + shift.at
            // When he brakes, his hips run on ahead of him and he leans back against it.
            val brakes = course.travel * (BRAKING * max(0.0, (Vec2(driftX.at, driftY.at) dot course.travel) - 0.02))
            // The shoulders stay behind when the hips run on, and go first when he sets off. They take up some of the sway too.
            val lean = Vec2(leanX.at, leanY.at) - Vec2(driftX.at, driftY.at) * 1.1 - brakes - legs.cling * 1.1 - right(course.hips.at) * (aside * 1.2) + forward(course.hips.at) * bow
            return Plan(
                course.root, ground.at, drift, aside, ground.at - dip.at + course.stride.hips + rise.at + bob - legs.sink, course.hips.at, chest.at, head.at, lean, bow,
                habits.breath(tick) * 3.0, course.stride.arms, course.stride.elbow, legs.left.foot, legs.right.foot,
            )
        }
    }
}

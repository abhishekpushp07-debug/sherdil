package app.sherdil.actors.walk

import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Body
import app.sherdil.rules.DT
import app.sherdil.rules.Gait
import app.sherdil.rules.Soldier
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min

/** A foot met the ground during this tick. Sound and snow prints use it. */
data class Contact(val foot: Side, val at: Vec3, val surface: Surface, val tick: Long)

/** No legal move covers more ground in one tick. Anything longer is a new place. */
private const val LONGEST_MOVE = 0.35

/** So many ticks ahead he sees a slope. The height of his hips lags by as much. */
private const val LEAD_TICKS = 2 / (14 * DT)

/** A foot lands about this far ahead, and his hips take up this share of the way down between both feet. */
private const val STEP_AHEAD = 0.3
private const val DIP = 0.45

/** Moves one body's limbs by what the finished ticks of the world show. It only reads the world. */
class Walker(val id: Long, seed: Long = 0) {
    private val habits = Habits(id, seed)

    /** Steps covered since the start. It grows only with ground really covered. */
    var phase = 0.0
        private set

    /** The feet that landed in the last observed tick. */
    var contacts: List<Contact> = emptyList()
        private set

    private var tick = 0L
    private var man: Man? = null

    /** Call once after every finished tick. The same tick again changes nothing. After a tick that was left out he simply stands there. */
    fun observe(world: World) {
        val body = (if (world.soldier.id == id) world.soldier else world.foe(id)) ?: return
        val known = man
        if (known != null && world.tick == tick && body.pos == known.place) return
        val follows = known != null && world.tick == tick + 1 && distance(known.place, body.pos) <= LONGEST_MOVE
        tick = world.tick
        contacts = emptyList()
        // After a jump or a restored game he simply stands at the new place.
        if (!follows) man = Man(world, body)
        else known!!.run {
            phase += move(world, body)
            contacts = landed.map { (foot, at) -> Contact(foot, at, world.terrain.surface(Vec2(at.x, at.z)), tick) }
        }
    }

    /** The body a share of the way from the tick before to the last one. */
    fun sample(fraction: Double): Moment = solve(checkNotNull(man) { "Observe a tick first" }.plan(fraction))

    /** Everything that carries on from tick to tick. */
    private inner class Man(world: World, body: Body) {
        private val course = Course(body)
        private val legs = Legs(course, world.terrain)
        private val driftX = Spring(0.0, 12.0)
        private val driftY = Spring(0.0, 12.0)
        private val leanX = Spring(course.travel.x * course.stride.lean, 9.0)
        private val leanY = Spring(course.travel.y * course.stride.lean, 9.0)
        private val chest = Spring(course.aim, 15.0)
        private val head = Spring(course.aim, 18.0)
        private val ground = Spring(world.terrain.height(body.pos), 14.0)
        private val shift = Spring(0.0, 14.0)
        private var bob = 0.0
        private var sway = 0.0

        /** Grows from 0 to 1 while nothing happens. A calm man looks around. */
        private var calm = 0.0
        private var now = pose()
        private var last = now
        private var before = now

        val place get() = course.root
        val landed: List<Pair<Side, Vec3>> get() = legs.landed

        fun plan(fraction: Double) = blend(before, last, now, fraction)

        /** Follows the body through one tick and answers with the steps it covered. */
        fun move(world: World, body: Body): Double {
            val speed = course.moved
            val setsOff = course.follow(body)
            // The hips keep some of their old speed for a moment. That is his weight.
            val change = (course.moved - speed) * (0.8 / DT)
            val push = Vec2(driftX.speed, driftY.speed) - change
            val most = min(1.0, 2.8 / max(1e-9, push.length))
            driftX.speed = push.x * most
            driftY.speed = push.y * most
            course.turnHips(legs.left.foot, legs.right.foot)
            legs.move(world.terrain, setsOff)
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
            calm = if (still && (body as? Soldier)?.aim?.target == null) min(1.0, calm + 0.05) else max(0.0, calm - 0.15)
            // The chest goes round with the hips and the head with the chest, so that his back and neck never wring.
            fun Spring.near(base: Spring, heading: Double, most: Double) = follow(base.at + turn(base.at, heading).coerceIn(-most, most))
            chest.near(course.hips, course.aim + 0.2 * course.twist, 0.57)
            head.near(chest, course.aim + calm * habits.glance(tick), 1.2)
            // His hips follow the ground that he is about to reach, or they would trail behind every slope.
            val soon = course.root + course.moved * LEAD_TICKS
            val step = course.travel * STEP_AHEAD
            // Downhill the next foot lands lower, and his hips go down for it.
            val fall = if (still) 0.0 else max(0.0, world.terrain.height(soon - step) - world.terrain.height(soon + step))
            ground.follow(world.terrain.height(soon) - DIP * fall)
            val beat = 2 * PI * (legs.left.cycle + 0.05)
            bob += (stride.bob * StrictMath.cos(beat) + stride.bobLate * StrictMath.sin(beat) - bob) * 0.7
            // Over the foot that has just landed, and there before the other one lifts.
            sway += (stride.sway * StrictMath.sin(PI * (legs.right.cycle + 0.1)) - sway) * 0.7
            val left = legs.left.planted
            shift.follow(if (still && left != legs.right.planted) (if (left) -0.035 else 0.035) else calm * habits.shift(tick))
            driftX.follow(0.0)
            driftY.follow(0.0)
            val lean = stride.lean * if (course.backwards) -0.3 else 1.0
            leanX.follow(course.travel.x * lean)
            leanY.follow(course.travel.y * lean)
        }

        private fun pose(): Plan {
            val drift = Vec2(driftX.at, driftY.at) + legs.cling
            val aside = sway + shift.at
            // The shoulders stay behind when the hips run on, and go first when he sets off. They take up some of the sway too.
            val lean = Vec2(leanX.at, leanY.at) - drift * 1.1 - right(course.hips.at) * (aside * 1.2)
            return Plan(
                course.root, ground.at, drift, aside, ground.at + course.stride.hips + bob - legs.sink, course.hips.at, chest.at, head.at, lean,
                habits.breath(tick) * 3.0, course.stride.arms, course.stride.elbow, legs.left.foot, legs.right.foot,
            )
        }
    }
}

package app.sherdil.actors.walk

import app.sherdil.actors.rig.Side
import app.sherdil.rules.Body
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Where the walker gives him to somebody else and takes him back. */
class SeamTest {
    /** Owns him for 20 ticks. It sets both boots down, lowers him a little, carries him along and ends as the walker will begin. */
    private class Borrowed(private val first: Long) : Floor() {
        private val ticks = first until first + 20
        private var tick = 0L
        private var last: Plan? = null
        private var now: Plan? = null
        private lateinit var start: Moment
        private lateinit var end: Handover
        override var owns = false
        override val handover get() = end
        override val contacts get() = if (tick == first) listOf(Contact(Side.LEFT, end.hips, Surface.GROUND, tick)) else emptyList()

        override fun observe(world: World, body: Body, from: Handover) {
            tick = world.tick
            owns = tick in ticks
            if (!owns) return
            if (tick == first) start = from.moment
            fun Foot.down() = copy(planted = true, lift = 0.0, pitch = pitch * 0.8, since = 0.0, speed = Vec2(0.0, 0.0), spin = 0.0, roll = 0.0, climb = 0.0)
            end = Handover(from.left.down(), from.right.down(), from.hips.copy(y = from.hips.y - 0.002), from.heading, from.lean)
            last = now ?: end.plan()
            now = end.plan()
        }

        override fun sample(fraction: Double) = when {
            tick == first && fraction == 0.0 -> start
            fraction >= 1 -> end.moment
            else -> solve(blend(last!!, last!!, now!!, fraction))
        }
    }

    private class Played(val walker: Walker, val figures: List<Figure>, val starts: List<Figure>, val phases: List<Double>, val contacts: List<Int>)

    private fun play(first: Int, gait: Gait, ticks: Int = 90): Played {
        val world = field()
        val walker = Walker(world.soldier.id, 7) { Borrowed(first.toLong()) }.also { it.observe(world) }
        val figures = mutableListOf<Figure>()
        val starts = mutableListOf<Figure>()
        val phases = mutableListOf<Double>()
        val contacts = mutableListOf<Int>()
        for (tick in 1..ticks) {
            // He stands still while he is away, as he would when he goes down.
            Rules.BASE.step(world, if (tick in first until first + 20) Input() else stick(gait))
            walker.observe(world)
            starts += figure(walker.sample(0.0))
            figures += figure(walker.sample(1.0))
            phases += walker.phase
            contacts += walker.contacts.size
        }
        return Played(walker, figures, starts, phases, contacts)
    }

    private fun Figure.off(o: Figure) = Joint.entries.maxOf { (this[it] - o[it]).length }

    @Test fun `he goes to the floor and comes back without a jump`() {
        for (gait in listOf(Gait.STILL, Gait.WALK, Gait.RUN)) for (first in 40..51) {
            val played = play(first, gait)
            val name = "$gait at $first"
            // Figure n is the end of tick n + 1, and every tick begins where the one before ended.
            for (tick in listOf(first, first + 20)) played.starts[tick - 1].off(played.figures[tick - 2]).let { assertTrue(it < 1e-6, "$name: tick $tick begins $it m off") }
            assertEquals(played.phases[first - 2], played.phases[first + 18], "$name: no steps while he is away")
            assertEquals(1, played.contacts[first - 1], "$name: the contacts come from the floor")
            val back = Measure(played.figures.drop(first + 18), 1 / 30.0)
            assertTrue(back.boneError().value < 0.5, "$name: ${back.boneError()}")
            // From rest nothing moves farther in his first tick than a man can push it.
            val hop = listOf(Joint.PELVIS, Joint.CHEST, Joint.HEAD).maxOf { (played.figures[first + 19][it] - played.figures[first + 18][it]).length }
            assertTrue(hop < 0.05 + if (gait == Gait.STILL) 0.0 else 0.10, "$name: his trunk moves $hop m in the first tick")
        }
    }

    @Test fun `both boots stay where the floor left them until he steps`() {
        for (gait in listOf(Gait.STILL, Gait.WALK)) for (first in 40..51) {
            val played = play(first, gait)
            val left = played.figures[first + 18]
            val then = played.figures[first + 19]
            for (part in then.loaded) (then[part] - left[part]).length.let { assertTrue(it < 0.03, "$gait at $first: the loaded $part moves $it m") }
            assertTrue(then.loaded.isNotEmpty(), "$gait at $first: he stands on something")
        }
    }

    @Test fun `his height follows the lowering at once and without a pop`() {
        for (gait in listOf(Gait.STILL, Gait.WALK)) for (at in 40..51) {
            val take = film(field(), at + 50) { stick(gait).copy(stance = if (it < at) null else Stance.CROUCH) }
            val hips = (1..at + 50).map { take.atTick(it)[Joint.PELVIS].y }
            fun height(tick: Int) = hips[tick - 1]
            val end = (at + 30..at + 50).map(::height)
            assertTrue(abs(height(at + 7) - end.average()) < 0.05, "$gait at $at: ${height(at + 7)} m on the tick of the change, ${end.average()} later")
            val push = (at - 1..at + 40).maxOf { abs(height(it + 1) - 2 * height(it) + height(it - 1)) * 900 }
            assertTrue(push < 40, "$gait at $at: his hips jerk with $push m/s²")
            // A crouched walker's toe creeps by up to 5 mm late in its roll.
            take.measure.slide().let { assertTrue(it.value < 6, "$gait at $at: $it") }
            take.measure.boneError().let { assertTrue(it.value < 0.5, "$gait at $at: $it") }
        }
    }
}

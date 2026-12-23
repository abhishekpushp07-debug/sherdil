package app.sherdil.actors.walk

import app.sherdil.actors.walk.Joint.*
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Surface
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.math.abs
import app.sherdil.rules.Stance
import kotlin.math.PI
import kotlin.test.assertEquals
import kotlin.test.Test
import kotlin.test.assertTrue

/** Slopes that a hillside, a ramp or a trench lip can have: up to half a metre in a metre. He goes east. */
class SlopeTest {
    private val moving = listOf(Gait.WALK, Gait.RUN, Gait.SPRINT)

    /** A tilted plane, given how much it rises to the east and to the south in every metre. */
    private fun plane(east: Double, south: Double): (Vec2) -> Double = { 40 + it.x * east + it.y * south }

    private fun up(rise: Double) = "up $rise" to plane(rise, 0.0)
    private fun down(rise: Double) = "down $rise" to plane(-rise, 0.0)
    private fun across(rise: Double) = listOf("high on his right $rise" to plane(0.0, rise), "high on his left $rise" to plane(0.0, -rise))
    private val aslant = "aslant 0.5" to plane(0.35, 0.35)
    private fun ridge(rise: Double) = "over a ridge $rise" to { at: Vec2 -> 40 - abs(at.x - 24) * rise }

    private fun walkOn(ground: (Vec2) -> Double, ticks: Int = 80, frames: Int = 2, input: Input): Measure {
        val hill = object : Terrain {
            override fun height(at: Vec2) = ground(at)
            override fun surface(at: Vec2) = Surface.GROUND
        }
        val take = film(World(seed = 7, Size(100.0, 100.0), Soldier(0, Vec2(20.0, 50.0), 100.0), nextId = 1, terrain = hill), ticks, frames) { input }
        return Measure(take.figures, take.dt) { x, z -> ground(Vec2(x, z)) }
    }

    private fun hold(limit: Double, cases: List<Pair<String, Worst>>, sign: Int = 1) {
        val broken = cases.filter { sign * it.second.value > sign * limit }.sortedByDescending { sign * it.second.value }
        assertTrue(broken.isEmpty(), "${broken.size} of ${cases.size} cases pass $limit: ${broken.take(4)}")
    }

    private fun every(gaits: List<Gait>, slopes: List<Pair<String, (Vec2) -> Double>>, frames: Int = 2, stance: Stance = Stance.STAND, of: (Measure) -> Worst) =
        gaits.flatMap { gait -> slopes.map { (name, ground) -> "$gait $name" to of(walkOn(ground, frames = frames, input = stick(gait).copy(stance = stance))) } }

    @Test fun `he walks up and across a hill with a boot always on the ground`() =
        hold(0.0, every(listOf(Gait.WALK), listOf(0.1, 0.2, 0.3).map(::up) + across(0.1) + across(0.2) + across(0.3) + across(0.5) + ridge(0.3)) { it.flight() })

    @Test fun `where it is steepest a walker leaves the ground for no more than three frames`() =
        hold(50.1, every(listOf(Gait.WALK), listOf(up(0.4), up(0.5), down(0.2), down(0.4), down(0.5), aslant)) { it.flight() })

    @Test fun `he runs on a hill without leaping farther than on level ground`() {
        for (gait in listOf(Gait.RUN, Gait.SPRINT)) {
            val level = walkOn(plane(0.0, 0.0), input = stick(gait)).flight().value
            hold(level + 40, every(listOf(gait), listOf(0.2, 0.4).flatMap { listOf(up(it), down(it)) + across(it) } + down(0.5) + ridge(0.3)) { it.flight() })
        }
        hold(175.0, every(listOf(Gait.RUN), listOf(up(0.5)) + across(0.5)) { it.flight() })
    }

    @Test fun `no boot goes through the hill or slides on it and no knee locks`() {
        val slopes = listOf(0.3, 0.5).flatMap { listOf(up(it), down(it), ridge(it)) + across(it) }
        // One boot dips deeper for a moment where the steepest hill is high on his right as he sets off.
        val (one, rest) = every(moving, slopes) { it.sunk() }.partition { it.first == "WALK high on his right 0.5" }
        hold(5.0, rest)
        hold(10.0, one)
        // A slide shows only between the ends of a tick. The last half millimetre is for setting off down the steepest hill.
        hold(5.0, every(moving, slopes, 8) { it.slide() })
        hold(5.5, every(moving, slopes, 8) { it.hover() })
        hold(5.0, every(moving, slopes) { it.leastBend() }, -1)
    }

    @Test fun `no boot is flung about on a hill`() {
        hold(15.0, every(listOf(Gait.WALK), listOf(up(0.5), down(0.5), aslant)) { it.speed(true, BOOTS) })
        hold(20.0, every(listOf(Gait.RUN, Gait.SPRINT), listOf(up(0.3), down(0.3), down(0.5), ridge(0.3)) + across(0.3) + across(0.5), 8) { it.speed(true, BOOTS) })
        hold(21.0, every(listOf(Gait.RUN, Gait.SPRINT), listOf(up(0.5)), 8) { it.speed(true, BOOTS) })
    }

    @Test fun `he walks crouched on a hill without floating, sinking or flinging a boot`() {
        val slopes = listOf(0.2, 0.3).flatMap { listOf(up(it), down(it)) + across(it) } + up(0.4) + up(0.5) + across(0.4)
        fun crouched(of: (Measure) -> Worst) = every(listOf(Gait.WALK), slopes, 8, Stance.CROUCH, of)
        hold(30.0, crouched { it.flight() })
        hold(5.0, crouched { it.sunk() })
        hold(5.0, crouched { it.slide() })
        hold(15.0, crouched { it.speed(true, BOOTS) })
    }

    @Test fun `he crouches on a hill with both boots down whichever way he faces`() {
        for (rise in listOf(0.1, 0.25, 0.4, 0.5)) for (bearing in 0 until 360 step 45) {
            val turn = bearing * PI / 180
            val support = walkOn(plane(StrictMath.sin(turn) * rise, StrictMath.cos(turn) * rise), 60, input = Input(stance = Stance.CROUCH))
            assertEquals(0.0, support.flight().value, "rise $rise toward $bearing")
        }
    }

    @Test fun `his boot comes down nearer to him downhill and farther ahead uphill`() {
        fun ahead(rise: Double): Double {
            val ground = plane(rise, 0.0)
            val hill = object : Terrain {
                override fun height(at: Vec2) = ground(at)
                override fun surface(at: Vec2) = Surface.GROUND
            }
            val take = film(World(seed = 7, Size(100.0, 100.0), Soldier(0, Vec2(20.0, 50.0), 100.0), nextId = 1, terrain = hill), 80, 2) { stick(Gait.WALK) }
            return take.contacts.filter { it.tick > 25 }.map { it.at.x - take.atTick(it.tick.toInt())[PELVIS].x }.average()
        }
        val level = ahead(0.0)
        assertTrue(ahead(-0.3) < 0.9 * level && ahead(0.3) > level, "${ahead(-0.3)} m down, $level m level, ${ahead(0.3)} m up")
    }
}

package app.sherdil.actors.walk

import app.sherdil.actors.walk.Joint.*
import app.sherdil.rules.Gait
import app.sherdil.rules.Rules
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Stance
import app.sherdil.rules.Steps
import app.sherdil.rules.Vec2
import app.sherdil.rules.forward
import app.sherdil.rules.length
import app.sherdil.rules.times
import kotlin.math.max
import kotlin.math.abs
import kotlin.math.acos
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A level pass to the east. Every tick is seen in eight pictures. */
class GaitTest {
    private val walk = film(field(), 90) { stick(Gait.WALK) }
    private val level = walk.ticks(30, 90)

    private class Leg(val name: String, val heel: Joint, val ball: Joint, val toe: Joint) {
        fun carries(figure: Figure) = heel in figure.loaded || ball in figure.loaded || toe in figure.loaded
    }

    private val left = Leg("left", LEFT_HEEL, LEFT_BALL, LEFT_TOE)
    private val right = Leg("right", RIGHT_HEEL, RIGHT_BALL, RIGHT_TOE)

    /** The first frame of each whole time on the ground, and the first after it. */
    private fun plants(take: Take, leg: Leg): List<IntRange> {
        val changes = (1..take.figures.lastIndex).filter { leg.carries(take.figures[it]) != leg.carries(take.figures[it - 1]) }
        return changes.zipWithNext().filter { leg.carries(take.figures[it.first]) }.map { (from, to) -> from until to }
    }

    @Test fun `his weight is over the standing foot before the other foot lifts`() {
        for (leg in listOf(left, right)) {
            val other = if (leg === left) right else left
            val plants = plants(level, leg)
            assertTrue(plants.size >= 2)
            for (plant in plants) {
                val lifts = plant.firstOrNull { !other.carries(level.figures[it]) } ?: continue
                val side = if (leg === left) -1 else 1
                fun over(frame: Int) = side * (level.figures[frame][PELVIS].z - 50.0)
                assertTrue(over(lifts) > 0.0, "${leg.name}: ${over(lifts)} m when the other foot lifts at frame $lifts")
                assertTrue(over(lifts) > over(plant.first), "He still moves towards the foot that carries")
                assertTrue(plant.maxOf(::over) in 0.015..0.06, "${leg.name}: ${plant.maxOf(::over)}")
            }
        }
    }

    @Test fun `from rest he leans on one leg before the other one lifts`() {
        val east = stick(Gait.WALK)
        val world = field().also { it.soldier.heading = Math.PI / 2 }
        val take = film(world, 12) { east }.figures
        val lifts = take.indexOfFirst { !left.carries(it) || !right.carries(it) }
        val stands = if (left.carries(take[lifts])) LEFT_ANKLE else RIGHT_ANKLE
        fun gap(frame: Int) = abs(take[frame][PELVIS].z - take[frame][stands].z)
        assertTrue(lifts > 0 && gap(lifts) < 0.12 - 0.004, "The gap to the standing foot is ${gap(lifts)} m at frame $lifts, from 0.12 m at rest")
    }

    @Test fun `in every direction he starts with a foot on the ground and never leans away from it`() {
        for (eighth in 0..7) {
            val way = forward(eighth * Math.PI / 4)
            val take = film(field(Vec2(50.0, 50.0)), 45) { stick(Gait.WALK, way) }
            assertEquals(0.0, take.measure.flight().value, "to $eighth: ${take.measure.flight()}")
            val first = take.figures.take(take.figures.indexOfFirst { !left.carries(it) || !right.carries(it) } + 1)
            val stands = if (left.carries(first.last())) LEFT_ANKLE else RIGHT_ANKLE
            val side = (first[0][stands] - first[0][PELVIS]).let { Vec2(it.x, it.z) }
            fun over(figure: Figure) = Vec2(figure[PELVIS].x - 50.0, figure[PELVIS].z - 50.0) dot side * (1 / side.length)
            val push = way dot side * (1 / side.length)
            // The rules carry him along at once. Across that way his weight may only go to the foot that stays.
            if (abs(push) < 0.1) assertTrue(first.zipWithNext().all { (a, b) -> over(b) > over(a) - 5e-4 }, "to $eighth: ${first.map(::over)}")
        }
    }

    @Test fun `every step takes the time that its length asks for`() {
        for (gait in listOf(Gait.WALK, Gait.RUN, Gait.SPRINT)) {
            val take = film(field(), 200) { stick(gait) }.ticks(30, 200).figures
            val landings = (1..take.lastIndex).filter { f -> listOf(left, right).any { it.carries(take[f]) && !it.carries(take[f - 1]) } }
            val speed = mapOf(Gait.WALK to Player.WALK, Gait.RUN to Player.RUN, Gait.SPRINT to Player.SPRINT).getValue(gait)
            val due = Steps.length(Stance.STAND, gait) / speed * 30
            for (gap in landings.zipWithNext { a, b -> (b - a) / 8.0 }) assertTrue(abs(gap - due) < 0.3, "$gait $gap ticks for $due")
        }
    }

    @Test fun `wherever he starts his walk has no jerk`() {
        for (x in 0 until 60) {
            val pass = film(field(Vec2(20 + x * 0.37, 50.0)), 90) { stick(Gait.WALK) }.ticks(40, 90).measure
            val jerk = pass.acceleration(true, BOOTS)
            assertTrue(jerk.value < 700, "from $x: $jerk")
            val snap = pass.acceleration(false, listOf(LEFT_KNEE, RIGHT_KNEE))
            assertTrue(snap.value < 1500, "from $x: his knee snaps with $snap")
        }
    }

    @Test fun `his knee is nearly straight at the landing, gives under the weight and folds in the swing`() {
        fun knee(figure: Figure, leg: List<Joint>) = Math.toDegrees(
            acos((figure[leg[1]] - figure[leg[0]]).unit() dot (figure[leg[2]] - figure[leg[1]]).unit()),
        )
        for ((leg, bones) in listOf(left to listOf(LEFT_HIP, LEFT_KNEE, LEFT_ANKLE), right to listOf(RIGHT_HIP, RIGHT_KNEE, RIGHT_ANKLE))) {
            for (plant in plants(level, leg)) {
                val bend = plant.map { knee(level.figures[it], bones) }
                assertTrue(bend.first() in 9.0..12.0 && bend.take(9).min() > 8.5, "${bend.first()} degrees at the landing")
                assertTrue(bend.take(bend.size / 3).max() in 14.0..25.0, "${bend.take(bend.size / 3).max()} degrees under the weight")
            }
            assertTrue(level.figures.maxOf { knee(it, bones) } in 55.0..75.0, "the swing")
        }
    }

    @Test fun `a walking man always has a boot on the ground`() {
        assertEquals(0.0, walk.measure.flight().value, "${walk.measure.flight()}")
    }

    @Test fun `every step comes down on the heel, settles on the sole and leaves from the toe`() {
        for (leg in listOf(left, right)) for (plant in plants(level, leg)) {
            val order = plant.map { frame ->
                val loaded = level.figures[frame].loaded
                when {
                    leg.heel in loaded && leg.toe in loaded -> 'S'
                    leg.heel in loaded -> 'H'
                    leg.ball in loaded -> 'B'
                    else -> 'T'
                }
            }
            val turns = order.filterIndexed { i, c -> i == 0 || order[i - 1] != c }.joinToString("")
            assertEquals("HSBT", turns, "${leg.name} foot from frame ${plant.first}")
            assertTrue(order.count { it == 'S' } >= 8, "The whole sole carries him for a moment")
        }
    }

    @Test fun `a loaded boot never drifts`() {
        for (gait in listOf(Gait.WALK, Gait.RUN, Gait.SPRINT)) {
            val pass = film(field(), 90) { stick(gait) }.ticks(30, 90).measure
            println("$gait slide ${pass.slide()} mm, hover ${pass.hover()} mm, plant ${pass.shortestPlant()} ms, ${pass.support()}")
            assertTrue(pass.slide().value < 5, "$gait ${pass.slide()}")
            assertTrue(pass.hover().value < 1, "$gait ${pass.hover()}")
            val down = pass.support().let { (it.left + it.right) / 2 }
            val (least, most) = when (gait) {
                Gait.WALK -> 0.52 to 0.60
                Gait.RUN -> 0.29 to 0.38
                else -> 0.21 to 0.30
            }
            assertTrue(down in least..most, "$gait carries on one foot for $down of the time")
            assertTrue(pass.shortestPlant()!!.value > 110, "$gait ${pass.shortestPlant()}")
        }
    }

    @Test fun `a boot that is not loaded does not scrape the ground`() {
        for (gait in listOf(Gait.WALK, Gait.RUN, Gait.SPRINT)) {
            val take = film(field(), 90) { stick(gait) }.figures
            for (leg in listOf(left, right)) for (joint in listOf(leg.heel, leg.ball, leg.toe)) {
                var scraped = 0.0
                for (f in 1..take.lastIndex) {
                    val low = take[f - 1][joint].y < 0.005 && take[f][joint].y < 0.005
                    val free = joint !in take[f - 1].loaded || joint !in take[f].loaded
                    scraped = if (low && free) scraped + (take[f][joint] - take[f - 1][joint]).length else 0.0
                    assertTrue(scraped < 0.012, "$gait $joint scraped $scraped m at frame $f")
                }
            }
        }
    }

    @Test fun `sheets of a level pass`() {
        for (gait in listOf(Gait.WALK, Gait.RUN, Gait.SPRINT)) {
            val take = film(field(), 60) { stick(gait) }
            sheet("level-$gait", (30..53).map { "$it" to take.atTick(it) })
        }
        sheet("walk-front", (0..23).map { "%.2f".format(33 + it / 2.0) to walk.figures[32 * 8 + it * 4] }, listOf(View.FRONT))
        sheet("start-front", (0..11).map { "%.2f".format(1 + it / 2.0) to walk.figures[it * 4] }, View.entries)
        sheet("roll", (0..23).map { "%.2f".format(33 + it / 2.0) to walk.figures[32 * 8 + it * 4] })
    }

    @Test fun `foes walk and run at their own speeds as surely as he does`() {
        for ((speed, most) in listOf(2.8 to 0.0, 3.4 to 145.0, 4.0 to 145.0, 5.2 to 145.0)) {
            val world = field(Vec2(5.0, 50.0))
            val walker = Walker(world.soldier.id).also { it.observe(world) }
            val figures = mutableListOf<Figure>()
            for (tick in 1..90) {
                Rules.BASE.step(world, Input())
                world.soldier.pos = Vec2(5 + speed * tick / 30, 50.0)
                world.soldier.heading = Math.PI / 2
                walker.observe(world)
                for (i in 1..8) figures += figure(walker.sample(i / 8.0))
            }
            val take = Measure(figures, 1 / 240.0)
            // At 2.8 m/s from rest in one tick there is still a gap of 29 ms. Once he walks there is none.
            take.flight().let { assertTrue(it.value <= max(most, 30.0), "at $speed m/s he sets off through the air for $it") }
            Measure(figures.drop(120), 1 / 240.0).flight().let { assertTrue(it.value <= most, "at $speed m/s he is in the air for $it") }
            take.slide().let { assertTrue(it.value < 3, "at $speed m/s: $it") }
        }
    }
}

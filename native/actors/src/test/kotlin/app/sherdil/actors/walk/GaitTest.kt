package app.sherdil.actors.walk

import app.sherdil.actors.walk.Joint.*
import app.sherdil.rules.Gait
import kotlin.math.abs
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

    @Test fun `sheets of a level pass`() {
        for (gait in listOf(Gait.WALK, Gait.RUN, Gait.SPRINT)) {
            val take = film(field(), 60) { stick(gait) }
            sheet("level-$gait", (30..53).map { "$it" to take.atTick(it) })
        }
        sheet("walk-front", (0..23).map { "%.2f".format(33 + it / 2.0) to walk.figures[32 * 8 + it * 4] }, listOf(View.FRONT))
        sheet("start-front", (0..11).map { "%.2f".format(1 + it / 2.0) to walk.figures[it * 4] }, View.entries)
        sheet("roll", (0..23).map { "%.2f".format(33 + it / 2.0) to walk.figures[32 * 8 + it * 4] })
    }
}

package app.sherdil.actors.walk

import app.sherdil.actors.walk.Joint.*
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Vec2
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IdleTest {
    /** Two men too far apart to notice each other. */
    private fun pair() = listOf(0L, 5L).map { who ->
        film(field(foes = listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(95.0, 5.0)))), 240, 2, who) { Input() }
    }

    private fun Take.shoulders() = figures.map { (it[LEFT_SHOULDER].y + it[RIGHT_SHOULDER].y) / 2 }

    /** Frames where the shoulders are highest within their own breath. */
    private fun fullest(heights: List<Double>) =
        (1 until heights.lastIndex).filter { heights[it] > heights[it - 1] && heights[it] >= heights[it + 1] }

    /** Degrees that the face is turned away from the way he stands. */
    private fun aside(figure: Figure): Double {
        val gaze = figure[FACE] - figure[HEAD]
        val hips = figure.front()
        return atan2(hips.x * gaze.z - hips.z * gaze.x, hips.x * gaze.x + hips.z * gaze.z) * 180 / PI
    }

    private fun Take.looks() = figures.map(::aside).let { turns ->
        (1..turns.lastIndex).filter { abs(turns[it]) > 15 && abs(turns[it - 1]) <= 15 }.map { it / 2 + 1 }
    }

    @Test fun `two idle men breathe in their own time while all four boots stay planted`() {
        val men = pair()
        for (man in men) {
            val heights = man.shoulders()
            assertTrue(heights.max() - heights.min() in 0.008..0.03, "Shoulders move ${heights.max() - heights.min()} m")
            assertTrue(fullest(heights).size in 1..3, "Eight seconds hold about two breaths")
            assertTrue(man.figures.all { it.loaded.size == 6 })
            assertEquals(0.0, man.measure.slide().value, 1e-6)
        }
        val (one, two) = men.map { fullest(it.shoulders()) }
        assertTrue(one.all { a -> two.all { b -> abs(a - b) > 10 } }, "Full breaths at half ticks $one and $two")
    }

    @Test fun `two idle men look aside at different ticks and a replay repeats them`() {
        val (one, two) = pair().map { it.looks() }
        println("Looks aside at ticks $one and $two")
        assertTrue(one.isNotEmpty() && two.isNotEmpty(), "$one $two")
        assertTrue(one.all { a -> two.all { b -> abs(a - b) > 10 } }, "$one $two")
        assertEquals(listOf(one, two), pair().map { it.looks() })
        for (man in pair()) assertTrue(man.figures.maxOf { abs(aside(it)) } < 60)
    }

    @Test fun `a man who sets off looks where he goes`() {
        val seen = pair()[0].looks()[0]
        val take = film(field(), seen + 40) { if (it <= seen + 5) Input() else stick(app.sherdil.rules.Gait.WALK) }
        assertTrue(abs(aside(take.atTick(seen + 40))) < 8, "${aside(take.atTick(seen + 40))}")
    }

    @Test fun `sheet of two idle men`() {
        val men = pair()
        men.forEachIndexed { i, man ->
            sheet("idle-$i", (0..23).map { "%d".format(1 + it * 10) to man.atTick(1 + it * 10) }, View.entries)
        }
    }
}

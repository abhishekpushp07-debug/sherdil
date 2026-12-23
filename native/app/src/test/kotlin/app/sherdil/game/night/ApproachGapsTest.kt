package app.sherdil.game.night

import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.Step
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.distance
import app.sherdil.rules.minus
import app.sherdil.rules.slide
import kotlin.math.ceil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** N040.15. Witness paths, independent of which lines the combat AI will choose.
 * N039 uses three metres to the nearest physical cover surface for shelter. */
class ApproachGapsTest {
    private val probes = chowki7().withArmouryDoor().steps.filterIsInstance<Step.Defend>().single().probes
    private val south = listOf(
        Vec2(86.65, 216.0), Vec2(86.65, 213.2), Vec2(78.1, 196.9), Vec2(78.1, 194.4),
        Vec2(80.6, 175.3), Vec2(80.6, 172.9), Vec2(79.6, 154.0), Vec2(79.6, 151.4),
        Vec2(79.75, 131.0), Vec2(79.25, 116.6), Vec2(79.25, 114.3),
    )
    private val southeast = listOf(
        Vec2(155.0, 169.0), Vec2(152.7, 168.9), Vec2(142.2, 156.5),
        Vec2(135.85, 142.65), Vec2(131.0, 142.3), Vec2(121.3, 129.1),
        Vec2(114.4, 116.1), Vec2(110.0, 114.7), Vec2(104.66, 104.34), Vec2(101.35, 104.18),
    )
    private val west = listOf(
        Vec2(7.0, 118.0), Vec2(17.0, 110.0), Vec2(17.0, 108.15), Vec2(20.0, 108.15), Vec2(32.0, 101.2),
        Vec2(40.0, 101.3), Vec2(50.0, 101.3), Vec2(60.0, 101.0), Vec2(76.6, 101.35),
    )

    @Test fun allThirteenStartsCanReachTheirOrdersWithoutEighteenMetresInTheOpen() {
        assertEquals(listOf(4, 5, 4), probes.map { it.men.size })
        val world = NightSession().world
        val saddle = probes.last().wait
        assertTrue(slide(world, saddle, west.first() - saddle).bumped)
        // The western attack starts only after the flare and fence are gone.
        val after = world.copy().also { it.removeCover(ChowkiId.WEST_FENCE) }
        for ((lane, via) in listOf(south, southeast, west).withIndex()) {
            val order = probes[lane]
            val gaps = order.men.map { man ->
                if (lane == 2) {
                    val first = measure(world, listOf(man.pos, saddle))
                    val last = measure(after, listOf(saddle) + via + order.goal)
                    // The wait lies within 3 m of permanent stone on both sides.
                    assertTrue(after.cover.any { gap(it.shape, saddle) < 2.99 })
                    maxOf(first, last)
                } else measure(world, listOf(man.pos) + via + order.wait + order.goal)
            }
            println("Lane $lane open metres by starting soldier: $gaps")
            assertTrue("Lane $lane: $gaps", gaps.all { it in 0.0..18.0 })
        }
    }

    @Test fun missingSouthernRockLeavesAnExcessiveGap() {
        val world = NightSession().world
        val order = probes.first()
        world.removeCover(211L)
        assertTrue(measure(world, listOf(order.men.first().pos) + south + order.goal) > 30.0)
    }

    @Test fun shortcutsThatClipTheCacheOrWestBoulderDoNotCountAsRoutes() {
        val world = NightSession().world
        fun blocked(from: Vec2, to: Vec2) = slide(world, from, to - from).bumped
        assertTrue(blocked(Vec2(121.3, 129.1), Vec2(112.1, 116.35)))
        assertTrue(blocked(Vec2(17.0, 110.0), Vec2(20.0, 108.15)))
    }

    private fun measure(world: World, route: List<Vec2>): Double {
        var open = 0.0
        var longest = .0
        for ((from, to) in route.zipWithNext()) {
            val length = distance(from, to)
            if (length == .0) continue
            val move = slide(world, from, to - from)
            assertTrue("Blocked between $from and $to", !move.bumped && distance(move.end, to) < .00001)
            val steps = ceil(length / .05).toInt()
            val span = length / steps
            for (i in 0 until steps) {
                val mid = between(from, to, (i + .5) / steps)
                // The distance to cover cannot increase by more than half a
                // span on either side. Count any ambiguous interval as open.
                val sheltered = world.cover.any {
                    it.id != ChowkiId.WEST_FENCE && gap(it.shape, mid) + span * .5 <= 3.0
                }
                open = if (sheltered) .0 else open + span
                longest = maxOf(longest, open)
            }
        }
        return longest
    }

    private fun gap(shape: Shape, p: Vec2): Double = when (shape) {
        is Shape.Circle -> maxOf(.0, distance(p, Vec2(shape.x, shape.y)) - shape.r)
        is Shape.Box -> distance(p, Vec2(p.x.coerceIn(shape.x, shape.x + shape.w),
            p.y.coerceIn(shape.y, shape.y + shape.h)))
    }
}

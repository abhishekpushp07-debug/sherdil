package app.sherdil.game.campaign

import kotlin.math.PI
import org.junit.Assert.*
import org.junit.Test

class EscortGaitTest {
    @Test fun theConvoyUsesDistanceAndTheSameClockThroughCatchUpAndPause() {
        val normal = ChapterRun(3)
        val slow = ChapterRun(3)
        val move = Orders(north = 1.0)
        for (i in 0..135) {
            val t = i * 1_000_000_000L / 30
            normal.frame(t, { move }) {}
            if (i % 5 == 0) {
                slow.frame(t, { move }) {}
                for (index in 0..11) {
                    assertEquals(normal.gait.frame(Feature.MULE, index), slow.gait.frame(Feature.MULE, index))
                    assertEquals(normal.gait.heading(Feature.MULE, index), slow.gait.heading(Feature.MULE, index), 1e-8)
                }
            }
        }
        val before = List(12) { normal.gait.frame(Feature.MULE, it) }
        assertTrue(before.all { it in 1..12 })
        assertTrue("Twelve animals march in lockstep", before.distinct().size >= 6)
        assertTrue(normal.gait.heading(Feature.MULE, 11) > .05)
        normal.pause()
        normal.frame(50_000_000_000L, { move }) {}
        assertEquals(before, List(12) { normal.gait.frame(Feature.MULE, it) })
        // The front animal is slower than the player and walks the remaining gap.
        repeat(125) { i -> normal.frame(50_000_000_000L + (i + 1) * 33_333_334L, { Orders() }) {} }
        for (i in 0..11) assertEquals(0, normal.gait.frame(Feature.MULE, i))
    }

    @Test fun ladenMulesHaveRoomToSwingTheirLegsThroughTheBend() {
        val game = Rasad()
        repeat(245) {
            game.tick(if (game.y < 31) Orders(north = 1.0) else Orders())
            var last = Double.NaN
            game.companions { _, x, _, _ ->
                if (!last.isNaN()) assertTrue("Panniers collide", kotlin.math.abs(x - last) > .96)
                last = x
            }
        }
        assertEquals(1, game.step)
    }

    @Test fun twoMetresAreOneCycleAndLostOrReplacedWalkersCannotInheritHeading() {
        var east = 0.0
        var present = true
        val scene = object : Chapter by Gaon() {
            override fun companions(out: SceneSink) {
                if (present) out.put(Feature.FAMILY_C, east, 5.0)
                out.put(Feature.FAMILY_F, 8.0, 3.0)
            }
        }
        val gait = EscortGait()
        gait.observe(scene)
        val history = (1..25).map {
            east = .1 * it
            gait.observe(scene)
            assertEquals(0, gait.frame(Feature.FAMILY_F, 0))
            gait.frame(Feature.FAMILY_C, 0)
        }
        assertEquals((1..12).toSet(), history.toSet())
        assertEquals(history.take(5), history.takeLast(5))
        assertEquals(PI / 2, gait.heading(Feature.FAMILY_C, 0), 1e-6)
        gait.observe(scene)
        assertEquals(0, gait.frame(Feature.FAMILY_C, 0))
        assertEquals(PI / 2, gait.heading(Feature.FAMILY_C, 0), 1e-6)
        present = false
        gait.observe(scene)
        present = true
        east = -9.0
        gait.observe(scene)
        assertEquals(0, gait.frame(Feature.FAMILY_C, 0))
        assertEquals(.0, gait.heading(Feature.FAMILY_C, 0), 1e-6)
    }
}

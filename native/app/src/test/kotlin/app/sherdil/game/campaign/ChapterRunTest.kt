package app.sherdil.game.campaign

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.hypot

class ChapterRunTest {
    @Test fun touchRayMeetsTheSamePointOnTheMovingLandscape() {
        val lens = RouteLens()
        for ((w, h) in listOf(640 to 320, 720 to 720, 864 to 1040, 1920 to 1080)) {
            lens.resize(w, h)
            lens.follow(8.5, 55.5)
            for (x in listOf(-3.0, 0.0, 9.0)) for (y in listOf(54.0, 55.5, 67.0, 83.5)) {
                val px = lens.screenX(x, y)
                val py = lens.screenY(y)
                assertEquals(y, lens.groundY(py), .00005)
                assertEquals(x, lens.groundX(px, py), .00005)
                assertTrue(lens.visible(y))
            }
            assertFalse(lens.visible(29.0))
            assertFalse(lens.visible(52.5))
            assertEquals(w / 2f, lens.screenX(8.5, 55.5), .001f)
            assertTrue(lens.screenY(55.5) in .64f * h.. .8f * h)
        }
    }

    @Test fun twoDisplayRatesProduceTheSameWalkWithNoBackgroundTime() {
        for (id in 2..4) {
            val a = ChapterRun(id)
            val b = ChapterRun(id)
            val move = Orders(north = 1.0, low = true)
            for (i in 0..120) {
                val t = i * 1_000_000_000L / 60
                a.frame(t, { move }) {}
                if (i % 4 == 0) b.frame(t, { move }) {}
            }
            assertEquals(60L, a.ticks)
            assertEquals(a.ticks, b.ticks)
            assertEquals(a.chapter.y, b.chapter.y, .0001)
            assertTrue(hypot(a.chapter.x, a.chapter.y) > 1)
            a.pause()
            assertEquals(0, a.frame(70_000_000_000L, { move }) {})
            assertEquals(60L, a.ticks)
            assertEquals(5, a.frame(75_000_000_000L, { move }) {})
            assertEquals(65L, a.ticks)
        }
    }
}

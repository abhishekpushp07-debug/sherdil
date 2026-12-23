package app.sherdil.game.campaign

import org.junit.Assert.*
import org.junit.Test

class EscortLensTest {
    @Test fun backingUpDoesNotDropTheDistantTreeLine() {
        val game = ChapterRun(3)
        val lens = game.lens
        lens.resize(960, 540)
        fun scenery(): Set<String> {
            val props = mutableSetOf<String>()
            val sink = SceneSink { feature, x, y, scale -> assertTrue(props.add("$feature $x $y $scale")) }
            routeDressing(3, lens.dressingNorth, sink, game.chapter.y)
            return props
        }
        val close = scenery()
        repeat(15) { lens.frame(.0, .0, game.gait, true) }
        val wide = scenery()
        assertTrue(wide.size > close.size)
        assertTrue(wide.containsAll(close))
    }

    @Test fun boardingAnOutlyingPairDoesNotSnapTheViewToTheRemainingVillagers() {
        val lens = RouteLens().apply { resize(800, 800) }
        val gait = EscortGait()
        var aboard = false
        val party = object : Chapter by Gaon() {
            override fun companions(out: SceneSink) {
                if (!aboard) out.put(Feature.FAMILY_C, -5.0, -6.0)
                out.put(Feature.FAMILY_F, 1.0, -1.0)
            }
        }
        gait.observe(party)
        repeat(15) { lens.frame(.0, .0, gait, true) }
        val beforeX = lens.eyeX
        val beforeZ = lens.eyeZ
        aboard = true
        gait.observe(party)
        lens.frame(.0, .0, gait, true)
        assertEquals(beforeX, lens.eyeX, .25)
        assertEquals(beforeZ, lens.eyeZ, .4)
        repeat(30) { lens.frame(.0, .0, gait, true) }
        assertEquals(80.5, lens.eyeX, .01)
        assertEquals(436.8, lens.eyeZ, .01)
    }

    @Test fun theWholeColumnFitsBothDisplaysWithoutPausingOrChangingTheRoute() {
        for ((w, h) in listOf(960 to 540, 800 to 800, 700 to 900)) {
            val close = ChapterRun(3)
            val wide = ChapterRun(3)
            assertTrue(wide.canCheckEscort)
            assertFalse(ChapterRun(4).canCheckEscort)
            assertFalse(ChapterRun(2).canCheckEscort)
            for (i in 0..270) {
                val time = i * 1_000_000_000L / 30L
                val order = Orders(north = if (close.chapter.y < 31.0) 1.0 else .0)
                val looking = i in 12..170 || i >= 205
                if (i == 0) {
                    close.lens.resize(w, h)
                    wide.lens.resize(w, h)
                }
                close.frame(time, { order }) {}
                wide.frame(time, { order.copy(escort = looking) }) {}
                assertEquals(close.ticks, wide.ticks)
                assertEquals(close.chapter.y, wide.chapter.y, .0)
                assertEquals(close.chapter.step, wide.chapter.step)
                val lens = wide.lens
                if (i in 36..170) {
                    var trailing = 0
                    wide.chapter.companions { _, x, y, _ ->
                        trailing++
                        val px = lens.screenX(x, y)
                        val py = lens.screenY(y)
                        assertTrue("Out of frame at tick $i: $px, $py ($w, $h)",
                            px in (.09f * w)..(.91f * w) && py in (.30f * h)..(.86f * h))
                        assertEquals(y, lens.groundY(py), .0001)
                        assertEquals(x, lens.groundX(px, py), .0001)
                    }
                    assertEquals(12, trailing)
                    assertTrue(lens.screenY(wide.chapter.y) > .29f * h)
                    assertTrue(lens.eyeHeight > 8.0)
                }
                if (i == 196 || i == 270) {
                    assertEquals(close.lens.eyeHeight, lens.eyeHeight, .0001)
                    assertEquals(close.lens.eyeZ, lens.eyeZ, .0001)
                }
            }
            assertEquals(1, wide.chapter.step)
            assertFalse(wide.canCheckEscort)
        }
    }
}

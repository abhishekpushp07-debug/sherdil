package app.sherdil.game.campaign

import kotlin.math.hypot
import org.junit.Assert.*
import org.junit.Test

class ChapterRecordTest {
    @Test fun winsRaiseTheBestScoreAndUnlockTheClueAcrossReloads() {
        val record = ChapterRecord("")
        val first = Play(2)
        assertTrue(first.run.chapter.stars > 0)
        record.record(first.run)
        assertNull(record.bestStars(2))
        assertNull(record.clue(2))

        first.finishVillage(takeSpool = false)
        record.record(first.run)
        assertEquals(2, record.bestStars(2))
        assertTrue(requireNotNull(record.clue(2)).contains("outside"))
        assertNull(record.clue(3))

        val replay = Play(2)
        replay.finishVillage(takeSpool = true)
        val restored = ChapterRecord(record.encode())
        restored.record(replay.run)
        restored.record(first.run)
        assertEquals(3, restored.bestStars(2))
        assertEquals(restored.encode(), ChapterRecord(restored.encode()).encode())
    }

    @Test fun aChapterLossCannotRecordCompletion() {
        val exposed = Play(4)
        exposed.walk(.0, 12.0)
        repeat(420) { if (exposed.run.chapter.result == Result.LIVE) exposed.tick() }
        assertEquals(Result.LOST, exposed.run.chapter.result)

        val empty = ChapterRecord("")
        empty.record(exposed.run)
        assertNull(empty.bestStars(4))
        assertNull(empty.clue(4))
        val completed = ChapterRecord("v1|4:1")
        completed.record(exposed.run)
        assertEquals(1, completed.bestStars(4))
    }

    @Test fun malformedEntriesAreIgnoredWithoutDiscardingOtherCompletedChapters() {
        val record = ChapterRecord("v1|2:0|2:2|2:-1|3:0|3:8|04:1|4:3|4:0|5:3|junk")
        assertEquals("v1|2:2|3:0|4:3", record.encode())
        assertEquals(0, record.bestStars(3))
        assertTrue(requireNotNull(record.clue(3)).contains("route card"))
        assertTrue(requireNotNull(record.clue(4)).contains("different hand"))
        assertNull(record.clue(5))
        assertNull(ChapterRecord("unrecognized|2:3").bestStars(2))
        assertNull(ChapterRecord("v1|3:|3:999|3:2oops").clue(3))
    }

    private class Play(operation: Int) {
        val run = ChapterRun(operation)
        private val chapter get() = run.chapter
        private var frame = 0L

        init { run.frame(frame, { Orders() }, {}) }

        fun tick(input: Orders = Orders()) {
            frame += 33_333_334L
            assertEquals(1, run.frame(frame, { input }, {}))
        }

        fun walk(x: Double, y: Double, low: Boolean = true) {
            repeat(650) {
                val dx = x - chapter.x
                val dy = y - chapter.y
                val distance = hypot(dx, dy)
                if (distance < .18) return
                assertEquals(chapter.cue, Result.LIVE, chapter.result)
                tick(Orders(east = dx / distance, north = dy / distance, low = low))
            }
            fail("Couldn't reach $x, $y")
        }

        fun finishVillage(takeSpool: Boolean) {
            walk(-10.0, 5.0)
            tick(Orders(act = takeSpool, low = true))
            walk(-9.0, 17.0)
            for ((x, y) in listOf(-9.0 to 18.0, 8.0 to 26.0, -7.0 to 34.0)) {
                walk(x, y - 1.2)
                repeat(100) { tick(Orders(act = true, low = true)) }
            }
            walk(-10.4, 33.5)
            walk(-10.4, 40.0)
            walk(-8.0, 43.0)
            walk(.0, 52.0)
            repeat(220) { tick(Orders(low = true)) }
            repeat(6) {
                assertEquals(3, chapter.step)
                walk(chapter.goalX, chapter.goalY, low = false)
                val side = chapter.goalX
                var remaining = 450
                while (remaining-- > 0 && chapter.step == 3 && chapter.goalX == side) {
                    tick(Orders(act = true, low = true))
                }
            }
            assertEquals(4, chapter.step)
            walk(chapter.goalX, chapter.goalY)
            repeat(360) { if (chapter.result == Result.LIVE) tick(Orders(act = true, low = true)) }
            assertEquals(chapter.cue, Result.WON, chapter.result)
        }
    }
}

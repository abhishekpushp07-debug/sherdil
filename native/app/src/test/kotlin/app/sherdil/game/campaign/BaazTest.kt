package app.sherdil.game.campaign

import kotlin.math.hypot
import org.junit.Assert.*
import org.junit.Test

class BaazTest {
    private fun Baaz.walk(east: Double, north: Double, finish: Boolean = false) {
        repeat(800) {
            if (finish && result == Result.WON) return
            val dx = east - x
            val dy = north - y
            val distance = hypot(dx, dy)
            if (distance <= .25) return
            assertEquals(cue, Result.LIVE, result)
            tick(Orders(east = dx / distance, north = dy / distance))
        }
        fail("Couldn't reach $east, $north from $x, $y")
    }

    private fun Baaz.walkToGoal() = walk(goalX, goalY)

    private fun Baaz.waitForShot(line: String) {
        var left = 210
        while (cue == line && left-- > 0) tick(Orders(low = true))
        repeat(210) {
            tick(Orders(low = true))
            if (cue == line) return
        }
        fail("No shot at step $step, $x, $y: $cue")
    }

    @Test fun anEmptySmokePouchCannotSwallowTheDisplayedCrouchedAction() {
        val game = Baaz()
        val low = Orders(low = true)
        val press = low.copy(act = true)
        game.tick(press)
        repeat(129) { game.tick(low) }
        game.tick(press)
        repeat(129) { game.tick(low) }
        assertTrue(game.status.contains("Smoke 0"))
        for ((x, y) in listOf(-8.0 to 10.0, 7.0 to 19.0, -7.0 to 28.0, 0.0 to 38.0)) {
            game.waitForShot("The shot passed. Move now.")
            game.walk(x, y)
        }
        game.walkToGoal()
        game.tick(low)
        assertEquals("Collect", game.action)
        game.tick(press)
        assertEquals(2, game.step)
    }

    @Test fun `Baaz can be counter sniped and the logbook must leave with you`() {
        val game = Baaz()
        val passed = "The shot passed. Move now."
        val bolt = "Baaz fired. Bolt open."
        for ((x, y) in listOf(-8.0 to 10.0, 7.0 to 19.0, -7.0 to 28.0, 0.0 to 38.0)) {
            game.waitForShot(passed)
            game.walk(x, y)
        }
        assertEquals(1, game.step)
        game.tick(Orders(act = true))
        assertEquals(1, game.step)

        game.walkToGoal()
        game.tick(Orders(act = true))
        assertEquals(2, game.step)
        game.waitForShot(passed)
        game.walk(13.0, 44.0)
        assertEquals(1, game.stars)
        repeat(3) {
            game.waitForShot(passed)
            game.walkToGoal()
            game.waitForShot(passed)
            repeat(18) { game.tick(Orders(act = true)) }
        }
        assertEquals(3, game.step)

        game.walkToGoal()
        game.tick(Orders(act = true))
        assertTrue(game.status.contains("Baaz 260"))
        val firstPost = game.goalX
        game.waitForShot(bolt)
        val firstReport = requireNotNull(game.lastReport)
        assertEquals(game.aimEast, firstReport.sourceEast, .0)
        assertEquals(game.aimNorth, firstReport.sourceNorth, .0)
        assertEquals(game.x, firstReport.listenerEast, .0)
        assertEquals(game.y, firstReport.listenerNorth, .0)
        assertEquals(0, firstReport.damage)
        game.tick(Orders(act = true))
        assertEquals(192, game.bossHp)
        assertSame(firstReport, game.lastReport)
        assertTrue(game.cue.startsWith("Hit."))
        val replyAndReport = ChapterSound(4).apply { observe(game) }
        val replyOnly = ChapterSound(4).apply { observe(object : Chapter by game {}) }
        val mixed = ShortArray(4400).also(replyAndReport::render)
        val withoutReport = ShortArray(4400).also(replyOnly::render)
        assertTrue("An immediate counter-shot swallowed Baaz's report", mixed.indices.any {
            kotlin.math.abs(mixed[it] - withoutReport[it]) > 800
        })
        repeat(35) { game.tick(Orders(low = true)) }
        assertEquals("Baaz moved after only one shot", firstPost, game.goalX, .0)

        game.waitForShot(bolt)
        val secondReport = requireNotNull(game.lastReport)
        assertEquals(firstReport.serial + 1, secondReport.serial)
        game.tick(Orders(act = true))
        assertEquals("The second shot still leaves a bolt window", firstPost, game.goalX, .0)
        repeat(35) { game.tick(Orders(low = true)) }
        assertNotEquals(firstPost, game.goalX, .01)
        assertNotEquals(secondReport.sourceEast, game.aimEast, .01)
        assertSame(secondReport, game.lastReport)
        val glints = mutableListOf<Double>()
        game.scene { kind, _, _, scale -> if (kind == Feature.GLINT) glints += scale }
        assertTrue("Baaz left no false glint", .65 in glints)

        game.walkToGoal()
        repeat(2) {
            game.waitForShot(bolt)
            game.tick(Orders(act = true))
        }
        assertEquals(4, game.step)
        assertEquals(Result.LIVE, game.result)
        assertEquals(100, game.hp)

        game.walk(-9.0, 66.0)
        game.walk(0.0, 179.0)
        assertEquals("Extraction without the logbook", Result.LIVE, game.result)
        game.walkToGoal()
        game.tick(Orders(act = true))
        game.walk(game.goalX, game.goalY, finish = true)
        assertEquals(Result.WON, game.result)
        assertEquals(3, game.stars)
        assertTrue(game.cue.contains("another hand"))
    }

    @Test fun `an exposed soldier gets a warning before a loss and the run then stops`() {
        val game = Baaz()
        game.walk(0.0, 12.0)
        var sawWarning = false
        repeat(440) {
            if (game.risk > 0f && game.hp == 100) sawWarning = true
            game.tick(Orders(act = true))
            if (game.hp < 100) assertTrue("A shot landed before the scope warning", sawWarning)
        }
        assertEquals(Result.LOST, game.result)
        assertEquals(0, game.step)
        assertEquals(0, game.hp)
        assertTrue(game.cue.contains("rock"))
        val stoppedAt = game.y
        repeat(30) { game.tick(Orders(north = 1.0, low = true)) }
        assertEquals(stoppedAt, game.y, .0)
        assertEquals(Result.LOST, game.result)
    }
}

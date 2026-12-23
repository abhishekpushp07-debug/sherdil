package app.sherdil.game.campaign

import app.sherdil.game.night.PatrolStart
import kotlin.math.hypot
import org.junit.Assert.*
import org.junit.Test

class RasadTest {
    private fun Rasad.walkTo(east: Double, north: Double) {
        repeat(700) {
            val dx = east - x
            val dy = north - y
            val distance = hypot(dx, dy)
            if (distance < .3) return
            tick(Orders(east = dx / distance, north = dy / distance))
        }
        error("Cannot reach ($east, $north) from ($x, $y)")
    }

    private fun Rasad.waitFor(step: Int, limit: Int = 900, orders: () -> Orders = { Orders() }) {
        repeat(limit) {
            if (this.step == step) return
            assertEquals(Result.LIVE, result)
            tick(orders())
        }
        error("Still at step ${this.step}, expected $step")
    }

    private fun Rasad.escortAndClearSlide() {
        walkTo(0.0, 31.0)
        waitFor(1)
        repeat(80) { tick(Orders(act = true, low = true)) }
        assertEquals(1, step)
        walkTo(-8.0, 32.0)
        repeat(15) { tick(Orders(act = true)) }
        walkTo(0.0, 36.0)
        repeat(48) { tick(Orders(act = true, low = true)) }
        walkTo(-9.0, 35.0)
        waitFor(2)
    }

    private fun Rasad.column() = mutableListOf<Double>().also { positions ->
        scene { kind, _, north, _ -> if (kind == Feature.MULE) positions.add(north) }
    }

    private fun Rasad.runners() = buildList {
        scene { kind, east, north, _ -> if (kind == Feature.GUARD && north < 80.0) add(east to north) }
    }.sortedBy { it.first }

    private fun Rasad.firstRush() {
        escortAndClearSlide()
        walkTo(-4.0, 59.0)
        repeat(300) {
            if (cue.startsWith("Rush")) return
            tick(Orders())
        }
        error("The first rush never reached the ford")
    }

    @Test fun aimedBurstsStopTheAdvanceAndSendBothRunnersToCover() {
        val game = Rasad()
        game.firstRush()
        assertTrue(game.acceptsGroundAim())
        fun fireAtRunner() {
            val (east, north) = game.runners().first()
            game.tick(Orders(act = true, aimX = east, aimY = north))
        }

        repeat(10) { fireAtRunner() }
        assertEquals(4, game.roundsFired)
        val stalled = game.runners()
        repeat(4) { game.tick(Orders()) }
        assertEquals(stalled, game.runners())
        repeat(56) { if (game.cue.startsWith("Rush")) fireAtRunner() }
        assertEquals(14, game.roundsFired)
        assertFalse(game.acceptsGroundAim())
        assertTrue(game.cue.contains("Hold your fire", ignoreCase = true))
        assertEquals(0f, game.risk, 0f)
        val retreat = game.runners()
        assertEquals(2, retreat.size)
        repeat(20) { game.tick(Orders()) }
        val covered = game.runners()
        assertTrue(covered[0].first < retreat[0].first - 1.0)
        assertTrue(covered[1].first > retreat[1].first + 1.0)
        repeat(36) { game.tick(Orders()) }
        val rocks = buildList {
            game.scene { kind, east, north, _ -> if (kind == Feature.ROCK) add(east to north) }
        }
        val lastVisible = game.runners()
        assertEquals(2, lastVisible.size)
        assertTrue(lastVisible.all { (east, north) ->
            rocks.any { (rockEast, rockNorth) -> hypot(east - rockEast, north - rockNorth) < 1.2 }
        })
        repeat(9) { game.tick(Orders()) }
        assertTrue(game.runners().isEmpty())
        assertEquals(12, game.column().size)
        assertEquals(14, game.roundsFired)
    }

    @Test fun markingTheNearRunnerTurnsTheBodyAndMovesTheBraceBehindTheBarrel() {
        val game = Rasad()
        game.firstRush()
        val cast = ChapterCast(PatrolStart())
        cast.sync(game, Orders())
        val mark = Orders(act = true, aimX = -1.0, aimY = 68.0)
        repeat(14) {
            game.tick(mark)
            cast.sync(game, mark)
        }
        val bearing = kotlin.math.atan2(3.0, 9.0)
        assertEquals(bearing, cast.world.soldier.heading, 1e-7)
        assertEquals(-4.0 - .83 * kotlin.math.sin(bearing), game.x, 1e-7)
        assertEquals(59.0 - .83 * kotlin.math.cos(bearing), game.y, 1e-7)
        val release = Orders(east = 1.0)
        val before = game.x
        game.tick(release)
        cast.sync(game, release)
        assertTrue(game.x > before)
        assertNotNull(cast.world.soldier.gun)
    }

    @Test fun firingOutsideTheCrossingDoesNotSuppressTheRush() {
        val game = Rasad()
        game.firstRush()
        val start = game.runners()
        repeat(65) { game.tick(Orders(act = true, aimX = 16.0, aimY = 70.0)) }
        assertTrue(game.roundsFired >= 14)
        assertTrue(game.cue.startsWith("Rush"))
        assertTrue(game.runners()[0].second < start[0].second - 3.0)
        repeat(30) { game.tick(Orders()) }
        assertEquals(10, game.column().size)
        assertFalse(game.cue.contains("Hold your fire", ignoreCase = true))
    }

    @Test fun theTailMustClearTheBendAndTheLeaderCannotPassTheEscort() {
        val run = Rasad()
        repeat(45) { run.tick(Orders()) }
        assertTrue(run.column().max() < run.y)
        run.walkTo(0.0, 31.0)
        assertEquals(0, run.step)
        assertTrue(run.column().min() < 16.0)
        run.waitFor(1)
        val positions = run.column()
        assertEquals(12, positions.distinct().size)
        assertTrue(positions.min() >= 16.0)
        assertTrue(positions.max() < run.y)
    }

    @Test fun aSoldierWhoIgnoresRepeatedWarningsCanFallEvenWithAllTwelveMulesAlive() {
        val run = Rasad()
        run.walkTo(0.0, 31.0)
        run.waitFor(1)
        var warned = false
        var previous = run.hp
        repeat(1000) {
            if (run.risk > 0f) warned = true
            run.tick(Orders())
            if (previous > run.hp) {
                assertTrue(warned)
                warned = false
                previous = run.hp
            }
        }
        assertEquals(0, run.hp)
        assertEquals(Result.LOST, run.result)
        assertEquals(12, run.column().size)
    }

    @Test fun timelyDefenseAndLedgeApproachBringTheEntireColumnToTheDepot() {
        val game = Rasad()
        game.walkTo(-10.0, 13.0)
        repeat(25) { game.tick(Orders(act = true)) }
        game.escortAndClearSlide()
        game.walkTo(-4.0, 59.0)
        val start = game.step
        repeat(55 * 30) { game.tick(Orders(act = game.cue.startsWith("Rush"), low = true)) }
        assertEquals(start, game.step)
        game.waitFor(3, 6 * 30) { Orders(act = game.cue.startsWith("Rush"), low = true) }
        game.walkTo(10.0, 77.0)
        repeat(25) { game.tick(Orders(act = true, low = true)) }
        game.walkTo(9.0, 85.0)
        val before = game.hp
        var warning = false
        repeat(75) {
            game.tick(Orders(act = true))
            if (game.risk > 0f) warning = true
        }
        assertTrue(warning)
        assertTrue(game.hp < before)
        assertEquals(3, game.step)
        game.waitFor(4) { Orders(act = true, low = true) }
        assertTrue(game.cue.contains("surrender"))
        game.walkTo(0.0, 114.0)
        assertEquals(Result.LIVE, game.result)
        repeat(35 * 30) { game.tick(Orders()) }
        assertEquals(Result.WON, game.result)
        assertTrue(game.column().all { it >= 114.0 })
        assertEquals(3, game.stars)
        assertTrue(game.cue.contains("route card", ignoreCase = true))
    }

    @Test fun theFordHoldsForExactlySixtySecondsFromMounting() {
        val game = Rasad()
        game.escortAndClearSlide()
        repeat(150) { if (!game.mounted) game.tick(Orders(east = .2, north = 1.0)) }
        assertTrue(game.mounted)
        repeat(1798) { game.tick(Orders(act = game.cue.startsWith("Rush"))) }
        assertEquals(2, game.step)
        game.tick(Orders())
        assertEquals(3, game.step)
        assertEquals(12, game.column().size)
    }

    @Test fun sixSurvivorsAreEnoughOnlyAfterTheyAndTheEscortReachTheDepot() {
        val game = Rasad()
        game.escortAndClearSlide()
        game.walkTo(-4.0, 59.0)
        // Let the first three rushes through. Each costs exactly two animals.
        game.waitFor(3, 1801) {
            Orders(low = true, act = game.column().size == 6 && game.cue.startsWith("Rush"))
        }
        assertEquals(6, game.column().size)
        game.walkTo(9.0, 85.0)
        game.waitFor(4) { Orders(low = true, act = true) }
        game.walkTo(0.0, 109.0)
        repeat(900) { game.tick(Orders()) }
        assertTrue(game.column().all { it >= 114.0 })
        assertEquals(Result.LIVE, game.result)
        repeat(24) { game.tick(Orders(north = 1.0)) }
        assertEquals(Result.WON, game.result)
        assertEquals(1, game.stars)
    }

    @Test fun holdingTheTriggerThroughQuietWaterSpendsTheBeltBeforeTheLastRush() {
        val game = Rasad()
        game.escortAndClearSlide()
        game.walkTo(-4.0, 59.0)
        var flashes = 0
        repeat(60 * 30) {
            game.tick(Orders(act = true))
            game.scene { kind, _, _, _ -> if (kind == Feature.FIRING_GUN) flashes++ }
        }
        assertEquals(game.roundsFired, flashes)
        assertEquals(Result.LOST, game.result)
        assertEquals(2, game.step)
        assertEquals(204, game.roundsFired)
        assertTrue(game.cue.contains("mules"))
    }

    @Test fun warningsPrecedeLosingTheColumnWhenTheFordIsLeftUndefended() {
        val game = Rasad()
        game.escortAndClearSlide()
        game.walkTo(-4.0, 59.0)
        var warned = false
        repeat(60 * 30) {
            if (game.risk > 0f && game.cue.startsWith("Rush")) warned = true
            game.tick(Orders(low = true))
        }
        assertTrue(warned)
        assertEquals(Result.LOST, game.result)
        assertEquals(2, game.step)
        assertTrue(game.cue.contains("mules"))
        assertEquals(0, game.stars)
    }
}

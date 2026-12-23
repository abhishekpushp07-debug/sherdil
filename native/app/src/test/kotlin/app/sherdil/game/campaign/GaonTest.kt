package app.sherdil.game.campaign

import kotlin.math.hypot
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class GaonTest {
    private fun Gaon.walk(toX: Double, toY: Double, low: Boolean = true, untilDefense: Boolean = false) {
        repeat(650) {
            if (untilDefense && step == 3) return
            val dx = toX - x
            val dy = toY - y
            val gap = hypot(dx, dy)
            if (gap < .18) return
            assertEquals(cue, Result.LIVE, result)
            tick(Orders(east = dx / gap, north = dy / gap, low = low))
            for ((x, y) in familyPositions()) {
                for ((doorX, doorY) in listOf(-9.0 to 18.0, 8.0 to 26.0, -7.0 to 34.0)) {
                    assertFalse("A family member entered the house at $doorX, $doorY",
                        abs(x - doorX) < 2.65 && y > doorY + .4 && y < doorY + 5.2)
                }
            }
        }
        fail("Could not reach $toX, $toY from $x, $y")
    }

    private fun Gaon.familyPositions() = buildList {
        scene { kind, x, y, _ -> if (kind.name.startsWith("FAMILY")) add(x to y) }
    }

    private fun Gaon.rescue() {
        for ((destinationX, destinationY) in listOf(-9.0 to 18.0, 8.0 to 26.0, -7.0 to 34.0)) {
            walk(destinationX, destinationY - 1.2)
            repeat(100) { tick(Orders(act = true, low = true)) }
        }
        assertEquals(2, step)
    }

    private fun Gaon.escort(stopAtArrival: Boolean = false) {
        walk(-10.4, 33.5)
        walk(-10.4, 40.0)
        walk(-8.0, 43.0)
        walk(0.0, 52.0, untilDefense = stopAtArrival)
        repeat(220) { if (!stopAtArrival || step == 2) tick(Orders(low = true)) }
        assertEquals(3, step)
    }

    @Test fun houseStopsForwardMovementButAllowsSlidingAroundItsCorner() {
        val chapter = Gaon()
        chapter.walk(-10.0, 5.0)
        chapter.walk(-9.0, 17.0)
        repeat(65) { chapter.tick(Orders(north = 1.0, low = true)) }
        assertEquals(1, chapter.step)
        assertTrue("The doorway remains reachable", chapter.y > 17.8)
        assertTrue("Walked through the front wall to ${chapter.y}", chapter.y < 18.4)
        repeat(40) { chapter.tick(Orders(east = -1.0, north = 1.0, low = true)) }
        assertTrue("The stick should slide left along the wall", chapter.x < -12.0)
        chapter.walk(-12.5, 24.0)
        assertTrue(chapter.y > 23.8)
    }

    @Test fun aNearbyGuardCanSeeAroundButNotThroughTheHouse() {
        val chapter = Gaon()
        chapter.walk(-10.0, 5.0)
        chapter.walk(-9.0, 18.0)
        repeat(20) {
            chapter.tick(Orders())
            var guardRange = Double.POSITIVE_INFINITY
            chapter.scene { kind, x, y, _ ->
                if (kind == Feature.GUARD) guardRange = hypot(chapter.x - x, chapter.y - y)
            }
            assertTrue("The occluded guard must be near enough to see an open soldier", guardRange < 5.4)
            assertEquals(0f, chapter.risk, .0f)
        }
        chapter.walk(-5.6, 18.0)
        repeat(16) { chapter.tick(Orders()) }
        assertTrue("The guard should see a soldier around the corner", chapter.risk > .35f)
    }

    @Test fun aRescuedPairFollowsAroundTheHouseAndReturnsToTheirFormation() {
        val chapter = Gaon()
        chapter.walk(-10.0, 5.0)
        chapter.walk(-9.0, 16.8)
        repeat(100) { chapter.tick(Orders(act = true, low = true)) }
        assertEquals(2, chapter.familyPositions().size)

        chapter.walk(-12.5, 17.6)
        chapter.walk(-12.5, 24.5)
        chapter.walk(-9.0, 24.5)
        repeat(90) { chapter.tick(Orders(low = true)) }
        val (left, right) = chapter.familyPositions()
        assertTrue(left.second > 23.2 && right.second > 23.2)
        assertTrue(left.first < chapter.x && right.first > chapter.x)
    }

    @Test fun quietRescueAndTimedGateDefenseBoardAllSixVillagers() {
        val chapter = Gaon()
        chapter.walk(-10.0, 5.0)
        chapter.tick(Orders(act = true, low = true))
        assertEquals(3, chapter.stars)
        chapter.walk(-9.0, 17.0)
        assertEquals(1, chapter.step)
        chapter.rescue()
        chapter.escort()
        repeat(6) {
            chapter.walk(chapter.goalX, chapter.goalY, low = false)
            val defendedAt = chapter.goalX
            repeat(450) tick@{
                if (chapter.step != 3 || chapter.goalX != defendedAt) return@tick
                chapter.tick(Orders(act = true, low = true))
            }
        }
        assertEquals(4, chapter.step)
        assertEquals(Result.LIVE, chapter.result)
        chapter.walk(chapter.goalX, chapter.goalY)
        repeat(360) {
            if (chapter.result == Result.LIVE) chapter.tick(Orders(act = true, low = true))
        }
        assertEquals(chapter.cue, Result.WON, chapter.result)
        assertEquals(3, chapter.stars)
        assertTrue(chapter.cue.contains("phones"))
    }

    @Test fun abandoningAnAttackedSideLosesTheGateBeforeTheTruckArrives() {
        val chapter = Gaon()
        chapter.walk(-10.0, 5.0)
        chapter.walk(-9.0, 17.0)
        chapter.rescue()
        chapter.escort()
        var warning = false
        repeat(600) {
            chapter.tick(Orders())
            if (chapter.result == Result.LIVE && chapter.risk > .4f) warning = true
        }
        assertTrue(warning)
        assertEquals(Result.LOST, chapter.result)
        assertTrue(chapter.cue.contains("gate", ignoreCase = true))
    }

    @Test fun theFullHoldTelegraphsDifferentApproachesAndEscalatesBeforeTheTruckArrives() {
        val chapter = Gaon().apply {
            walk(-10.0, 5.0)
            walk(-9.0, 17.0)
            rescue()
            escort(stopAtArrival = true)
        }
        val posts = mutableListOf<Double>()
        val groups = mutableListOf<Int>()
        repeat(90 * 30) { tick ->
            assertEquals(Result.LIVE, chapter.result)
            assertEquals("The truck arrived before 90 seconds", 3, chapter.step)
            if (tick % 450 == 0) {
                posts += chapter.goalX
                val side = if (chapter.goalX < .0) "west" else "east"
                assertTrue("No early $side tell: ${chapter.cue}", chapter.cue.contains(side, ignoreCase = true))
                var approach = 0
                chapter.scene { kind, _, _, _ -> if (kind == Feature.GUARD) approach++ }
                groups += approach
            }
            if (tick % 450 < 90) assertEquals("Pressure before the side tell could be acted on", 0f, chapter.risk, .0f)
            val dx = chapter.goalX - chapter.x
            val dy = chapter.goalY - chapter.y
            val scale = hypot(dx, dy).coerceAtLeast(1.0)
            chapter.tick(Orders(east = dx / scale, north = dy / scale, act = true, low = true))
            if (chapter.step == 3) assertTrue(chapter.status.startsWith("Gate 100%"))
        }
        assertEquals(4, chapter.step)
        assertEquals(6, posts.distinct().size)
        assertTrue(posts.zipWithNext().any { (a, b) -> a * b > .0 })
        assertTrue(groups.last() > groups.first())
    }

    @Test fun holdingAfterContactDrivesAnApproachBackWithoutGateDamage() {
        val chapter = Gaon().apply {
            walk(-10.0, 5.0)
            walk(-9.0, 17.0)
            rescue()
            escort(stopAtArrival = true)
        }
        chapter.walk(chapter.goalX, chapter.goalY)
        var ticks = 210
        while (chapter.risk < .35f && ticks-- > 0) chapter.tick(Orders())
        assertTrue("The approaching group never applied pressure", chapter.risk >= .35f)
        assertTrue(chapter.status.startsWith("Gate 100%"))

        repeat(160) {
            if (!chapter.cue.contains("fell back")) chapter.tick(Orders(act = true, low = true))
        }
        assertTrue(chapter.cue, chapter.cue.contains("fell back"))
        repeat(54) { chapter.tick(Orders()) }
        var attackers = 0
        chapter.scene { kind, _, _, _ -> if (kind == Feature.GUARD) attackers++ }
        assertEquals(0, attackers)
        assertEquals(0f, chapter.risk, .0f)
        assertTrue(chapter.status.startsWith("Gate 100%"))
    }
}

package app.sherdil.game.campaign

import kotlin.math.hypot
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class GaonTest {
    private fun Gaon.walk(toX: Double, toY: Double, low: Boolean = true) {
        repeat(650) {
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

    private fun Gaon.escort() {
        walk(-10.4, 33.5)
        walk(-10.4, 40.0)
        walk(-8.0, 43.0)
        walk(0.0, 52.0)
        repeat(220) { tick(Orders(low = true)) }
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
}

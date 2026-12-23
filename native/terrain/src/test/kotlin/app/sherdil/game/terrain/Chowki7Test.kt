package app.sherdil.game.terrain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Chowki7Test {
    private val ground = Chowki7.create()

    @Test fun everyBoundaryIncludesTheLastSampleAndNothingBeyondIt() {
        for (east in listOf(0.0, 53.25, 160.0)) {
            for (south in listOf(0.0, 73.5, 220.0)) {
                assertNotNull(ground.floor(east, south))
            }
            assertNull(ground.floor(east, -Double.MIN_VALUE))
            assertNull(ground.floor(east, Math.nextUp(220.0)))
        }
        for (south in listOf(0.0, 73.5, 220.0)) {
            assertNull(ground.floor(-Double.MIN_VALUE, south))
            assertNull(ground.floor(Math.nextUp(160.0), south))
        }
        assertNull(ground.floor(Double.NaN, 0.0))
        assertNull(ground.floor(0.0, Double.POSITIVE_INFINITY))
    }

    @Test fun theArmouryIsDueWestAndTheTrenchIsDownhill() {
        val post = Chowki7.post
        assertEquals(GroundAnchor(80.0, 110.0), post)
        assertEquals(GroundAnchor(post.east - 30, post.south), Chowki7.hut)
        assertTrue(Chowki7.tank.east > post.east)
        assertTrue(Chowki7.trench.south > post.south)
        fun height(at: GroundAnchor) = checkNotNull(ground.floor(at.east, at.south)).up
        assertEquals(0.0, height(post), 0.0)
        assertTrue(height(Chowki7.trench) < height(post))
        // Buildings need level foundations, including off-centre points.
        for (at in listOf(post, Chowki7.hut, Chowki7.tank)) {
            val corner = GroundAnchor(at.east + 2, at.south - 2)
            assertEquals(height(at), height(corner), 0.001)
        }
    }

    @Test fun theCrestIsAboveThePostAndTheSouthApproachIsBelowIt() {
        val report = ground.report
        assertEquals(2.0, report.spacing, 0.0)
        assertEquals(81 * 111, report.sampleCount)
        assertTrue(report.crest.south < Chowki7.post.south)
        assertTrue(report.crest.up > 10)
        assertTrue(report.lowest.south > Chowki7.post.south)
        assertTrue(report.lowest.up < -10)
        assertTrue(ground.floor(80.0, 48.0)!!.up > ground.floor(80.0, 0.0)!!.up)
        assertEquals(report, Chowki7.create().report)
        println("Chowki 7 in metres: $report")
    }
}

package app.sherdil.game.terrain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class TerrainRayTest {
    private val flat = GridSight(4, 4, 1.0) { 0.0 }

    private fun cover(x: Double, z: Double, x1: Double, z1: Double, vararg expected: Int) {
        // Encode a cell as row * 10 + column. Check both directions including endpoint contacts.
        fun check(a: Double, b: Double, c: Double, d: Double) {
            val visits = mutableListOf<Int>()
            flat.cells(a, b, c, d) { col, row -> visits.add(row * 10 + col) }
            assertEquals(expected.sorted(), visits.sorted())
        }
        check(x, z, x1, z1)
        check(x1, z1, x, z)
    }

    @Test fun horizontalVerticalAndOutsideSegmentsVisitEachTouchedCellExactlyOnce() {
        cover(-1.0, 1.5, 5.0, 1.5, 10, 11, 12)
        cover(1.5, 0.1, 1.5, 2.9, 1, 11, 21)
        cover(-1.0, 3.0, 5.0, 3.0, 20, 21, 22)
        cover(3.0, 0.0, 3.0, 3.0, 2, 12, 22)
        cover(1.0, 0.2, 1.0, 2.8, 0, 1, 10, 11, 20, 21)
        cover(0.2, 1.0, 2.8, 1.0, 0, 1, 2, 10, 11, 12)
        cover(-1.0, 3.1, 5.0, 3.1)
        cover(-1.2, 1.0, 1.0, -1.2)
    }

    @Test fun cornersIncludeBothSideCellsButANearMissDoesNot() {
        cover(0.5, 0.5, 2.5, 2.5, 0, 1, 10, 11, 12, 21, 22)
        cover(2.5, 0.5, 0.5, 2.5, 2, 1, 12, 11, 10, 21, 20)
        cover(0.5, 0.5, 2.5, 2.500001, 0, 10, 11, 21, 22)
        cover(1.0, 1.0, 2.0, 2.0, 0, 1, 10, 11, 12, 21, 22)
        cover(1.0, 1.0, 1.0, 1.0, 0, 1, 10, 11)
        cover(-1.0, 1.0, 1.0, -1.0, 0)
    }

    @Test fun crestBlocksEitherDirectionUntilBothEyesRiseAboveIt() {
        val crest = GridSight(5, 2, 1.0) { i -> if (i % 5 == 2) 3.0 else 0.0 }
        for (start in listOf(0.0, 4.0)) {
            fun sight(y: Double) = crest.firstHit(start, 0.4, y, 4 - start, 0.4, y)
            assertEquals(0.375, sight(1.5)!!, 1e-12)
            assertEquals(0.5, sight(3.0)!!, 1e-12)
            assertNull(sight(3.000001))
        }
    }

    @Test fun descendingShotStrikesTheFirstBankAndStopsReadingBeforeTheNextOne() {
        val hills = GridSight(5, 2, 1.0) { i ->
            val col = i % 5
            assertTrue("Read past the first impact", col <= 1)
            if (col == 1 || col == 3) 3.0 else 0.0
        }
        // The shot falls as 3.5 - 3t while the first slope rises as 12t.
        assertEquals(3.5 / 15, hills.firstHit(0.0, 0.3, 3.5, 4.0, 0.3, 0.5)!!, 1e-12)
    }

    @Test fun theInternalDiagonalCanBlockAboveBothCellEndpoints() {
        val folded = GridSight(2, 2, 2.0) { if (it == 1 || it == 2) 4.0 else 0.0 }
        assertEquals(0.25, folded.firstHit(0.0, 0.0, 2.0, 2.0, 2.0, 2.0)!!, 1e-12)
        assertEquals(0.5, folded.firstHit(0.0, 0.0, 4.0, 2.0, 2.0, 4.0)!!, 1e-12)
        assertNull(folded.firstHit(0.0, 2.0, 4.001, 2.0, 0.0, 4.001))
        assertEquals(0.5, folded.firstHit(0.5, 0.5, 4.0, 0.5, 0.5, 0.0)!!, 1e-12)
    }

    @Test fun clippingPreservesTheOriginalFractionAndOutsideHasNoGround() {
        assertEquals(0.8, flat.firstHit(-2.0, 0.5, -1.0, 0.5, 0.5, -1.0)!!, 1e-12)
        assertEquals(1.0, flat.firstHit(-1.0, 0.5, 1.0, 0.0, 0.5, 0.0)!!, 1e-12)
        assertEquals(0.0, flat.firstHit(1.0, 1.0, -1.0, 1.0, 1.0, 2.0)!!, 1e-12)
        assertNull(flat.firstHit(-2.0, 0.5, -1.0, -1.0, 0.5, -1.0))
        assertNull(flat.firstHit(3.0, 3.0, 1.0, 3.0, 3.0, 1.0))
        assertThrows(IllegalArgumentException::class.java) { GridSight(1, 3, 1.0) { 0.0 } }
        assertThrows(IllegalArgumentException::class.java) { GridSight(3, 3, 0.0) { 0.0 } }
    }

    @Test fun verticalPicksOverTheBakedHillsideMatchTheSimulationTriangles() {
        val ground = Chowki7.create()
        val xyz = ground.mesh().positions
        val sight = GridSight(ground.columns, ground.rows, ground.spacing) { xyz[it * 3 + 1].toDouble() }
        val random = Random(1881)
        repeat(100) {
            val x = ground.width * random.nextDouble()
            val z = ground.depth * random.nextDouble()
            val t = sight.firstHit(x, z, 50.0, x, z, -50.0)!!
            assertEquals(ground.floor(x, z)!!.up, 50.0 - 100.0 * t, 1e-5)
        }
    }
}

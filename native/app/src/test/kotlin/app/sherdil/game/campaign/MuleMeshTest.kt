package app.sherdil.game.campaign

import app.sherdil.game.expedition.Batch
import java.nio.ByteOrder
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class MuleMeshTest {
    private fun plantedZ(mesh: Batch, side: Int): Double {
        val points = mesh.vertices.duplicate().order(ByteOrder.nativeOrder())
        val sole = (0 until mesh.count).mapNotNull { i ->
            val offset = i * 20
            val x = points.getFloat(offset)
            val y = points.getFloat(offset + 4)
            points.getFloat(offset + 8).toDouble().takeIf { x * side > .09 && abs(y) < .003 }
        }
        assertTrue("No planted hoof on side $side", sole.isNotEmpty())
        assertTrue("Both hooves are down on side $side", sole.max() - sole.min() < .26)
        return (sole.min() + sole.max()) * .5
    }

    @Test fun twelveAnimatedPosesPreserveTopologyAndWrapAtTheStrideBoundary() {
        val rest = muleMesh(null)
        val poses = (0 until 12).map { muleMesh(it / 12.0) }
        for (pose in poses) {
            assertEquals(rest.count, pose.count)
            assertTrue(pose.count < 4800)
            assertEquals(rest.indexCount, pose.indexCount)
            assertEquals(rest.indices, pose.indices)
            assertFalse("A travelling pose matches the parked pose", rest.vertices == pose.vertices)
            val coordinates = pose.vertices.duplicate().order(ByteOrder.nativeOrder())
            for (i in 0 until pose.count) {
                val offset = i * 20
                assertTrue((0..2).all { coordinates.getFloat(offset + 4 * it).isFinite() })
                assertTrue("A foot sinks below the road", coordinates.getFloat(offset + 4) >= -.001f)
            }
        }
        assertEquals(12, poses.map { it.vertices }.distinct().size)
        assertEquals(poses.first().vertices, muleMesh(1.0).vertices)
    }

    @Test fun opposingDiagonalPairsKeepTheirWorldContactsUnderTheMovingRoot() {
        val first = muleMesh(2 / 12.0)
        val next = muleMesh(4 / 12.0)
        val opposite = muleMesh(8 / 12.0)
        assertTrue(plantedZ(first, -1) < -.2 && plantedZ(first, 1) > .0)
        assertTrue(plantedZ(opposite, -1) > .0 && plantedZ(opposite, 1) < -.2)
        for (side in listOf(-1, 1)) {
            val movedBy = (plantedZ(next, side) - plantedZ(first, side)) * .84
            assertEquals("Stance foot slipped against the convoy", 2.05 * 2 / 12, movedBy, .0001)
        }
    }
}

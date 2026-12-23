package app.sherdil.game.campaign

import java.nio.ByteOrder
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class BridgeFallTest {
    private fun draw(age: Int) = buildList {
        val matrix = FloatArray(16)
        forEachBridgePart(age, matrix) { kind -> add(kind to matrix.copyOf()) }
    }

    private fun part(age: Int, kind: BridgePiece) = draw(age).single { it.first == kind }.second

    @Test fun theLampShattersBeforeTheSuspensionGivesWay() {
        val intact = draw(-1).map { it.first }
        assertEquals(intact, draw(LAMP_TICK - 1).map { it.first })
        assertTrue(BridgePiece.GLOW in intact)
        val afterLamp = draw(LAMP_TICK).map { it.first }
        assertFalse(BridgePiece.GLOW in afterLamp)
        assertTrue(BridgePiece.LAMP in afterLamp)
        assertTrue(BridgePiece.GLASS in afterLamp)
        assertTrue(BridgePiece.CABLE in afterLamp)
        assertTrue(BridgePiece.CABLE in draw(ROPE_TICK - 1).map { it.first })
        val afterRope = draw(ROPE_TICK).map { it.first }
        assertFalse(BridgePiece.CABLE in afterRope)
        assertTrue(BridgePiece.SOUTH_TAIL in afterRope)
        assertTrue(BridgePiece.NORTH_TAIL in afterRope)
        assertFalse(BridgePiece.GLASS in afterRope)
        assertArrayEquals(part(-1, BridgePiece.SOUTH_HALF), part(ROPE_TICK - 1, BridgePiece.SOUTH_HALF), 0f)
        assertArrayEquals(part(-1, BridgePiece.NORTH_HALF), part(ROPE_TICK - 1, BridgePiece.NORTH_HALF), 0f)
    }

    @Test fun theHalvesKeepTheirBankHingesAndRestBelowTheRoad() {
        for ((kind, free, north) in listOf(
            Triple(BridgePiece.SOUTH_HALF, -2f, 58.5f),
            Triple(BridgePiece.NORTH_HALF, 2f, 62.5f),
        )) {
            val intact = part(-1, kind)
            assertEquals(north, 430f - intact[14], .00001f)
            for (age in ROPE_TICK..145) {
                val matrix = part(age, kind)
                for (i in 12..15) assertEquals("$kind moved at its hinge on tick $age", intact[i], matrix[i], 0f)
                assertEquals(1f, matrix[9] * matrix[9] + matrix[10] * matrix[10], .00001f)
                val tipHeight = matrix[13] + free * matrix[9]
                val tipNorth = 430f - (matrix[14] + free * matrix[10])
                assertTrue("$kind intersects the trench bottom at tick $age", tipHeight >= -3f)
                assertTrue("$kind crossed its bank at tick $age", tipNorth in 58.5f..62.5f)
            }
            val falling = part(58, kind)
            assertTrue("$kind did not fall near vertical", falling[13] + free * falling[9] < -1.65f)
            assertNotEquals("$kind never rebounded", falling[10], part(82, kind)[10], .015f)
            val settled = part(145, kind)
            assertTrue("$kind could still be crossed", settled[13] + free * settled[9] < -1.50f)
            assertArrayEquals(settled, part(220, kind), 0f)
            val deck = bridgePiece(kind)
            assertEquals(BRIDGE_HALF_WIDTH.toFloat(), deck.bounds[3], .04f)
        }
    }

    @Test fun theScreeFollowsBothBanksWithoutCrowdingTheCrossing() {
        val mesh = bridgePiece(BridgePiece.SCREE)
        val vertices = mesh.vertices.duplicate().order(ByteOrder.nativeOrder())
        val points = List(mesh.count) { index ->
            val at = index * 20
            Triple(vertices.getFloat(at), vertices.getFloat(at + 4), vertices.getFloat(at + 8))
        }
        assertTrue(points.all { (x, height, _) -> abs(x) in 1.8f..5.45f && height <= .34f })
        assertTrue(points.any { it.second > .16f })
        assertTrue(mesh.indexCount < 2000)
        for (end in listOf(-1, 1)) for (bank in listOf(-1, 1)) {
            assertTrue("Sparse scree at end $end bank $bank",
                points.count { (x, _, z) -> x * end > 3.8f && z * bank > 1.6f } > 60)
        }
        assertArrayEquals(part(-1, BridgePiece.SCREE), part(145, BridgePiece.SCREE), 0f)
    }

    @Test fun theRendererReceivesRigidCachedMeshesAndFragmentsStayNearTheLamp() {
        for (kind in BridgePiece.entries) {
            val mesh = bridgePiece(kind)
            assertSame(mesh, bridgePiece(kind))
            assertTrue("$kind has no triangles", mesh.indexCount >= 3 && mesh.indexCount % 3 == 0)
            assertEquals(mesh.count * 20, mesh.vertices.remaining())
        }
        val glass = draw(LAMP_TICK + 8).filter { it.first == BridgePiece.GLASS }.map { it.second }
        assertTrue(glass.size >= 4)
        assertEquals(glass.size, glass.map { it[12] to it[14] }.distinct().size)
        assertTrue(glass.all { it[12] in 79.3f..80.7f && 430f - it[14] in 56.3f..57.7f && it[13] > 0f })
        assertFalse(draw(145).any { it.first == BridgePiece.GLASS || it.first == BridgePiece.GLOW })
    }
}

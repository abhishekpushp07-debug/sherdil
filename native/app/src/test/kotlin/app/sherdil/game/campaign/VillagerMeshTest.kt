package app.sherdil.game.campaign

import app.sherdil.game.expedition.Batch
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class VillagerMeshTest {
    private data class Vertex(val x: Float, val y: Float, val z: Float, val r: Int, val g: Int)

    private fun Batch.points() = sequence {
        val data = vertices.duplicate().order(ByteOrder.nativeOrder())
        repeat(count) { index ->
            val i = index * 20
            yield(Vertex(data.getFloat(i), data.getFloat(i + 4), data.getFloat(i + 8),
                data.get(i + 12).toInt() and 255, data.get(i + 13).toInt() and 255))
        }
    }

    private fun List<Vertex>.sole(left: Boolean) = filter {
        (it.x < 0f) == left && it.y < .40f && it.r in 28..49 && it.g in 30..52
    }

    private fun List<Vertex>.hand(left: Boolean) = filter {
        (it.x < 0f) == left && kotlin.math.abs(it.x) > .16f && it.y in .80f..1.42f &&
            it.r in 145..190 && it.g in 108..153
    }

    @Test fun sampledRunPreservesTheIdleIndexOrderAndVertexBudgetForAllSixOutfits() {
        for (index in 0..5) {
            val idle = villagerMesh(index, null)
            repeat(12) { frame ->
                val moving = villagerMesh(index, frame / 12.0)
                assertTrue(moving.count in 1..5300)
                assertEquals(idle.count, moving.count)
                assertEquals(idle.indices, moving.indices)
                assertTrue(moving.points().all { it.x.isFinite() && it.y.isFinite() && it.z.isFinite() })
            }
        }
    }

    @Test fun feetAlternateAndThePlantedSoleCancelsForwardTravel() {
        val first = villagerMesh(0, 0.0).points().toList()
        val later = villagerMesh(0, .25).points().toList()
        val opposite = villagerMesh(0, .50).points().toList()
        val left = first.sole(true)
        val right = first.sole(false)
        assertTrue(left.minOf { it.y } < .025)
        assertTrue(right.minOf { it.y } > .055)
        assertTrue(opposite.sole(false).minOf { it.y } < .025)
        assertTrue(opposite.sole(true).minOf { it.y } > .055)
        assertEquals(.50, later.sole(true).map { it.z }.average() - left.map { it.z }.average(), .015)
        assertEquals(left.minOf { it.y }, later.sole(true).minOf { it.y }, .002f)
        assertTrue(first.hand(true).map { it.z }.average() > first.hand(false).map { it.z }.average())
        assertTrue(opposite.hand(true).map { it.z }.average() < opposite.hand(false).map { it.z }.average())
    }
}

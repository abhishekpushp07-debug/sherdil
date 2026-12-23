package app.sherdil.game.terrain

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class TerrainMeshTest {
    @Test fun everyGridVertexAndFaceUsesTheSameElevationsAndDiagonalAsTheFloor() {
        val field = Chowki7.create()
        val mesh = field.mesh()
        assertEquals(81 * 111 * 3, mesh.positions.size)
        assertEquals(80 * 110 * 6, mesh.indices.size)
        val visited = BooleanArray(80 * 110)
        for (i in 0 until 81 * 111) {
            val point = TerrainFrame.read(mesh.positions, i * 3)
            assertEquals((i % 81) * 2.0, point.east, 0.0)
            assertEquals((i / 81) * 2.0, point.south, 0.0)
            assertEquals(field.floor(point.east, point.south)!!.up, point.up, 0.00001)
        }

        for (i in mesh.indices.indices step 6) {
            val face = IntArray(6) { mesh.indices[i + it].toInt() and 0xffff }
            val nw = face[0]
            assertArrayEquals(intArrayOf(nw, nw + 81, nw + 1, nw + 82, nw + 1, nw + 81), face)
            visited[(nw / 81) * 80 + nw % 81] = true
            for (offset in listOf(0, 3)) {
                val p = TerrainFrame.read(mesh.positions, face[offset] * 3)
                val q = TerrainFrame.read(mesh.positions, face[offset + 1] * 3)
                val r = TerrainFrame.read(mesh.positions, face[offset + 2] * 3)
                val hit = field.floor((p.east + q.east + r.east) / 3, (p.south + q.south + r.south) / 3)!!
                assertEquals((p.up + q.up + r.up) / 3, hit.up, 0.00001)
                assertEquals((p.up - q.up) / (q.south - p.south), hit.normal.south / hit.normal.up, 0.00001)
                assertEquals((p.up - r.up) / (r.east - p.east), hit.normal.east / hit.normal.up, 0.00001)
            }
        }
        assertTrue(visited.all { it })
    }

    @Test fun allNeighbouringPatchesReferenceTheSameVerticesAndShadingNormals() {
        val mesh = Chowki7.create().mesh()
        assertEquals(mesh.positions.size, mesh.normals.size)
        val vertices = mesh.patches.map { patch ->
            (patch.firstIndex until patch.firstIndex + patch.indexCount)
                .mapTo(mutableSetOf()) { mesh.indices[it].toInt() and 0xffff }
        }
        assertEquals(8 * 11, vertices.size)
        for ((index, ids) in vertices.withIndex()) {
            assertEquals(11 * 11, ids.size)
            if (index % 8 > 0) assertEquals(11, ids.intersect(vertices[index - 1]).size)
            if (index >= 8) assertEquals(11, ids.intersect(vertices[index - 8]).size)
        }
        for (i in mesh.normals.indices step 3) {
            val n = TerrainFrame.read(mesh.normals, i)
            assertTrue(n.up > 0.0)
            assertEquals(1.0, n.east * n.east + n.south * n.south + n.up * n.up, 0.00001)
        }
    }

    @Test fun aCreaseOnAPatchEdgeIsSmoothedByFacesFromBothSides() {
        val field = HeightField(12, 3, 1.0) { x, _ -> if (x <= 10) 0.0 else x - 10.0 }
        val mesh = field.mesh()
        val n = TerrainFrame.read(mesh.normals, (12 + 10) * 3)
        assertEquals(2, mesh.patches.size)
        assertEquals(-1 / sqrt(5.0), n.east, 0.00001)
        assertEquals(2 / sqrt(5.0), n.up, 0.00001)
        assertEquals(0.0, n.south, 0.0)
        mesh.positions.fill(99f)
        assertEquals(0.5, field.floor(10.5, 1.0)!!.up, 0.0)
    }
}

package app.sherdil.game.terrain

import kotlin.math.sqrt

/** Contiguous draw range into one shared unsigned-short index buffer, in index units. */
internal data class TerrainPatch(val firstIndex: Int, val indexCount: Int)

/** Renderer-owned arrays. The simulation never references an exported buffer. */
internal class TerrainMesh(field: HeightField) {
    val positions = FloatArray(field.report.sampleCount * 3)
    val normals = FloatArray(positions.size)
    val indices = ShortArray((field.columns - 1) * (field.rows - 1) * 6)
    val patches: List<TerrainPatch>

    init {
        field.writePositions(positions)
        val cellsAcross = field.columns - 1
        val cellsDown = field.rows - 1
        val span = 10 // 20 m patches on Chowki 7
        patches = buildList {
            var next = 0
            for (top in 0 until cellsDown step span) {
                for (left in 0 until cellsAcross step span) {
                    val start = next
                    for (row in top until minOf(top + span, cellsDown)) {
                        for (col in left until minOf(left + span, cellsAcross)) {
                            val nw = row * field.columns + col
                            writeFace(field, nw, true, next)
                            writeFace(field, nw, false, next + 3)
                            next += 6
                        }
                    }
                    add(TerrainPatch(start, next - start))
                }
            }
        }
        // Normalize only after every patch has contributed to its shared border vertices.
        for (i in normals.indices step 3) {
            val x = normals[i]
            val y = normals[i + 1]
            val z = normals[i + 2]
            val length = sqrt(x * x + y * y + z * z)
            normals[i] = x / length
            normals[i + 1] = y / length
            normals[i + 2] = z / length
        }
    }

    private fun writeFace(field: HeightField, nw: Int, first: Boolean, offset: Int) {
        field.triangle(nw, first) { a, b, c, slopeX, slopeZ ->
            indices[offset] = a.toShort()
            indices[offset + 1] = b.toShort()
            indices[offset + 2] = c.toShort()
            // Unnormalized normals weight each face by its area on the hillside.
            for (j in offset..offset + 2) {
                val i = (indices[j].toInt() and 0xffff) * 3
                normals[i] -= slopeX.toFloat()
                normals[i + 1] += 1f
                normals[i + 2] -= slopeZ.toFloat()
            }
        }
    }
}

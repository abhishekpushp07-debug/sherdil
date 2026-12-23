package app.sherdil.game.terrain

import kotlin.math.sqrt

internal enum class Footing { SOIL, ROCK, GRASS, PACKED_SNOW }

internal data class GroundHit(
    val up: Double,
    val normal: TerrainPoint,
    val surfaceId: Long,
    val material: Footing,
)

internal data class TerrainReport(
    val spacing: Double,
    val sampleCount: Int,
    val lowest: TerrainPoint,
    val crest: TerrainPoint,
)

/** Heights are sampled once at vertices, footing once at cell centres. */
internal class HeightField(
    val columns: Int,
    val rows: Int,
    val spacing: Double,
    val surfaceId: Long = 1L,
    footingAt: (east: Double, south: Double) -> Footing = { _, _ -> Footing.SOIL },
    heightAt: (east: Double, south: Double) -> Double,
) {
    init {
        // A single global index buffer uses unsigned shorts, including along patch edges.
        require(columns >= 2 && rows >= 2 && columns.toLong() * rows <= 65536)
        require(spacing.toFloat() > 0f && (spacing * maxOf(columns, rows)).toFloat().isFinite())
    }

    val width = (columns - 1) * spacing
    val depth = (rows - 1) * spacing
    private val heights = DoubleArray(columns * rows) { i ->
        val height = heightAt((i % columns) * spacing, (i / columns) * spacing)
        require(height.toFloat().isFinite())
        height
    }
    private val footing = Array((columns - 1) * (rows - 1)) { i ->
        footingAt((i % (columns - 1) + 0.5) * spacing, (i / (columns - 1) + 0.5) * spacing)
    }

    private fun point(i: Int) = TerrainPoint((i % columns) * spacing, (i / columns) * spacing, heights[i])

    val report = TerrainReport(
        spacing, heights.size,
        point(heights.indices.minBy { heights[it] }),
        point(heights.indices.maxBy { heights[it] }),
    )

    fun mesh() = TerrainMesh(this)

    internal fun writePositions(positions: FloatArray) {
        for (i in heights.indices) {
            TerrainFrame.write(positions, i * 3, (i % columns) * spacing, (i / columns) * spacing, heights[i])
        }
    }

    /** Both planes meet on NE–SW. A tie belongs to the northwestern face. */
    fun floor(east: Double, south: Double): GroundHit? {
        if (east !in 0.0..width || south !in 0.0..depth) return null
        val x = east / spacing
        val z = south / spacing
        val col = x.toInt().coerceAtMost(columns - 2)
        val row = z.toInt().coerceAtMost(rows - 2)
        val northWest = row * columns + col
        val u = x - col
        val v = z - row
        val first = u + v <= 1.0
        return triangle(northWest, first) { origin, _, _, slopeX, slopeZ ->
            val offset = if (first) 0 else 1
            val up = heights[origin] + spacing * ((u - offset) * slopeX + (v - offset) * slopeZ)
            val scale = 1.0 / sqrt(1.0 + slopeX * slopeX + slopeZ * slopeZ)
            GroundHit(
                up, TerrainPoint(-slopeX * scale, -slopeZ * scale, scale),
                surfaceId, footing[row * (columns - 1) + col],
            )
        }
    }

    /** Report the same upward-wound vertices and face slopes for simulation and drawing. */
    internal inline fun <T> triangle(
        northWest: Int,
        first: Boolean,
        visit: (origin: Int, alongZ: Int, alongX: Int, slopeX: Double, slopeZ: Double) -> T,
    ): T {
        val origin = if (first) northWest else northWest + columns + 1
        val step = if (first) 1 else -1
        val alongZ = origin + step * columns
        val alongX = origin + step
        val run = step * spacing
        val slopeX = (heights[alongX] - heights[origin]) / run
        val slopeZ = (heights[alongZ] - heights[origin]) / run
        return visit(origin, alongZ, alongX, slopeX, slopeZ)
    }
}

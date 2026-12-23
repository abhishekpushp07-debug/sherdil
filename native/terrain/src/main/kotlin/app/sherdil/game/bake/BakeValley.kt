package app.sherdil.game.bake

import app.sherdil.game.ridges.KashmirRidges
import app.sherdil.game.terrain.Chowki7
import app.sherdil.game.terrain.HeightField
import java.io.DataOutputStream
import java.io.File
import kotlin.math.*

private fun srgb(value: Float): Int {
    val c = if (value < 0.0031308) 12.92 * value else 1.055 * value.toDouble().pow(1.0 / 2.4) - 0.055
    return (255 * c).roundToInt().coerceIn(0, 255)
}

private fun rgb(r: Double, g: Double, b: Double) =
    (r.roundToInt().coerceIn(0, 255) shl 16) or (g.roundToInt().coerceIn(0, 255) shl 8) or
        b.roundToInt().coerceIn(0, 255)

private fun sky(): Geometry = Geometry(0).apply {
    // A closed cube. The shader evaluates lighting from the ray, independent of eye position.
    for (y in listOf(-620f, 620f)) {
        for (z in listOf(-510f, 730f)) for (x in listOf(-540f, 700f)) vertex(x, y, z, 0)
    }
    fun quad(a: Int, b: Int, c: Int, d: Int) { face(a,b,c); face(a,c,d) }
    quad(0,1,3,2)
    quad(4,6,7,5)
    quad(0,4,5,1)
    quad(2,3,7,6)
    quad(0,2,6,4)
    quad(1,5,7,3)
}

private fun slope(ground: HeightField): Geometry = Geometry(155).apply {
    val terrain = ground.mesh()
    val positions = terrain.positions
    for (i in positions.indices step 3) {
        val x = positions[i].toDouble()
        val z = positions[i + 2].toDouble()
        val nx = terrain.normals[i]
        val ny = terrain.normals[i + 1]
        val nz = terrain.normals[i + 2]
        val sun = max(0.0, -0.88 * nx + 0.43 * ny - 0.2 * nz)
        val light = 0.51 + sun * 0.76
        val meadow = sin(x * 0.27 + sin(z * 0.63)) * cos(z * 0.33) * 17 + cos(x * 1.3 + z) * 6
        val spine = trailCenter(z)
        val track = (1.0 - abs(x - spine) / 3.3).coerceIn(0.0, 1.0)
        val worn = (1 - hypot(x - 80, z - 110) / 10).coerceAtLeast(0.0)
        val dirt = max(track, worn)
        val stone = ((1 - ny) * 7.0).coerceIn(0.0, 1.0)
        // Wind scours the trail and steep slopes. Leave snow in sheltered hollows.
        val frost = ((72.0 - z + meadow * 0.5) / 18.0).coerceIn(0.0, 1.0) *
            (1.0 - dirt * 0.85) * (1.0 - stone * 0.94)
        val tint = rgb(
            (116 + 119 * frost + meadow + 63 * dirt + 24 * stone) * light,
            (122 + 129 * frost + meadow * 0.51 + 24 * dirt + 8 * stone) * light,
            (73 + 174 * frost + 0.33 * meadow + dirt * 34 + 42 * stone) * light + 10,
        )
        vertex(x.toFloat(), positions[i + 1], z.toFloat(), tint)
    }
    faces(terrain.indices)
    // Extend the ground down into the first belt, outside the walkable mesh.
    fun edge(x: Int, z: Int, dx: Int, dz: Int, steps: Int) {
        var last = -1
        for (i in 0..steps) {
            val east = x + dx * i
            val south = z + dz * i
            val height = requireNotNull(ground.floor(east.toDouble(), south.toDouble())).up.toFloat()
            val base = vertex(east.toFloat(), height, south.toFloat(), 0x566049)
            vertex(east + (east - 80) * 0.16f, -23f, south + (south - 110) * 0.16f, 0x444b40)
            if (last >= 0) {
                face(last, base, last + 1)
                face(base, base + 1, last + 1)
            }
            last = base
        }
    }
    edge(0, 0, 2, 0, 80)
    edge(160, 0, 0, 2, 110)
    edge(160, 220, -2, 0, 80)
    edge(0, 220, 0, -2, 110)
}

fun main(args: Array<String>) {
    val ground = Chowki7.create()
    println("Chowki 7 in metres: ${ground.report}")
    val meshes = mutableListOf(slope(ground))
    val ranges = KashmirRidges.build()
    for (ridge in ranges) {
        meshes += Geometry(85).apply {
            val c = ridge.colors
            val p = ridge.positions
            for (i in p.indices step 3) {
                val color = (srgb(c[i]) shl 16) or (srgb(c[i + 1]) shl 8) or srgb(c[i + 2])
                vertex(p[i], p[i + 1], p[i + 2], color)
            }
            faces(ridge.indices)
        }
    }
    val forest = deodars(ground)
    meshes += forest
    val bank = scree(ground)
    meshes += bank
    meshes += meadow(ground)
    meshes += treeline(ranges.first())
    meshes += sky()
    val target = File(args.single())
    target.parentFile.mkdirs()
    DataOutputStream(target.outputStream().buffered()).use { out ->
        out.writeInt(0x53445632)
        for (z in 0..220 step 2) for (x in 0..160 step 2) {
            out.writeFloat(ground.floor(x.toDouble(), z.toDouble())!!.up.toFloat())
        }
        out.write(canopyLight(ground, forest))
        out.write(trailLight(ground, bank))
        out.writeInt(meshes.size)
        meshes.forEach { out.write(it.encode()) }
    }
    println("Chowki 7: ${meshes.size} batches, ${meshes.sumOf { it.size }} vertices, ${target.length()} bytes")
}

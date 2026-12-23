package app.sherdil.game.bake

import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.game.ridges.KashmirRidges
import app.sherdil.game.ridges.RidgeMesh
import app.sherdil.game.terrain.Chowki7
import app.sherdil.game.terrain.HeightField
import java.io.DataOutputStream
import java.io.File
import kotlin.math.*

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

private fun writeScene(
    target: File, ground: HeightField, meshes: List<Geometry>, shadows: ByteArray, contacts: ByteArray,
    pieces: Map<Long, Geometry> = emptyMap(),
) {
    target.parentFile.mkdirs()
    DataOutputStream(target.outputStream().buffered()).use { out ->
        out.writeInt(if (pieces.isEmpty()) 0x53445633 else 0x53444e31)
        for (z in 0..220 step 2) for (x in 0..160 step 2) {
            out.writeFloat(ground.floor(x.toDouble(), z.toDouble())!!.up.toFloat())
        }
        out.write(shadows)
        out.write(contacts)
        out.writeInt(meshes.size + pieces.size)
        fun batch(id: Long, geometry: Geometry) {
            if (pieces.isNotEmpty()) out.writeLong(id)
            geometry.bounds().forEach(out::writeFloat)
            out.write(geometry.encode())
        }
        meshes.forEach { batch(0, it) }
        pieces.forEach { (id, geometry) -> batch(id, geometry) }
    }
    println("${target.name}: ${meshes.size + pieces.size} batches, ${target.length()} bytes")
}

/** The independent ridge feet used to break through the flat southern orbit.
 * Let the planted snow apron carry the foreground. Keep every crest and
 * the rear skirt fixed, and anchor the distant trees to this same surface. */
internal fun nightSkirt(ridge: RidgeMesh): RidgeMesh {
    val columns = ridge.indices[2].toInt() and 65535
    val p = ridge.positions.copyOf()
    fun smooth(t: Float): Float {
        val u = t.coerceIn(0f, 1f)
        return u * u * (3f - 2f * u)
    }
    for (i in 3 * columns until p.size - 6 * columns step 3) {
        val x = p[i]
        val z = p[i + 2]
        val edge = maxOf(maxOf(-x, x - 160f), maxOf(-z, z - 220f))
        if (z <= 110f || edge >= 44f) continue
        val weight = smooth((z - 110f) / 24f) * (1f - smooth((edge - 16f) / 28f))
        p[i + 1] -= (p[i + 1] + 8f) * weight
    }
    return RidgeMesh(p, ridge.colors, ridge.indices, ridge.duskUv)
}

fun main(args: Array<String>) {
    require(args.size in 1..2)
    val ground = Chowki7.create()
    val ranges = KashmirRidges.build()
    val ridges = ranges.flatMap { ridgeSectors(it) }
    val skyBox = sky()
    val skyLine = listOf(treeline(ranges.first()), skyBox)
    val forest = deodars(ground)
    val bank = scree(ground)
    writeScene(File(args[0]), ground, listOf(slope(ground)) + ridges + forest + bank + meadow(ground) + skyLine,
        canopyLight(ground, forest), trailLight(ground, bank))

    if (args.size == 2) {
        val world = chowki7().withArmouryDoor().start(7L)
        val night = nightLandscape(world)
        val posts = nightPosts(world)
        val grass = nightGrass()
        val chips = trailFragments(world)
        require(posts.isNotEmpty() && 0L !in posts)
        val dusk = duskShadows(KashmirRidges.build(dusk = true)).map(::nightSkirt)
        val duskRidges = dusk.flatMap(::ridgeSectors)
        val duskSkyLine = listOf(treeline(dusk.first()), skyBox)
        writeScene(File(args[1]), night.ground, listOf(night.land) + duskRidges + night.forest +
            grass + chips + trailCrust() + duskSkyLine,
            canopyLight(night.ground, night.forest), nightContacts(world, posts, grass, chips),
            posts + nightLoot(world).mapKeys { (id, _) -> 10_000L + id })
    }
}

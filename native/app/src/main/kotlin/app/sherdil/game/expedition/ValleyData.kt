package app.sherdil.game.expedition

import android.content.res.AssetManager
import android.graphics.BitmapFactory
import app.sherdil.actors.rig.JOINTS
import app.sherdil.game.campaign.EscortClip
import app.sherdil.game.campaign.escortClips
import app.sherdil.game.campaign.Feature
import app.sherdil.game.campaign.ChapterSound
import app.sherdil.game.campaign.routeProp
import app.sherdil.game.campaign.airborneRock
import app.sherdil.game.campaign.routeScenery
import app.sherdil.game.campaign.routeTerrain
import app.sherdil.rules.Weapon
import app.sherdil.game.night.PatrolStart
import java.io.DataInputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal class Batch(
    val bounds: FloatArray,
    val count: Int,
    val indexCount: Int,
    val vertices: ByteBuffer,
    val indices: ByteBuffer,
    val coverId: Long = 0L,
)

internal class PatrolMesh(
    val count: Int, val indexCount: Int, val vertices: ByteBuffer, val indices: ByteBuffer,
    private val ends: IntArray? = null,
) {
    fun indicesFor(level: Int): Int {
        require(level in 0..3)
        return ends?.get(level) ?: indexCount
    }
}

/** Rebase the three additions once on the asset worker, never on pickup or while drawing.
 * All four appearances share the same vertex buffer, material, joints and draw call. */
internal fun withFieldPack(soldier: PatrolMesh, additions: List<PatrolMesh>): PatrolMesh {
    require(additions.size == 3)
    val parts = listOf(soldier) + additions
    val vertices = parts.sumOf { it.count }
    require(vertices in 3..65535)
    val indices = parts.sumOf { it.indexCount }
    val points = ByteBuffer.allocateDirect(vertices * 28).order(ByteOrder.nativeOrder())
    val faces = ByteBuffer.allocateDirect(indices * 2).order(ByteOrder.nativeOrder())
    val ends = IntArray(parts.size)
    var base = 0
    parts.forEachIndexed { level, mesh ->
        require(mesh.vertices.remaining() == 28 * mesh.count && mesh.indices.remaining() == mesh.indexCount * 2)
        points.put(mesh.vertices.duplicate())
        val input = mesh.indices.duplicate().order(ByteOrder.nativeOrder())
        if (base == 0) faces.put(input) else repeat(mesh.indexCount) {
            val index = input.short.toInt() and 65535
            require(index < mesh.count)
            faces.putShort((base + index).toShort())
        }
        ends[level] = faces.position() / 2
        base += mesh.count
    }
    points.flip()
    faces.flip()
    return PatrolMesh(vertices, indices, points, faces, ends)
}

internal class PatrolAssets(
    val start: PatrolStart,
    val soldier: PatrolMesh, val sentry: PatrolMesh, val weapons: Map<Weapon, PatrolMesh>, val material: ByteBuffer,
    val shots: ByteBuffer,
)

internal class SurfaceTexture(
    val name: String, val width: Int, val height: Int, val pixels: ByteBuffer, val channels: Int,
) {
    init {
        require(pixels.remaining() == width * height * channels)
    }
}

/** Both repeat with the same mip filter. One RG8 sampler keeps their values independent. */
internal fun grainRelief(grain: ByteArray, relief: ByteArray): SurfaceTexture {
    require(grain.size == 256 * 256 && relief.size == grain.size)
    val pixels = ByteBuffer.allocateDirect(grain.size * 2).order(ByteOrder.nativeOrder())
    for (i in grain.indices) pixels.put(grain[i]).put(relief[i])
    pixels.flip()
    return SurfaceTexture("grain", 256, 256, pixels, 2)
}

/** Independent linear masks. The spare alpha plane carries the armoury textile. */
internal fun foliageMasks(open: (String) -> InputStream): SurfaceTexture {
    val side = 256
    val pixels = ByteBuffer.allocateDirect(side * side * 4).order(ByteOrder.nativeOrder())
    val chunk = ByteArray(4096)
    // Only one source is open at a time. Absolute writes leave the upload position at zero.
    for ((channel, name) in listOf("bough.r8", "sedge.r8", "spruce.r8", "runner.r8").withIndex()) {
        DataInputStream(open(name)).use { input ->
            var offset = channel
            repeat(side * side / chunk.size) {
                input.readFully(chunk)
                for (value in chunk) {
                    pixels.put(offset, value)
                    offset += 4
                }
            }
            require(input.read() == -1) { "Unexpected bytes in $name" }
        }
    }
    return SurfaceTexture("bough", side, side, pixels, 4)
}

internal class ValleyData(
    val floor: WalkSurface,
    val meshes: List<Batch>,
    val material: ByteBuffer,
    val maps: List<SurfaceTexture>,
    val mission: PatrolAssets? = null,
    val operation: Int = 0,
    val soundtrack: ChapterSound? = null,
    val escorts: Map<Feature, EscortClip> = emptyMap(),
) {
    companion object {
        private fun ByteArray.direct() =
            ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder()).also { it.put(this).flip() }

        private fun DataInputStream.packedInt() = Integer.reverseBytes(readInt())

        fun load(assets: AssetManager, mission: Boolean = false, operation: Int = 0): ValleyData {
            require(operation == 0 || (mission && operation in 2..4))
            fun bytes(path: String) = assets.open("materials/$path").use { it.readBytes() }
            fun read(path: String) = bytes(path).direct()
            val material = read(if (operation == 0) "valley.filamat" else "route.filamat")

            // Decode off the UI thread. Keep the footpath sharp and downsample the broad surfaces.
            fun color(name: String, source: String, reduction: Int = 2): SurfaceTexture {
                val options = BitmapFactory.Options().apply {
                    inSampleSize = reduction
                    inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
                }
                val bitmap = assets.open("materials/$source.jpg").use {
                    requireNotNull(BitmapFactory.decodeStream(it, null, options))
                }
                try {
                    val bytes = ByteBuffer.allocateDirect(bitmap.byteCount).order(ByteOrder.nativeOrder())
                    bitmap.copyPixelsToBuffer(bytes)
                    bytes.flip()
                    return SurfaceTexture(name, bitmap.width, bitmap.height, bytes, 4)
                } finally {
                    bitmap.recycle()
                }
            }
            fun person(name: String) = DataInputStream(assets.open("patrol/$name.bin").buffered()).use { input ->
                require(input.readInt() == 0x53444131 && input.readInt() == JOINTS + 1)
                val count = input.readInt()
                val indices = input.readInt()
                require(count in 3..65535 && indices in 3..393210 && indices % 3 == 0)
                val mesh = PatrolMesh(count, indices, ByteArray(count * 28).also(input::readFully).direct(),
                    ByteArray(indices * 2).also(input::readFully).direct())
                require(input.read() == -1)
                mesh
            }
            val patrol = if (mission) {
                val weapons = Weapon.entries.filter { it.firstMode != null }.associateWith { person(it.id) }
                val hero = withFieldPack(person("soldier"), (1..3).map { person("ruck$it") })
                PatrolAssets(PatrolStart(), hero, person("sentry"), weapons, read("patrol.filamat"), read("shot.filamat"))
            } else null
            if (operation != 0) {
                // Build offline on the asset worker. Skip the outpost and its two lighting atlases.
                val terrain = routeTerrain(operation)
                for (kind in Feature.entries) routeProp(kind)
                if (operation == 3) airborneRock()
                val maps = listOf(grainRelief(bytes("grain.r8"), bytes("relief.r8")),
                    foliageMasks { assets.open("materials/$it") }, color("meadow", "grass_ground"),
                    color("gravel", "rocky_trail", 1), color("cliff", "cliff_side"),
                    color("snowpack", "snow_01"), color("timber", "rough_wood"),
                    color("masonry", "old_stone_wall"))
                return ValleyData(WalkSurface(FloatArray(81 * 111)), listOf(terrain, routeScenery(operation, terrain)), material, maps,
                    patrol, operation, ChapterSound(operation), escortClips(operation))
            }
            val file = if (mission) "pehli" else "chowki7"
            return DataInputStream(assets.open("landscape/$file.bin").buffered()).use { input ->
                require(input.readInt() == if (mission) 0x53444e31 else 0x53445633)
                val floor = WalkSurface(FloatArray(81 * 111) { input.readFloat() })
                // Stream both lighting maps into Filament's buffers without two full heap copies.
                val block = ByteArray(16 * 1024)
                fun light(name: String, width: Int, height: Int): SurfaceTexture {
                    val pixels = ByteBuffer.allocateDirect(width * height).order(ByteOrder.nativeOrder())
                    while (pixels.hasRemaining()) {
                        val n = minOf(block.size, pixels.remaining())
                        input.readFully(block, 0, n)
                        pixels.put(block, 0, n)
                    }
                    pixels.flip()
                    return SurfaceTexture(name, width, height, pixels, 1)
                }
                val maps = listOf(
                    grainRelief(bytes("grain.r8"), bytes("relief.r8")),
                    foliageMasks { assets.open("materials/$it") },
                    light("canopy", 512, 704), light("trailLight", 768, 1152),
                    color("meadow", if (mission) "snow_03" else "grass_ground"), color("gravel", "rocky_trail", 1),
                    color("cliff", "cliff_side"), color("scree", "aerial_rocks_02")) +
                    if (mission) listOf(color("snowpack", "snow_01"), color("timber", "rough_wood"),
                        color("masonry", "old_stone_wall")) else emptyList()
                val count = input.readInt()
                require(count in 5..(if (mission) 112 else 48))
                val batches = List(count) {
                    val piece = if (mission) input.readLong() else 0L
                    val bounds = FloatArray(6) { input.readFloat() }
                    require(bounds.all { it.isFinite() } && (3..5).all { bounds[it] > 0f })
                    val vertices = input.packedInt()
                    val indices = input.packedInt()
                    require(vertices in 3..65535 && indices in 3..393210 && indices % 3 == 0)
                    Batch(bounds, vertices, indices, ByteArray(vertices * 20).also(input::readFully).direct(),
                        ByteArray(indices * 2).also(input::readFully).direct(), piece)
                }
                require(input.read() == -1)
                ValleyData(floor, batches, material, maps, patrol)
            }
        }
    }
}

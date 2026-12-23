package app.sherdil.game.expedition

import android.content.res.AssetManager
import android.graphics.BitmapFactory
import app.sherdil.actors.rig.JOINTS
import app.sherdil.rules.Weapon
import app.sherdil.game.night.PatrolStart
import java.io.DataInputStream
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

internal class PatrolMesh(val count: Int, val indexCount: Int, val vertices: ByteBuffer, val indices: ByteBuffer)
internal class PatrolAssets(
    val start: PatrolStart,
    val soldier: PatrolMesh, val sentry: PatrolMesh, val weapons: Map<Weapon, PatrolMesh>, val material: ByteBuffer,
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

internal class ValleyData(
    val floor: WalkSurface,
    val meshes: List<Batch>,
    val material: ByteBuffer,
    val maps: List<SurfaceTexture>,
    val mission: PatrolAssets? = null,
) {
    companion object {
        private fun ByteArray.direct() =
            ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder()).also { it.put(this).flip() }

        private fun DataInputStream.packedInt() = Integer.reverseBytes(readInt())

        fun load(assets: AssetManager, mission: Boolean = false): ValleyData {
            fun bytes(path: String) = assets.open("materials/$path").use { it.readBytes() }
            fun read(path: String) = bytes(path).direct()
            val material = read("valley.filamat")
            fun gray(name: String) = SurfaceTexture(name, 256, 256, read("$name.r8"), 1)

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
                PatrolAssets(PatrolStart(), person("soldier"), person("sentry"), weapons, read("patrol.filamat"))
            } else null
            val file = if (mission) "pehli" else "chowki7"
            return DataInputStream(assets.open("landscape/$file.bin").buffered()).use { input ->
                require(input.readInt() == if (mission) 0x53444e31 else 0x53445633)
                val floor = WalkSurface(FloatArray(81 * 111) { input.readFloat() })
                val light = ByteArray(512 * 704).also(input::readFully)
                val contact = ByteArray(768 * 1152).also(input::readFully)
                val maps = listOf(
                    grainRelief(bytes("grain.r8"), bytes("relief.r8")), gray("bough"), gray("spruce"), gray("sedge"),
                    SurfaceTexture("canopy", 512, 704, light.direct(), 1),
                    SurfaceTexture("trailLight", 768, 1152, contact.direct(), 1),
                    color("meadow", if (mission) "snow_03" else "grass_ground"), color("gravel", "rocky_trail", 1),
                    color("cliff", "cliff_side"), color("scree", "aerial_rocks_02")) +
                    if (mission) listOf(color("snowpack", "snow_01")) else emptyList()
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

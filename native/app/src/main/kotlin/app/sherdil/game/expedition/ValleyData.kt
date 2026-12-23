package app.sherdil.game.expedition

import android.content.res.AssetManager
import android.graphics.BitmapFactory
import java.io.DataInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal class Batch(
    val bounds: FloatArray,
    val count: Int,
    val indexCount: Int,
    val vertices: ByteBuffer,
    val indices: ByteBuffer,
)

internal class SurfaceTexture(val name: String, val width: Int, val height: Int, val pixels: ByteBuffer, val mono: Boolean)

internal class ValleyData(
    val floor: WalkSurface,
    val meshes: List<Batch>,
    val material: ByteBuffer,
    val maps: List<SurfaceTexture>,
) {
    companion object {
        private fun ByteArray.direct() =
            ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder()).also { it.put(this).flip() }

        private fun DataInputStream.packedInt() = Integer.reverseBytes(readInt())

        fun load(assets: AssetManager): ValleyData {
            fun read(path: String) = assets.open("materials/$path").use { it.readBytes().direct() }
            val material = read("valley.filamat")
            fun gray(name: String) = SurfaceTexture(name, 256, 256, read("$name.r8"), true).also {
                require(it.pixels.remaining() == 256 * 256)
            }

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
                    check(bytes.remaining() == bitmap.width * bitmap.height * 4)
                    return SurfaceTexture(name, bitmap.width, bitmap.height, bytes, false)
                } finally {
                    bitmap.recycle()
                }
            }
            return DataInputStream(assets.open("landscape/chowki7.bin").buffered()).use { input ->
                require(input.readInt() == 0x53445633)
                val floor = WalkSurface(FloatArray(81 * 111) { input.readFloat() })
                val light = ByteArray(512 * 704).also(input::readFully)
                val contact = ByteArray(768 * 1152).also(input::readFully)
                val maps = listOf(
                    gray("grain"), gray("relief"), gray("bough"), gray("spruce"), gray("sedge"),
                    SurfaceTexture("canopy", 512, 704, light.direct(), true),
                    SurfaceTexture("trailLight", 768, 1152, contact.direct(), true),
                    color("meadow", "grass_ground"), color("gravel", "rocky_trail", 1),
                    color("cliff", "cliff_side"), color("scree", "aerial_rocks_02"))
                val count = input.readInt()
                require(count in 5..48)
                val batches = List(count) {
                    val bounds = FloatArray(6) { input.readFloat() }
                    require(bounds.all { it.isFinite() } && (3..5).all { bounds[it] > 0f })
                    val vertices = input.packedInt()
                    val indices = input.packedInt()
                    require(vertices in 3..65535 && indices in 3..393210 && indices % 3 == 0)
                    Batch(bounds, vertices, indices, ByteArray(vertices * 20).also(input::readFully).direct(),
                        ByteArray(indices * 2).also(input::readFully).direct())
                }
                require(input.read() == -1)
                ValleyData(floor, batches, material, maps)
            }
        }
    }
}

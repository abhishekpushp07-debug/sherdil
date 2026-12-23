package app.sherdil.game.expedition

import android.content.res.AssetManager
import java.io.DataInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal class Batch(val count: Int, val indexCount: Int, val vertices: ByteBuffer, val indices: ByteBuffer)

internal class ValleyData(
    val floor: WalkSurface,
    val meshes: List<Batch>,
    val material: ByteBuffer,
    val grain: ByteBuffer,
) {
    companion object {
        private fun ByteArray.direct() =
            ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder()).also { it.put(this).flip() }

        private fun DataInputStream.packedInt() = Integer.reverseBytes(readInt())

        fun load(assets: AssetManager): ValleyData {
            fun read(path: String) = assets.open("materials/$path").use { it.readBytes().direct() }
            val material = read("valley.filamat")
            val grain = read("grain.r8")
            require(grain.remaining() == 256 * 256)
            return DataInputStream(assets.open("landscape/chowki7.bin").buffered()).use { input ->
                require(input.readInt() == 0x53445631)
                val floor = WalkSurface(FloatArray(81 * 111) { input.readFloat() })
                val count = input.readInt()
                require(count in 5..24)
                val batches = List(count) {
                    val vertices = input.packedInt()
                    val indices = input.packedInt()
                    require(vertices in 3..65535 && indices in 3..393210 && indices % 3 == 0)
                    Batch(vertices, indices, ByteArray(vertices * 16).also(input::readFully).direct(),
                        ByteArray(indices * 2).also(input::readFully).direct())
                }
                require(input.read() == -1)
                ValleyData(floor, batches, material, grain)
            }
        }
    }
}

package app.sherdil.trial

import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32

internal class TrialAssetException(val path: String, detail: String, cause: IOException? = null) :
    IOException("$path $detail", cause)

internal class TrialAssets private constructor(
    val mesh: ByteArray,
    val pixels: ByteArray,
    val triangleMaterial: ByteArray,
    val cornersMaterial: ByteArray,
) {
    companion object {
        const val MESH = "meshes/triangle.bin"
        const val IMAGE = "textures/corners.rgba"

        fun load(open: (String) -> InputStream, start: (TrialAssets) -> Unit) {
            fun read(path: String, size: Int, checksum: Long): ByteArray {
                val bytes = try {
                    open(path).use { it.readBytes() }
                } catch (cause: IOException) {
                    throw TrialAssetException(path, "could not be read", cause)
                }
                if (bytes.size != size) {
                    throw TrialAssetException(path, "expected $size bytes, read ${bytes.size}")
                }
                if (CRC32().apply { update(bytes) }.value != checksum) {
                    throw TrialAssetException(path, "checksum mismatch")
                }
                return bytes
            }

            // Check lengths and CRC32 after :trial:assembleDebug from native/ with
            // unzip -v trial/build/outputs/apk/debug/trial-debug.apk 'assets/*/*'
            start(TrialAssets(
                mesh = read(MESH, 8502, 0x2bff41a8L),
                pixels = read(IMAGE, 16, 0x5a45d9f2L),
                triangleMaterial = read("materials/triangle.filamat", 25248, 0x710318c5L),
                cornersMaterial = read("materials/corners.filamat", 25407, 0x8a3d040dL),
            ))
        }
    }
}

internal fun ByteArray.uploadBuffer(offset: Int = 0, count: Int = size) =
    ByteBuffer.allocateDirect(count).order(ByteOrder.LITTLE_ENDIAN).apply {
        put(this@uploadBuffer, offset, count)
        flip()
    }

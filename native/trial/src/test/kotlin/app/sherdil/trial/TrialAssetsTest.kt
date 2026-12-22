package app.sherdil.trial

import java.io.File
import java.io.FileNotFoundException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TrialAssetsTest {
    private val files = File("src/main/assets")
    private val paths = listOf(
        "meshes/triangle.bin", "textures/corners.rgba",
        "materials/triangle.filamat", "materials/corners.filamat",
    )

    @Test
    fun packagedFilesStartTheTrialOnce() {
        var starts = 0
        TrialAssets.load({ files.resolve(it).inputStream() }) { assets ->
            starts++
            assertEquals(8502, assets.mesh.size)
            assertEquals(16, assets.pixels.size)
            assertEquals(25248, assets.triangleMaterial.size)
            assertEquals(25407, assets.cornersMaterial.size)
        }
        assertEquals(1, starts)
    }

    @Test
    fun oneMissingByteInAnyResourceNamesTheFileAndPreventsStartup() {
        for (badPath in paths) {
            val bytes = files.resolve(badPath).readBytes()
            var starts = 0
            val error = assertThrows(TrialAssetException::class.java) {
                TrialAssets.load({ path ->
                    if (path == badPath) bytes.inputStream(0, bytes.size - 1)
                    else files.resolve(path).inputStream()
                }) { starts++ }
            }
            assertEquals(0, starts)
            assertEquals(badPath, error.path)
            assertEquals("$badPath expected ${bytes.size} bytes, read ${bytes.size - 1}", error.message)
        }
    }

    @Test
    fun missingResourceReportsTheExactPathWithoutStarting() {
        val missing = "materials/corners.filamat"
        val error = assertThrows(TrialAssetException::class.java) {
            TrialAssets.load({ path ->
                if (path == missing) throw FileNotFoundException()
                files.resolve(path).inputStream()
            }) { error("Started with missing material") }
        }
        assertEquals(missing, error.path)
        assertTrue(error.cause is FileNotFoundException)
    }

    @Test
    fun sameLengthCorruptMaterialCannotReachTheRenderer() {
        val corrupt = "materials/triangle.filamat"
        val error = assertThrows(TrialAssetException::class.java) {
            TrialAssets.load({ path ->
                val bytes = files.resolve(path).readBytes()
                if (path == corrupt) bytes[0] = 0
                bytes.inputStream()
            }) { error("Started with corrupt material") }
        }
        assertEquals(corrupt, error.path)
        assertEquals("$corrupt checksum mismatch", error.message)
    }
}

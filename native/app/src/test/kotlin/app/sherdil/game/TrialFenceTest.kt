package app.sherdil.game

import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TrialFenceTest {
    @get:Rule val temporary = TemporaryFolder()

    private fun apk(vararg files: Pair<String, String>) = temporary.newFile().apply {
        ZipOutputStream(outputStream()).use { zip ->
            for ((name, contents) in files) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(contents.toByteArray())
                zip.closeEntry()
            }
        }
    }

    private val manifest = "AndroidManifest.xml" to "manifest"
    private val code = "classes.dex" to "code"

    @Test fun acceptsOnlyTheCorrectTrialAsset() {
        TrialFence.checkTrial(apk(manifest, code, TrialFence.path to TrialFence.marker))
        for (entry in listOf(TrialFence.path to "wrong", "assets/renamed" to TrialFence.marker)) {
            assertThrows(IllegalArgumentException::class.java) {
                TrialFence.checkTrial(apk(manifest, code, entry))
            }
        }
    }

    @Test fun rejectsEvenAnEmptyMarkerAtItsOriginalPath() {
        TrialFence.checkGame(apk(manifest, code))
        assertThrows(IllegalArgumentException::class.java) {
            TrialFence.checkGame(apk(manifest, code, TrialFence.path to ""))
        }
    }

    @Test fun rejectsMarkerEmbeddedInARenamedCompressedEntry() {
        val prefix = "x".repeat(8190)
        val name = "res/raw/renamed.bin"
        TrialFence.checkGame(apk(manifest, code, name to prefix))
        assertThrows(IllegalArgumentException::class.java) {
            TrialFence.checkGame(apk(manifest, code, name to prefix + TrialFence.marker + "suffix"))
        }
    }

    @Test fun emptyArchiveCannotPassForTheGame() {
        assertThrows(IllegalArgumentException::class.java) { TrialFence.checkGame(apk()) }
    }

    @Test fun trialMarkerDoesNotExcuseAnEmptyManifestOrDex() {
        val asset = TrialFence.path to TrialFence.marker
        for (file in listOf(apk(manifest.first to "", code, asset), apk(manifest, code.first to "", asset))) {
            assertThrows(IllegalArgumentException::class.java) { TrialFence.checkTrial(file) }
        }
    }
}

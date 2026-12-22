package app.sherdil.game

import java.io.File
import java.io.InputStream
import java.util.zip.ZipFile

internal object TrialFence {
    // The same ASCII token identifies both the asset path and its contents.
    const val marker = "SHERDIL_TRIAL_ONLY_V1"
    const val path = "assets/$marker.txt"

    private fun ZipFile.requireApk() {
        for (part in listOf("AndroidManifest.xml", "classes.dex")) {
            require((getEntry(part)?.size ?: 0L) > 0L) { "$name: missing or empty $part" }
        }
    }

    fun checkTrial(apk: File) = ZipFile(apk).use { zip ->
        zip.requireApk()
        val entry = requireNotNull(zip.getEntry(path)) { "$apk: missing $path" }
        require(entry.size <= marker.length + 2L) { "$apk: oversized $path" }
        val text = zip.getInputStream(entry).bufferedReader().use { it.readText() }
        require(text.trimEnd('\r', '\n') == marker) { "$apk: wrong marker in $path" }
    }

    // Keep just enough overlap to detect a marker split across reads of a large binary asset.
    private fun containsMarker(input: InputStream, buffer: ByteArray): Boolean {
        var overlap = 0
        while (true) {
            val read = input.read(buffer, overlap, DEFAULT_BUFFER_SIZE)
            if (read < 0) return false
            val size = overlap + read
            if (marker in String(buffer, 0, size, Charsets.ISO_8859_1)) return true
            overlap = minOf(size, marker.length - 1)
            buffer.copyInto(buffer, 0, size - overlap, size)
        }
    }

    fun checkGame(apk: File) = ZipFile(apk).use { zip ->
        zip.requireApk()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE + marker.length - 1)
        for (entry in zip.entries()) {
            require(marker !in entry.name) { "$apk: trial path ${entry.name}" }
            val found = zip.getInputStream(entry).use { containsMarker(it, buffer) }
            require(!found) { "$apk: trial marker in ${entry.name}" }
        }
    }

    private fun apks(directory: String) = File(directory).walkTopDown()
        .filter { it.isFile && it.extension == "apk" }.toList()
        .also { require(it.isNotEmpty()) { "No APKs in $directory" } }

    @JvmStatic fun main(args: Array<String>) {
        for (trial in apks(args[0])) {
            checkTrial(trial)
            println("${trial.name} contains $path")
        }
        for (game in apks(args[1])) {
            checkGame(game)
            println("${game.name} is free of trial marker paths and bytes")
        }
    }
}

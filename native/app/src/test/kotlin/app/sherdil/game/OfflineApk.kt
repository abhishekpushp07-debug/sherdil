package app.sherdil.game

import java.io.File
import java.util.zip.ZipFile

internal fun checkOfflineApk(apk: File, appId: String, permissions: String): Int {
    require(permissions.lineSequence().first() == "package: $appId") { "$apk: expected package $appId" }
    require("android.permission.INTERNET" !in permissions) { "$apk: INTERNET permission" }
    return ZipFile(apk).use { zip ->
        require(zip.getEntry("classes.dex") != null) { "$apk: missing classes.dex" }
        zip.entries().asSequence()
            .filter { it.name.startsWith("classes") && it.name.endsWith(".dex") }
            .onEach { entry ->
                val bytes = zip.getInputStream(entry).use { it.readBytes() }
                require(bytes.size >= 112 && bytes.decodeToString(0, 4) == "dex\n") {
                    "$apk: invalid ${entry.name}"
                }
                // DEX type descriptors are contiguous ASCII within the string table.
                require("Landroid/webkit/WebView;" !in bytes.toString(Charsets.ISO_8859_1)) {
                    "$apk: WebView reference in ${entry.name}"
                }
            }.count()
    }
}

fun main(args: Array<String>) {
    val (aapt2, appId, directory) = args
    val apks = File(directory).walkTopDown().filter { it.isFile && it.extension == "apk" }.toList()
    require(apks.isNotEmpty()) { "No APKs in $directory" }
    for (apk in apks) {
        val dump = ProcessBuilder(aapt2, "dump", "permissions", apk.absolutePath)
            .redirectError(ProcessBuilder.Redirect.INHERIT).start()
        val permissions = dump.inputStream.bufferedReader().use { it.readText() }
        check(dump.waitFor() == 0) { "aapt2 failed for $apk" }
        val count = checkOfflineApk(apk, appId, permissions)
        println("${apk.name} ($appId): no INTERNET permission or WebView references, DEX count = $count")
    }
}

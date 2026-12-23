package app.sherdil.checkpoint

import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/** The few file operations a save needs. Tests stop or fail any of them. Every one throws IOException when it fails. */
interface Files {
    /** Null when there is no such file. */
    fun size(name: String): Long?
    fun read(name: String): ByteArray
    fun create(name: String): Output

    /** Replaces the target in one move. After a power cut the phone may have forgotten it, until syncFolder() has returned. */
    fun rename(from: String, to: String)

    /** Returns only when the disk has every rename so far. */
    fun syncFolder()
}

interface Output {
    fun write(bytes: ByteArray)

    /** Returns only when the bytes have left the game's hands and the disk has them. */
    fun sync()
    fun close()
}

/**
 * Files inside one private folder of the game. It makes the folder, but the one above must exist. Java alone cannot sync a folder, so the host says how. On Android it opens the
 * folder, calls fsync on it and closes it. The function throws IOException when that fails.
 */
class DiskFiles(private val folder: File, private val sync: (File) -> Unit) : Files {
    private fun file(name: String) = File(folder, name)

    private var folderIsSafe = false

    /**
     * After a power cut a new folder may be gone with everything in it, unless the folder above has been synced. A start that
     * was killed may have made it without doing that, so every start does it once.
     */
    private fun makeFolder() {
        if (folderIsSafe) return
        folder.mkdir()
        sync(folder.absoluteFile.parentFile)
        folderIsSafe = true
    }

    override fun size(name: String): Long? = file(name).takeIf { it.exists() }?.length()
    override fun read(name: String): ByteArray = file(name).readBytes()

    override fun create(name: String): Output {
        makeFolder()
        val out = FileOutputStream(file(name))
        return object : Output {
            override fun write(bytes: ByteArray) = out.write(bytes)
            override fun sync() = out.fd.sync()
            override fun close() = out.close()
        }
    }

    override fun syncFolder() = sync(folder)

    override fun rename(from: String, to: String) {
        if (!file(from).renameTo(file(to))) throw IOException("$from could not become $to")
    }
}

/** Where the next content of a file waits until it is whole. */
internal fun waiting(name: String) = "$name.tmp"

/** Returns only when the disk has all of it. The file it will replace is untouched. */
internal fun Files.writeWaiting(name: String, bytes: ByteArray) {
    val out = create(waiting(name))
    try {
        out.write(bytes)
        out.sync()
    } finally {
        out.close()
    }
}

/** Gives a file another name for good. Every rename goes through here, so that a power cut cannot undo what somebody was told. */
internal fun Files.move(from: String, to: String) {
    rename(from, to)
    syncFolder()
}

/** A reader finds the old bytes or all of the new ones, whenever this stops. */
internal fun Files.replace(name: String, bytes: ByteArray) {
    writeWaiting(name, bytes)
    move(waiting(name), name)
}

/** Moves a file out of the way under a name that no other file has. */
internal fun Files.setAside(name: String) = move(name, generateSequence(1) { it + 1 }.map { "$name.kept$it" }.first { size(it) == null })

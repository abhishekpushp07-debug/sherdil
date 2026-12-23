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

    /** Replaces the target in one move. */
    fun rename(from: String, to: String)
}

interface Output {
    fun write(bytes: ByteArray)

    /** Returns only when the bytes have left the game's hands and the disk has them. */
    fun sync()
    fun close()
}

/** Files inside one private folder of the game. */
class DiskFiles(private val folder: File) : Files {
    private fun file(name: String) = File(folder, name)

    override fun size(name: String): Long? = file(name).takeIf { it.exists() }?.length()
    override fun read(name: String): ByteArray = file(name).readBytes()

    override fun create(name: String): Output {
        folder.mkdirs()
        val out = FileOutputStream(file(name))
        return object : Output {
            override fun write(bytes: ByteArray) = out.write(bytes)
            override fun sync() = out.fd.sync()
            override fun close() = out.close()
        }
    }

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

/** A reader finds the old bytes or all of the new ones, whenever this stops. */
internal fun Files.replace(name: String, bytes: ByteArray) {
    writeWaiting(name, bytes)
    rename(waiting(name), name)
}

/** Moves a file out of the way under a name that no other file has. */
internal fun Files.setAside(name: String) = rename(name, generateSequence(1) { it + 1 }.map { "$name.kept$it" }.first { size(it) == null })

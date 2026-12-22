package app.sherdil.checkpoint

import java.io.File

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
    override fun size(name: String): Long? = TODO("N034.21")
    override fun read(name: String): ByteArray = TODO("N034.21")
    override fun create(name: String): Output = TODO("N034.21")
    override fun rename(from: String, to: String): Unit = TODO("N034.21")
}

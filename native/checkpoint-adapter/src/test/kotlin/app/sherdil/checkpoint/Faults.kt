package app.sherdil.checkpoint

import java.io.IOException

/** A disk in memory. It is fast enough to be stopped at every byte. */
class MemoryFiles(val content: MutableMap<String, ByteArray> = sortedMapOf()) : Files {
    override fun size(name: String) = content[name]?.size?.toLong()
    override fun read(name: String) = content[name]?.copyOf() ?: throw IOException("There is no $name")
    override fun create(name: String): Output {
        content[name] = ByteArray(0)
        return object : Output {
            override fun write(bytes: ByteArray) {
                content[name] = content.getValue(name) + bytes
            }

            override fun sync() {}
            override fun close() {}
        }
    }

    override fun syncFolder() {}
    override fun rename(from: String, to: String) {
        content[to] = content.remove(from) ?: throw IOException("There is no $from")
    }
}

enum class Fault {
    /** One step fails, and the disk works again afterwards. */
    FAILS,

    /** The game ends at this step, so nothing after it happens either. */
    DIES
}

/** Stops at one step. Every byte written is a step, and so is every other thing asked of the disk. */
class FaultyFiles(private val real: Files, private val at: Int, private val fault: Fault) : Files {
    /** Steps so far. */
    var steps = 0
        private set

    private fun step() {
        val now = steps++
        if (now == at || now > at && fault == Fault.DIES) throw IOException("The disk stopped at step $at")
    }

    override fun size(name: String): Long? {
        step()
        return real.size(name)
    }

    override fun read(name: String): ByteArray {
        step()
        return real.read(name)
    }

    override fun create(name: String): Output {
        step()
        val out = real.create(name)
        return object : Output {
            override fun write(bytes: ByteArray) {
                val room = at - steps
                if (room in bytes.indices) out.write(bytes.copyOf(room))
                steps += if (room in bytes.indices) room else bytes.size - 1
                step()
                out.write(bytes)
            }

            override fun sync() {
                step()
                out.sync()
            }

            override fun close() {
                step()
                out.close()
            }
        }
    }

    override fun syncFolder() {
        step()
        real.syncFolder()
    }

    override fun rename(from: String, to: String) {
        step()
        real.rename(from, to)
    }
}

/**
 * A disk that forgets when the power fails, and in the worst way. Bytes are safe only once their own file is synced. Until then
 * the file may come back empty or half written, also under a new name. A new name is safe only once the folder is synced, and
 * any of them may be lost while a later one is kept. Syncing a file saves its own name too, and nothing else.
 */
class ForgetfulFiles(start: Map<String, ByteArray> = emptyMap()) : Files {
    private class Content(var bytes: ByteArray, var safe: Boolean)

    private var safeNames = start.mapValues { (_, bytes) -> Content(bytes, safe = true) }
    private val newNames = mutableListOf<Pair<String, Content>>()

    private fun names(kept: List<Pair<String, Content>> = newNames) =
        kept.fold(safeNames) { names, (name, file) -> names.filterValues { it !== file } + (name to file) }

    /** All that a power cut at this moment may leave. */
    fun leftovers(): List<MemoryFiles> = newNames.fold(listOf(emptyList<Pair<String, Content>>())) { kept, next -> kept + kept.map { it + next } }.flatMap { kept ->
        names(kept).entries.fold(listOf(emptyMap<String, ByteArray>())) { disks, (name, file) ->
            val sizes = if (file.safe) setOf(file.bytes.size) else setOf(0, file.bytes.size / 2, file.bytes.size)
            sizes.flatMap { size -> disks.map { it + (name to file.bytes.copyOf(size)) } }
        }
    }.map { MemoryFiles(it.toSortedMap()) }

    private fun content(name: String) = names()[name] ?: throw IOException("There is no $name")
    override fun size(name: String) = names()[name]?.bytes?.size?.toLong()
    override fun read(name: String) = content(name).bytes
    override fun rename(from: String, to: String) {
        newNames += to to content(from)
    }

    override fun syncFolder() {
        safeNames = names()
        newNames.clear()
    }

    override fun create(name: String): Output {
        val file = Content(ByteArray(0), safe = false)
        newNames += name to file
        return object : Output {
            override fun write(bytes: ByteArray) {
                file.bytes += bytes
                file.safe = false
            }

            override fun sync() {
                file.safe = true
                safeNames = names(newNames.filter { it.second === file })
                newNames.removeAll { it.second === file }
            }

            override fun close() {}
        }
    }
}

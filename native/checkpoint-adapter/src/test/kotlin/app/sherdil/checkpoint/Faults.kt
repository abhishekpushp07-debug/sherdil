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
 * A disk that forgets its newest changes when the power fails. A new file or a new name is safe only once the folder is
 * synced, or once a later sync of any file has carried it along.
 */
class ForgetfulFiles(start: Map<String, ByteArray> = emptyMap()) : Files {
    /** What the folder was after each change since it was last safe, the oldest first. The power may leave any of these. */
    private val after = mutableListOf(start.toMap())
    private val now get() = after.last()

    /** All that a power cut at this moment may leave. */
    fun leftovers() = after.map { MemoryFiles(it.toSortedMap()) }

    private fun change(to: Map<String, ByteArray>) {
        after += to
    }

    override fun size(name: String) = now[name]?.size?.toLong()
    override fun read(name: String) = now[name] ?: throw IOException("There is no $name")
    override fun rename(from: String, to: String) = change(now - from + (to to read(from)))
    override fun syncFolder() {
        after.subList(0, after.size - 1).clear()
    }

    override fun create(name: String): Output {
        change(now + (name to ByteArray(0)))
        return object : Output {
            override fun write(bytes: ByteArray) = change(now + (name to read(name) + bytes))
            override fun sync() = syncFolder()
            override fun close() {}
        }
    }
}

package app.sherdil.checkpoint

import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException
import java.io.SyncFailedException
import java.nio.file.Path
import kotlin.io.path.createSymbolicLinkPointingTo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class DiskSyncTest {
    @TempDir
    lateinit var folder: File

    /** Nothing in /dev can be synced, so the kernel's refusal shows that it was really asked. */
    @Test
    @EnabledOnOs(OS.LINUX)
    fun `Disk · sync asks the kernel and not only the stream`() {
        File(folder, "x").toPath().createSymbolicLinkPointingTo(Path.of("/dev/null"))
        val out = disk(folder).create("x")
        out.write(byteArrayOf(1))
        assertFailsWith<SyncFailedException> { out.sync() }
        out.close()
    }

    @Test
    fun `Disk · a new folder is on the disk itself before the first save is said to be done`() {
        val saves = File(folder, "saves")
        val synced = mutableListOf<File>()
        val store = CheckpointStore(DiskFiles(saves) { synced += it }, RECORDS)
        repeat(2) { assertEquals(Saved.Done, store.save(capture(rounds = 9))) }
        // The second save also moves the first one back.
        assertEquals(listOf(folder, saves, saves, saves), synced)
    }

    @Test
    fun `Disk · a new folder that cannot be synced fails the save, and the next save tries again`() {
        val saves = File(folder, "saves")
        var broken = true
        val store = CheckpointStore(DiskFiles(saves) { if (broken && it == folder) throw IOException("Not now") }, RECORDS)
        repeat(2) { assertIs<Saved.Failed>(store.save(capture(rounds = 9))) }
        broken = false
        assertEquals(Saved.Done, store.save(capture(rounds = 9)))
    }
}

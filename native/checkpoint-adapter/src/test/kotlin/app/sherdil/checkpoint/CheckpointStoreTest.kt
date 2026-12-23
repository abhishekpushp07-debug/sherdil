package app.sherdil.checkpoint

import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class CheckpointStoreTest {
    @TempDir
    lateinit var folder: File

    @Test
    fun `Store · the first save of a new game makes its own folder and leaves one whole file, there and nowhere else`() {
        val private = File(folder, "app/files")
        val store = CheckpointStore(DiskFiles(private), RECORDS)
        assertEquals(Found.Nothing, store.open())
        assertEquals(emptyList(), folder.list()!!.toList(), "Looking must not make anything")

        assertEquals(Saved.Done, store.save(capture(rounds = 13, attempt = 4, step = 2)))
        val opened = assertIs<Found.Game>(CheckpointStore(DiskFiles(private), RECORDS).open())
        assertEquals(listOf<Any>(13, 4L, 2), listOf<Any>(opened.rounds, opened.header.attempt, opened.header.step))
        assertEquals(listOf("app/files/checkpoint.save"), folder.walk().filter { it.isFile }.map { it.toRelativeString(folder) }.toList())
    }
}

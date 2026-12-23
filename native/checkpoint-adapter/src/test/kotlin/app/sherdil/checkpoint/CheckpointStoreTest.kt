package app.sherdil.checkpoint

import app.sherdil.rules.Armour
import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.Calibre
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stack
import app.sherdil.rules.scenarios.range
import app.sherdil.save.Capture
import app.sherdil.save.Place
import app.sherdil.save.Records
import app.sherdil.save.assertSameWorld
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

    private val store get() = CheckpointStore(DiskFiles(folder), RECORDS)
    private fun spoil(name: String) = File(folder, name).appendText("x")
    private fun saveSteps(vararg steps: Pair<Long, Int>) = steps.forEach { (attempt, step) -> assertEquals(Saved.Done, store.save(capture(rounds = step, attempt, step))) }

    /** Which save opens, and what the store says about it. */
    private fun opened() = assertIs<Found.Game>(store.open()).run { listOf<Any>(header.attempt, header.step, from) }

    @Test
    fun `Store · when the latest save is spoiled or gone, the one before it opens with everything he had`() {
        val before = world(rounds = 11).also {
            it.soldier.bag += Stack("bandage", 3)
            it.soldier.ammo.take(Calibre.MM556, 7)
            it.soldier.vest = Armour(ArmourLevel.TWO, 33.5)
            it.items.clear()
        }
        for (lose in listOf<(File) -> Unit>({ it.appendText("x") }, { it.delete() }, { it.writeBytes(ByteArray(0)) })) {
            assertEquals(Saved.Done, store.save(assertIs<Capture>(RECORDS.capture(before, attempt = 1, step = 1))))
            saveSteps(1L to 2)
            assertEquals(listOf<Any>(1L, 2, Generation.LATEST), opened())
            lose(File(folder, "checkpoint.save"))

            assertEquals(listOf<Any>(1L, 1, Generation.PREVIOUS), opened())
            assertSameWorld(before, assertIs<Found.Game>(store.open()).world)
        }
    }

    @Test
    fun `Store · a save of another attempt is offered only as such, and the older steps of this one come first`() {
        saveSteps(1L to 1, 1L to 2, 2L to 1)
        spoil("checkpoint.save")
        assertEquals(listOf<Any>(1L, 2, Generation.ANOTHER_RUN), opened())

        saveSteps(2L to 1, 2L to 2)
        spoil("checkpoint.save")
        assertEquals(listOf<Any>(2L, 1, Generation.PREVIOUS), opened())
        spoil("checkpoint.previous")
        assertEquals(listOf<Any>(1L, 2, Generation.ANOTHER_RUN), opened())
    }

    @Test
    fun `Store · a save of another map is offered only as such, also within one attempt`() {
        val maps = listOf(range(), range().copy(id = "second"))
        val records = Records(rules = 1, { id -> maps.find { it.id == id }?.let(::Place) })
        val store = CheckpointStore(DiskFiles(folder), records)
        for ((step, map) in maps.withIndex()) {
            val world = map.world(seed = 7).also { Rules.BASE.step(it, Input()) }
            assertEquals(Saved.Done, store.save(assertIs<Capture>(records.capture(world, attempt = 1, step))))
        }
        spoil("checkpoint.save")
        val found = assertIs<Found.Game>(store.open())
        assertEquals("range" to Generation.ANOTHER_RUN, found.header.scenario to found.from)
    }

    @Test
    fun `Store · a run on Sherdil is offered no checkpoint, whatever lies there`() {
        saveSteps(1L to 1)
        assertEquals(Found.Nothing, store.offer(Difficulty.SHERDIL))
        assertIs<Found.Game>(store.offer(Difficulty.JAWAN))
        spoil("checkpoint.save")
        assertEquals(Found.Nothing, store.offer(Difficulty.SHERDIL))
    }
}

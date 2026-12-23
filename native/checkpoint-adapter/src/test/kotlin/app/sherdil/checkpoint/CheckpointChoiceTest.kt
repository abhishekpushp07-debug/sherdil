package app.sherdil.checkpoint

import app.sherdil.rules.scenarios.range
import app.sherdil.save.Capture
import app.sherdil.save.Place
import app.sherdil.save.Records
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class CheckpointChoiceTest {
    private val newer = Records(rules = 2, { Place(range()) }).let { it.write(assertIs<Capture>(it.capture(world(rounds = 9), attempt = 1, step = 3))) }

    private fun twoSteps() = MemoryFiles().also { disk ->
        for (step in 1..2) assertEquals(Saved.Done, CheckpointStore(disk, RECORDS).save(capture(rounds = step, step = step)))
    }

    @Test
    fun `Choice · a latest save of a newer game is said to be one, although an older save would open`() {
        val disk = twoSteps()
        disk.content["checkpoint.save"] = newer
        assertEquals(Found.TooNew, CheckpointStore(disk, RECORDS).open())
        disk.content["checkpoint.save"] = "damaged".toByteArray()
        assertEquals(1, CheckpointStore(disk, RECORDS).open().rounds)
    }

    @Test
    fun `Choice · a latest save that does not answer is said to be so, and an older one is not opened silently`() {
        val disk = twoSteps()
        val silent = object : Files by disk {
            override fun read(name: String) = if (name == "checkpoint.save") throw IOException("No answer") else disk.read(name)
        }
        assertIs<Found.CouldNotRead>(CheckpointStore(silent, RECORDS).open())
        assertEquals(2, CheckpointStore(disk, RECORDS).open().rounds)
    }

    @Test
    fun `Choice · the bytes of a checkpoint are synced and closed before it takes the old one's place`() {
        val disk = twoSteps()
        val said = ArrayList<String>()
        val telling = object : Files by disk {
            override fun create(name: String): Output = disk.create(name).let { out ->
                object : Output {
                    override fun write(bytes: ByteArray) { said += "write"; out.write(bytes) }
                    override fun sync() { said += "sync"; out.sync() }
                    override fun close() { said += "close"; out.close() }
                }
            }
            override fun rename(from: String, to: String) { said += "rename"; disk.rename(from, to) }
        }
        assertEquals(Saved.Done, CheckpointStore(telling, RECORDS).save(capture(rounds = 3, step = 3)))
        assertEquals(listOf("write", "sync", "close", "rename"), said.take(4))
    }
}

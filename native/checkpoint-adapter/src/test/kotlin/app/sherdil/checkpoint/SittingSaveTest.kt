package app.sherdil.checkpoint

import app.sherdil.rules.Digest
import app.sherdil.rules.Input
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.scenarios.range
import app.sherdil.save.Capture
import app.sherdil.save.Mode
import app.sherdil.save.PartCodec
import app.sherdil.save.Place
import app.sherdil.save.Records
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter
import app.sherdil.save.StepSaves
import app.sherdil.save.assertSameWorld
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Stands in for what the result screen counts. */
private data class Tally(var retries: Int = 0, var deeds: Int = 0) : Part {
    override fun copy(): Part = Tally(retries, deeds)
    override fun digest(into: Digest) = into.run {
        add(retries)
        add(deeds)
    }
}

private object TallyCodec : PartCodec<Tally> {
    override val name = "tally"
    override val version = 1
    override fun write(part: Tally, to: SaveWriter) = to.run {
        int(part.retries)
        int(part.deeds)
    }

    override fun read(from: SaveReader, version: Int) = Tally(from.int(), from.int())
}

class SittingSaveTest {
    private fun records(content: Long = 5) = Records(rules = 1, { Place(range(), content = content) }, sittings = TallyCodec)

    /** Every call is a new start of the game on the same disk. */
    private fun store(disk: MemoryFiles, content: Long = 5) = CheckpointStore(disk, records(content))

    @Test
    fun `Retry · he tries again and the game is closed, and the next start still knows it, in the world of the checkpoint`() {
        val disk = MemoryFiles()
        val saves = StepSaves(records(), Mode.CAMPAIGN, attempt = 1, step = 1)
        val checkpoint = world(rounds = 9)
        val tally = Tally(deeds = 2)
        assertEquals(Saved.Done, store(disk).save(assertIs<Capture>(saves.afterTick(checkpoint, step = 2, tally))))

        // He did something bad after the checkpoint, was shot, and tried again.
        tally.deeds++
        tally.retries++
        assertEquals(Saved.Done, store(disk).save(assertIs<Capture>(saves.afterRetry(checkpoint, step = 2, tally))))

        val next = assertIs<Found.Game>(store(disk).open())
        assertEquals(Tally(retries = 1, deeds = 3), next.sitting)
        assertEquals(2, next.header.step)
        assertSameWorld(checkpoint, next.world)
    }

    @Test
    fun `Retry · he opens his save, is lost before the next step and tries again, twice in each start of the game, and never loses the checkpoint`() {
        val disk = MemoryFiles()
        val checkpoint = world(rounds = 9)
        assertEquals(Saved.Done, store(disk).save(assertIs<Capture>(StepSaves(records(), Mode.CAMPAIGN, attempt = 7, step = 1).afterTick(checkpoint, step = 2, Tally()))))

        var losses = 0
        repeat(3) {
            val found = assertIs<Found.Game>(store(disk).open())
            assertEquals(7L to 2, found.header.run { attempt to step })
            assertEquals(Tally(retries = losses), found.sitting)
            assertSameWorld(checkpoint, found.world)

            val saves = StepSaves(records(), Mode.CAMPAIGN, found.header)
            val tally = found.sitting as Tally
            repeat(2) {
                val run = found.world.copy()
                Rules.BASE.step(run, Input(mx = 1.0))
                assertNull(saves.afterTick(run, step = 2, tally))
                run.soldier.hp = 0.0
                Rules.BASE.step(run, Input())
                assertEquals(Status.LOST, run.status)
                losses = ++tally.retries
                assertEquals(Saved.Done, store(disk).save(assertIs<Capture>(saves.afterRetry(found.world, found.header.step, tally))))
            }
        }
        assertEquals(Tally(retries = 6), assertIs<Found.Game>(store(disk).open()).sitting)
    }

    @Test
    fun `Changed · saves of an edited mission are not opened, the player is told why, and only his choice moves them`() {
        val disk = MemoryFiles()
        for (step in 2..3) assertEquals(Saved.Done, store(disk).save(assertIs<Capture>(records().capture(world(rounds = step), attempt = 1, step))))
        val before = disk.content.toMap()

        val found = assertIs<Found.Unusable>(store(disk, content = 6).open())
        assertEquals("range" to 3, assertNotNull(found.changed).run { scenario to step })
        assertEquals(Notice.MISSION_CHANGED, found.notice)
        assertEquals(before, disk.content)

        assertEquals(Saved.Done, store(disk, content = 6).clearTheWay())
        assertEquals(Found.Nothing, store(disk, content = 6).open())
        assertEquals(before.values.toSet(), disk.content.values.toSet())
    }

    @Test
    fun `Changed · an earlier run opens in place of the edited mission, and the player is told that the newer one has changed`() {
        val disk = MemoryFiles()
        val old = Records(rules = 1, { Place(range()) })
        assertEquals(Saved.Done, CheckpointStore(disk, old).save(assertIs<Capture>(old.capture(world(rounds = 4), attempt = 9, step = 7))))
        disk.content["checkpoint.earlier"] = disk.content.remove("checkpoint.save")!!
        assertEquals(null, assertIs<Found.Game>(CheckpointStore(disk, old).open()).changed)
        disk.content["checkpoint.save"] = records().let { it.write(assertIs<Capture>(it.capture(world(rounds = 5), attempt = 1, step = 3))) }

        val found = assertIs<Found.Game>(CheckpointStore(disk, old).open())
        assertEquals(Generation.ANOTHER_RUN to 7, found.from to found.header.step)
        assertEquals(1L to 3, assertNotNull(found.changed).run { attempt to step })
    }

    @Test
    fun `Changed · when the newest save is damaged, the player is not told that its mission has changed`() {
        val disk = MemoryFiles()
        for (step in 2..3) store(disk).save(assertIs<Capture>(records().capture(world(rounds = step), attempt = 1, step)))
        disk.content["checkpoint.save"] = "damaged".toByteArray()
        val found = assertIs<Found.Unusable>(store(disk, content = 6).open())
        assertEquals(null to Notice.SAVES_UNUSABLE, found.changed to found.notice)
    }
}

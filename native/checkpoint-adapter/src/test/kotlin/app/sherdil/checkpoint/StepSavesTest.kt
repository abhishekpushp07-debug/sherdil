package app.sherdil.checkpoint

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.scenarios.range
import app.sherdil.save.Capture
import app.sherdil.save.Captured
import app.sherdil.save.Mode
import app.sherdil.save.StepSaves
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class StepSavesTest {
    @TempDir
    lateinit var folder: File

    /** Plays 40 ticks with a new step on ticks 11 and 21, and answers with the ticks that were saved. The hero may die on one of them. */
    private fun play(mode: Mode, difficulty: Difficulty, dies: Int? = null): List<Long> {
        val store = CheckpointStore(DiskFiles(folder), RECORDS)
        val world = range().world(seed = 7, Options(difficulty))
        val saves = StepSaves(RECORDS, mode, attempt = 5, step = 1)
        return (1..40).mapNotNull { tick ->
            if (tick == dies) world.soldier.hp = 0.0
            Rules.BASE.step(world, Input(mx = 1.0, holdFire = true))
            val capture = saves.afterTick(world, step = if (tick < 11) 1 else if (tick < 21) 2 else 3) as? Capture ?: return@mapNotNull null
            store.save(capture)
            assertIs<Found.Game>(store.open()).header.tick
        }
    }

    @Test
    fun `Steps · a Jawan campaign saves once at each new step and on no other tick`() {
        assertEquals(listOf(11L, 21L), play(Mode.CAMPAIGN, Difficulty.JAWAN))
        val header = assertIs<Found.Game>(CheckpointStore(DiskFiles(folder), RECORDS).open()).header
        assertEquals(5, header.attempt)
        assertEquals(3, header.step)
    }

    @Test
    fun `Steps · practice and royale write no file at all`() {
        for (mode in listOf(Mode.PRACTICE, Mode.ROYALE)) assertEquals(emptyList(), play(mode, Difficulty.JAWAN))
        assertEquals(emptyList(), folder.list()!!.toList())
    }

    @Test
    fun `Steps · Sherdil has no checkpoints, so his campaign writes no file`() {
        assertEquals(emptyList(), play(Mode.CAMPAIGN, Difficulty.SHERDIL))
        assertEquals(emptyList(), folder.list()!!.toList())
        for (other in Difficulty.entries - Difficulty.SHERDIL) assertEquals(2, play(Mode.CAMPAIGN, other).size)
    }

    @Test
    fun `Steps · a step that changes as he dies is not saved`() = assertEquals(listOf(11L), play(Mode.CAMPAIGN, Difficulty.JAWAN, dies = 21))

    @Test
    fun `Steps · Sherdil is not a failed save, so there is nothing to report`() {
        val world = world(rounds = 3, Difficulty.SHERDIL)
        assertNull(StepSaves(RECORDS, Mode.CAMPAIGN, attempt = 5, step = 1).afterTick(world, step = 2))
    }

    @Test
    fun `Steps · a jump over a step and a step back are saved too`() {
        val world = range().world(seed = 7)
        val saves = StepSaves(RECORDS, Mode.CAMPAIGN, attempt = 1, step = 1)
        val saved = listOf(1, 4, 4, 2).map { step ->
            Rules.BASE.step(world, Input())
            (saves.afterTick(world, step) as? Capture)?.step
        }
        assertEquals(listOf(null, 4, null, 2), saved)
    }

    @Test
    fun `Steps · a step that could not be captured is tried again on the next tick`() {
        val world = range().world(seed = 7)
        val saves = StepSaves(RECORDS, Mode.CAMPAIGN, attempt = 1, step = 1)
        Rules.BASE.step(world, Input())
        val gun = world.soldier.gun!!
        val rounds = gun.rounds
        gun.rounds = -1
        assertIs<Captured.Refused>(saves.afterTick(world, step = 2))
        gun.rounds = rounds
        Rules.BASE.step(world, Input())
        assertIs<Capture>(saves.afterTick(world, step = 2))
    }
}

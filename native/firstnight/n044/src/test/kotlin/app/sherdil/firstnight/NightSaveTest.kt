package app.sherdil.firstnight

import app.sherdil.ai.n026.Deed
import app.sherdil.ai.n026.DeedKind
import app.sherdil.ai.n026.Harmed
import app.sherdil.firstnight.loss.best
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.fingerprint
import app.sherdil.save.Capture
import app.sherdil.save.Captured
import app.sherdil.save.Mode
import app.sherdil.save.Reading
import app.sherdil.save.StepSaves
import app.sherdil.save.forgetFingers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NightSaveTest {
    /** An attempt and what saves it, as a host has them. */
    private class Host(val attempt: Attempt, val saves: StepSaves) {
        constructor(attempt: Attempt, mode: Mode = Mode.CAMPAIGN) : this(attempt, StepSaves(FirstNight.records, mode, attempt = 5, FirstNight.stepOf(attempt.world)))

        val world get() = attempt.world

        /** One tick, and the save that it asks for. */
        fun step(input: Input): ByteArray? {
            attempt.step(input)
            if (world.status != Status.PLAYING) return null
            return saves.afterTick(world, FirstNight.stepOf(world), attempt.sitting)?.let(::bytes)
        }

        fun lose() {
            world.soldier.hp = 0.0
            attempt.step(Input())
            assertEquals(Status.LOST, world.status)
        }

        fun retry() = FirstNight.retry(attempt, saves)
    }

    /** The game was closed, and this is all that is left. */
    private fun open(save: ByteArray): Host {
        val opened = assertIs<Reading.Opened>(FirstNight.records.read(save))
        return Host(FirstNight.resume(opened.world, opened.sitting, SaveSlot.CAMPAIGN), StepSaves(FirstNight.records, Mode.CAMPAIGN, opened.header))
    }

    /** One player for both: he looks at the first, and the second gets the same controls. Every tick must be the same, to the end. */
    private fun assertSameToTheEnd(one: Host, other: Host) {
        val player = Shelf(one.attempt)
        assertEquals(one.world.fingerprint(), other.world.fingerprint(), "At the start")
        while (player.playing) {
            val input = player.input()
            for (host in listOf(one, other)) host.step(input)
            assertEquals(one.world.fingerprint(), other.world.fingerprint(), "Tick ${one.world.tick}")
        }
        assertTrue(one.world.status != Status.PLAYING, "It never ended")
        assertEquals(one.attempt.result(), other.attempt.result())
    }

    @Test
    fun `Night save · closed at the start of any step, the night plays on tick for tick as if he had only lifted his fingers`() {
        val whole = Host(FirstNight.attempt(seed = 1))
        val player = Shelf(whole.attempt)
        val played = mutableListOf<Pair<Input, String>>()
        val saved = mutableListOf<Pair<Int, ByteArray>>()
        while (player.playing) {
            val input = player.input()
            whole.step(input)?.let { saved += played.size + 1 to it }
            played += input to whole.world.fingerprint()
        }
        assertEquals(Status.WON, whole.world.status)
        assertEquals(FirstNight.mission.steps.size - 1, saved.size, "One save at the start of each step but the first")
        for ((ticks, save) in saved) {
            val later = open(save)
            assertEquals(played[ticks - 1].second, later.world.fingerprint())
            // The same night again, never closed. At this tick the fingers leave the glass, as they do when the game closes.
            val open = Host(FirstNight.attempt(seed = 1))
            for ((input) in played.take(ticks)) open.step(input)
            open.world.forgetFingers()
            for ((input) in played.drop(ticks)) {
                for (host in listOf(open, later)) host.step(input)
                assertEquals(open.world.fingerprint(), later.world.fingerprint(), "Saved after $ticks ticks, tick ${later.world.tick}")
            }
            assertEquals(open.attempt.result(), later.attempt.result())
        }
    }

    /** Plays until this step has begun. Answers with its save. */
    private fun Host.playTo(step: Int): ByteArray {
        val player = Shelf(attempt)
        while (player.playing) step(player.input())?.let { if (FirstNight.stepOf(world) == step) return it }
        error("He never came to step $step")
    }

    @Test
    fun `Night save · a loss, a retry and the next step are kept, and the game may be closed after each of them`() {
        val stayed = Host(FirstNight.attempt(seed = 1))
        stayed.playTo(2)
        repeat(100) { stayed.step(Input(mx = 1.0)) }
        stayed.lose()
        val retried = stayed.retry()
        val afterRetry = open(bytes(retried))
        assertEquals(1, afterRetry.attempt.run)
        assertEquals(stayed.world.fingerprint(), afterRetry.world.fingerprint())

        val save = stayed.playTo(3)
        val nextStep = open(save)
        assertEquals(1 to 3, nextStep.attempt.run to FirstNight.stepOf(nextStep.world))
        assertSameToTheEnd(stayed, nextStep)
        assertSameToTheEnd(afterRetry, open(bytes(retried)))
    }

    @Test
    fun `Night save · whoever goes on and falls before the next step is back at his save, not at the beginning`() {
        val save = Host(FirstNight.attempt(seed = 1)).playTo(3)
        val start = open(save).world.fingerprint()
        var last = save
        for (losses in 1..3) {
            val host = open(last)
            assertEquals(losses - 1, host.attempt.run)
            repeat(50 * losses) { host.step(Input(mx = 1.0)) }
            assertNotEquals(start, host.world.fingerprint())
            host.lose()
            last = bytes(host.retry())
            assertEquals(start, open(last).world.fingerprint())
            assertEquals(start, host.world.fingerprint())
            assertEquals(losses, host.attempt.run)
        }
    }

    @Test
    fun `Night save · before the first save, and on the hardest level, a retry begins the night again and saves nothing`() {
        for (level in listOf(Difficulty.JAWAN, Difficulty.SHERDIL)) {
            val host = Host(FirstNight.attempt(seed = 1, Options(level)))
            repeat(60) { assertNull(host.step(Input(mx = 1.0))) }
            host.lose()
            assertNull(host.retry(), "$level")
            assertEquals(FirstNight.attempt(seed = 1, Options(level)).world.fingerprint(), host.world.fingerprint())
            assertEquals(1, host.attempt.run)
        }
    }

    @Test
    fun `Night save · on every level each step has its number, and its save carries it`() {
        for (level in Difficulty.entries) {
            val host = Host(FirstNight.attempt(seed = 1, Options(level)))
            val player = Shelf(host.attempt)
            val numbers = mutableListOf(FirstNight.stepOf(host.world))
            val saved = mutableListOf<Int>()
            while (player.playing) {
                // However hard the level is, he comes to the end.
                host.world.soldier.hp = 100.0
                host.step(player.input())?.let { saved += assertIs<Reading.Opened>(FirstNight.records.read(it)).header.step }
                numbers += FirstNight.stepOf(host.world)
            }
            assertEquals(Status.WON, host.world.status, "$level")
            assertEquals(listOf(1, 2, 3, 4, 5, 0), numbers.distinct(), "$level")
            assertEquals(if (level == Difficulty.SHERDIL) emptyList() else listOf(2, 3, 4, 5), saved, "$level")
        }
    }

    @Test
    fun `Night save · a practice night that goes on from a save stays practice`() {
        // Before the save he harms a man who has given up.
        val harm = FirstNight.rules.with(Stage.ITEMS) { if (it.tick == 5L) it.events += Harmed(101) }
        val save = Host(Attempt(FirstNight.mission, harm, seed = 1)).playTo(3)
        fun played(slot: SaveSlot): Attempt {
            val opened = assertIs<Reading.Opened>(FirstNight.records.read(save))
            val attempt = FirstNight.resume(opened.world, opened.sitting, slot)
            val player = Shelf(attempt)
            while (player.playing) {
                attempt.world.soldier.hp = 100.0
                player.step()
            }
            assertEquals(Status.WON, attempt.world.status)
            return attempt
        }
        assertEquals(listOf(Deed(101, DeedKind.HARM)), played(SaveSlot.CAMPAIGN).deeds)
        val practice = played(SaveSlot.PRACTICE)
        assertEquals(emptyList(), practice.deeds)
        assertNull(practice.best())
    }

    @Test
    fun `Night save · a retry in practice saves nothing, but he goes on where his step began`() {
        val host = Host(FirstNight.attempt(seed = 1, slot = SaveSlot.PRACTICE), Mode.PRACTICE)
        val player = Shelf(host.attempt)
        while (FirstNight.stepOf(host.world) < 3) assertNull(host.step(player.input()))
        val start = host.world.fingerprint()
        for (losses in 1..2) {
            repeat(50) { assertNull(host.step(Input(mx = 1.0))) }
            host.lose()
            assertNull(host.retry())
            assertEquals(start, host.world.fingerprint())
            assertEquals(3 to losses, FirstNight.stepOf(host.world) to host.attempt.run)
        }
    }

    @Test
    fun `Night save · a retry that is asked for in the middle of a fight does nothing`() {
        val host = Host(FirstNight.attempt(seed = 1))
        host.playTo(2)
        host.step(Input(mx = 1.0))
        val before = host.world.fingerprint()
        assertNull(host.retry())
        assertEquals(before to 0, host.world.fingerprint() to host.attempt.run)
    }
}

private fun bytes(save: Captured?) = FirstNight.records.write(assertIs<Capture>(save))

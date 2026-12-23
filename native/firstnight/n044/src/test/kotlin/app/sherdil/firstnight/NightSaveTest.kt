package app.sherdil.firstnight

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.Options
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NightSaveTest {
    /** An attempt and what saves it, as a host has them. */
    private class Host(val attempt: Attempt, val saves: StepSaves) {
        constructor(attempt: Attempt) : this(attempt, StepSaves(FirstNight.records, Mode.CAMPAIGN, attempt = 5, FirstNight.stepOf(attempt.world)))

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

        fun retry() = assertNotNull(FirstNight.retry(attempt, saves))
    }

    /** The game was closed, and this is all that is left. */
    private fun open(save: ByteArray): Host {
        val opened = assertIs<Reading.Opened>(FirstNight.records.read(save))
        return Host(FirstNight.resume(opened.world, opened.sitting), StepSaves(FirstNight.records, Mode.CAMPAIGN, opened.header))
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
    fun `Night save · closed at the start of any step, the night plays on tick for tick as if it had never been closed`() {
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
            for ((input, fingerprint) in played.drop(ticks)) {
                later.step(input)
                assertEquals(fingerprint, later.world.fingerprint(), "Saved after $ticks ticks, tick ${later.world.tick}")
            }
            assertEquals(whole.attempt.result(), later.attempt.result())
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
        val afterRetry = open(bytes(retried.save))
        assertEquals(1, afterRetry.attempt.run)
        // Each start of the game forgets the fingers, and so did the retry.
        afterRetry.world.forgetFingers()
        assertEquals(stayed.world.fingerprint(), afterRetry.world.fingerprint())

        val save = stayed.playTo(3)
        val nextStep = open(save)
        assertEquals(1 to 3, nextStep.attempt.run to FirstNight.stepOf(nextStep.world))
        assertSameToTheEnd(stayed, nextStep)
        assertSameToTheEnd(afterRetry, open(bytes(retried.save)).also { it.world.forgetFingers() })
    }

    @Test
    fun `Night save · whoever goes on and falls before the next step is back at his save, not at the beginning`() {
        val save = Host(FirstNight.attempt(seed = 1)).playTo(3)
        val start = open(save).world.apply { forgetFingers() }
        assertNotEquals(start.fingerprint(), open(save).world.fingerprint(), "No finger was down")
        var last = save
        for (losses in 1..3) {
            val host = open(last)
            assertEquals(losses - 1, host.attempt.run)
            val fingers = host.world.forgetFingers()
            repeat(50 * losses) { host.step(fingers.input(Input(mx = 1.0))) }
            host.lose()
            last = bytes(host.retry().save)
            // What the fingers did then belongs to the save. Only the world he plays on forgets it.
            assertEquals(open(save).world.fingerprint(), open(last).world.fingerprint())
            assertEquals(start.fingerprint(), host.world.fingerprint())
            assertEquals(losses, host.attempt.run)
        }
    }

    @Test
    fun `Night save · before the first save, and on the hardest level, a retry begins the night again and saves nothing`() {
        for (level in listOf(Difficulty.JAWAN, Difficulty.SHERDIL)) {
            val host = Host(FirstNight.attempt(seed = 1, Options(level)))
            repeat(60) { assertNull(host.step(Input(mx = 1.0))) }
            host.lose()
            assertNull(host.retry().save, "$level")
            assertEquals(FirstNight.attempt(seed = 1, Options(level)).world.apply { forgetFingers() }.fingerprint(), host.world.fingerprint())
            assertEquals(1, host.attempt.run)
        }
    }

    @Test
    fun `Night save · a retry forgets the finger that was down, and asked for in the middle of a fight it does nothing`() {
        val host = Host(FirstNight.attempt(seed = 1))
        host.playTo(2)
        host.step(Input(mx = 1.0))
        val before = host.world.fingerprint()
        assertNull(FirstNight.retry(host.attempt, host.saves))
        assertEquals(before to 0, host.world.fingerprint() to host.attempt.run)

        host.lose()
        val fingers = host.retry().fingers
        assertEquals(Input(), host.world.controls.copy(holdFire = false))
        assertEquals(Input(mx = 1.0), fingers.input(Input(mx = 1.0)))
    }
}

private fun bytes(save: Captured?) = FirstNight.records.write(assertIs<Capture>(save))

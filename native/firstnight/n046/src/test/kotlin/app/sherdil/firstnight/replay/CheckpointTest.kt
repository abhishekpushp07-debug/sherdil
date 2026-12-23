package app.sherdil.firstnight.replay

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.nightView
import app.sherdil.firstnight.withNight
import app.sherdil.rules.Status
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.save.Played
import app.sherdil.save.RunLog
import app.sherdil.save.Start
import app.sherdil.save.forgetFingers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The real night goes on from the bytes of a save. */
class CheckpointTest {
    private val night = FirstNight.mission
    private val rules = FirstNight.rules.withNight()

    private fun replayed(log: RunLog): World = assertIs<Played.Done>(night.play(logs, log)).also { assertNull(it.wrong) }.world

    @Test
    fun `Checkpoint · from the bytes of every step the rest of a won night ends in the same victory`() {
        for (night in listOf(won.log, explorer.second)) fromEveryStep(night)
        assertTrue(explorer.first.view().goals.cacheFound)
    }

    private fun fromEveryStep(tape: RunLog) {
        val whole = FirstNight.attempt(tape.identity.seed)
        val touches = tape.touches
        touches.forEach(whole::step)
        assertEquals(tape.marks.last().fingerprint, whole.world.fingerprint())
        val ends = night.stepEnds(logs, tape)
        assertEquals(5, ends.size)
        for (from in listOf(1L) + ends.dropLast(1).map { it.tick }) {
            val before = FirstNight.attempt(tape.identity.seed)
            touches.take(from.toInt()).forEach(before::step)
            val save = before.save()
            // The rules alone, as in a replay, because an attempt forgets the fingers when it goes on.
            val world = opened(save).world
            val recorder = logs.goOn(save, world)
            for (input in touches.drop(from.toInt())) {
                recorder.record(world, input)
                rules.step(world, input)
                if (world.stepEnd() != null) recorder.mark(world)
            }
            val log = recorder.log().sent()
            assertIs<Start.Checkpoint>(log.start)
            for ((name, after) in listOf("played on" to world, "replayed" to replayed(log))) {
                assertEquals(Status.WON to whole.world.tick, after.status to after.tick, "$name from tick $from")
                assertEquals(whole.world.supplies(), after.supplies(), "$name from tick $from")
                assertEquals(whole.view().goals, after.nightView().goals, "$name from tick $from")
                assertEquals(whole.world.fingerprint(), after.fingerprint(), "$name from tick $from")
            }
            assertEquals(ends.filter { it.tick > from }, night.stepEnds(logs, log))

            // Whoever closed the game comes to the same as whoever only lifted his fingers there, with everything that is counted.
            val closed = opened(save)
            before.world.forgetFingers()
            for (input in touches.drop(from.toInt())) for (attempt in listOf(before, closed)) attempt.step(input)
            assertEquals(before.world.fingerprint(), closed.world.fingerprint(), "Closed at tick $from")
            assertEquals(before.result(), closed.result(), "Closed at tick $from")
        }
    }

    /** What the host does after a defeat: it saves the checkpoint, forgets the fingers and begins a new log there. */
    @Test
    fun `Checkpoint · after a defeat and a retry he plays on from the save, and the new log plays the same`() {
        val (attempt, _) = lost(plan = stands)
        assertEquals(Status.LOST, attempt.world.status)
        attempt.retry()
        assertEquals(won.ends[1].tick, attempt.world.tick)
        val save = attempt.save()
        fun goOn(night: Attempt): RunLog {
            val recorder = logs.goOn(save, night.world)
            val fingers = recorder.forgetFingers(night.world)
            fingers.holdFire = false
            for (touch in won.log.touches.drop(won.ends[1].tick.toInt())) {
                if (night.world.status != Status.PLAYING) break
                val input = fingers.input(touch)
                recorder.record(night.world, input)
                night.step(input)
            }
            recorder.mark(night.world)
            return recorder.log().sent()
        }
        val back = opened(save)
        val logs = listOf(goOn(attempt), goOn(back))
        assertEquals(1 to 1, attempt.run to back.run)
        assertEquals(attempt.result(), back.result())
        for (log in logs) assertEquals(attempt.world.fingerprint(), replayed(log).fingerprint())
        assertEquals(attempt.world.fingerprint(), back.world.fingerprint())
    }
}

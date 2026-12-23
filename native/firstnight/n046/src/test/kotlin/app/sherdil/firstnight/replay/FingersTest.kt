package app.sherdil.firstnight.replay

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.FirstNight
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.save.Fingers
import app.sherdil.save.LogReading
import app.sherdil.save.Played
import app.sherdil.save.Recorder
import app.sherdil.save.RunLog
import app.sherdil.save.forgetFingers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The player leaves the game in the middle of a night and comes back, or begins it again after a loss. */
class FingersTest {
    private val night = FirstNight.mission

    private fun again(log: RunLog, rules: Rules = FirstNight.rules, seen: (World) -> Unit = {}) =
        assertIs<Played.Done>(night.play(logs, assertIs<LogReading.Opened>(logs.read(logs.write(log))).log, rules = rules, afterTick = seen))

    /** He runs, another app comes in front after 60 ticks, and his thumb needs a moment to find the stick again. */
    private fun interrupted(forget: Recorder.(World) -> Fingers): Triple<World, RunLog, List<String>> {
        val attempt = FirstNight.attempt(seed = 7)
        val recorder = logs.begin(attempt.world, attempt = 3)
        var fingers = recorder.forgetFingers(attempt.world)
        val ticks = List(200) { tick ->
            if (tick == 60) fingers = recorder.forget(attempt.world)
            val input = fingers.input(if (tick in 60..63) Input() else Input(my = 1.0))
            recorder.record(attempt.world, input)
            attempt.step(input)
            attempt.world.fingerprint()
        }
        recorder.mark(attempt.world)
        return Triple(attempt.world, recorder.log(), ticks)
    }

    @Test
    fun `Fingers · a night that he left for another app stays one tape, and it plays the same`() {
        val (world, log, ticks) = interrupted { forgetFingers(it) }
        assertEquals(listOf(0L, 60L), log.forgotten)
        val replayed = mutableListOf<String>()
        val played = again(log) { replayed += it.fingerprint() }
        assertEquals(ticks, replayed)
        assertNull(played.wrong)
        assertEquals(world.soldier.pos, played.world.soldier.pos)
    }

    @Test
    fun `Fingers · a host that forgets them behind the back of the tape is found out by its next mark`() {
        val (world, log, _) = interrupted { it.forgetFingers() }
        val played = again(log)
        assertTrue(distance(world.soldier.pos, played.world.soldier.pos) > 1.0, "The case is too weak: he ends at the same place")
        assertEquals(200, assertNotNull(played.wrong).tick)
    }

    @Test
    fun `Fingers · after a loss the night begins a second tape, and each plays by itself`() {
        val start = night.scenario.soldier
        val rules = FirstNight.rules.with(Stage.DAMAGE) { if (it.soldier.pos.y < start.y - 4) it.soldier.hp = 0.0 }
        val attempt = Attempt(night, rules, seed = 7)
        val first = attempt.record(number = 3, touches = generateSequence { Input(my = -1.0) }.iterator())
        val lost = attempt.world
        assertEquals(Status.LOST, lost.status)

        attempt.retry()
        assertEquals(0, attempt.world.tick, "He had reached no step, so he begins again")
        val second = attempt.record(number = 4, touches = List(100) { Input(my = 1.0) }.iterator())
        assertEquals(100, attempt.world.tick)

        for ((log, world) in listOf(second to attempt.world, first to lost)) {
            val played = again(log, rules)
            assertNull(played.wrong)
            assertEquals(world.fingerprint(), played.world.fingerprint())
        }
        assertEquals(listOf(3L, 4L), listOf(first, second).map { it.identity.attempt })
    }
}

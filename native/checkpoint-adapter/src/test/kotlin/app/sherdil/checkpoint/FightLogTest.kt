package app.sherdil.checkpoint

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.n027.withDirector
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.fingerprint
import app.sherdil.rules.randomPilot
import app.sherdil.rules.scenarios.crowd
import app.sherdil.save.Capture
import app.sherdil.save.LogReading
import app.sherdil.save.Place
import app.sherdil.save.Played
import app.sherdil.save.Reading
import app.sherdil.save.Records
import app.sherdil.save.RunLogs
import app.sherdil.save.Start
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FightLogTest {
    @Test
    fun `Log · a run that goes on from a save in the middle of a fight is played again, and every tick is the same`() {
        // He is healed all the time, so that the fight lasts.
        val rules = Rules.BASE.withDirector().with(Stage.END) { it.soldier.hp = 10_000.0 }
        val live = crowd().world(seed = 1)
        fun fighting() = live.foes.count { it.hp > 0.0 && Minds.of(live)[it].state is State.Combat }
        while (live.tick < 100 || fighting() < 10) {
            assertTrue(live.tick < 4_000, "This is no fight, only ${fighting()} are in it")
            rules.step(live, Input(mx = if (live.tick % 180 < 90) 1.0 else -1.0))
        }
        val records = Records(rules = 1, { Place(crowd()) }, codecsFor(live))
        val logs = RunLogs(records, build = "test")
        val save = records.write(assertIs<Capture>(records.capture(live, attempt = 1, step = 2)))

        val world = assertIs<Reading.Opened>(records.read(save)).world
        val recorder = logs.goOn(save, world)
        val fingers = recorder.forgetFingers(world)
        val touch = randomPilot(3)
        var shots = 0
        val ticks = List(300) {
            val input = fingers.input(touch(world))
            recorder.record(world, input)
            rules.step(world, input)
            if (it % 100 == 99) recorder.mark(world)
            shots += world.events.count { event -> event is Event.Shot }
            world.fingerprint()
        }
        assertEquals(Status.PLAYING, world.status)
        assertTrue(shots > 20, "Only $shots shots fell")

        val log = assertIs<LogReading.Opened>(logs.read(logs.write(recorder.log()))).log
        assertIs<Start.Checkpoint>(log.start)
        val again = ArrayList<String>()
        val played = assertIs<Played.Done>(logs.play(log, rules, afterTick = { again += it.fingerprint() }))
        assertEquals(ticks, again)
        assertNull(played.wrong)
        assertSamePlay(world, played.world)
    }
}

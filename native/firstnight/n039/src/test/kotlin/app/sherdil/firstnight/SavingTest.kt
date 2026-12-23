package app.sherdil.firstnight

import app.sherdil.ai.fight.FightingCodec
import app.sherdil.ai.minds.MindsCodec
import app.sherdil.ai.n026.Deed
import app.sherdil.ai.n026.DeedKind
import app.sherdil.ai.n026.MoraleCodec
import app.sherdil.ai.n027.DirectorCodec
import app.sherdil.ai.pressure.PressureCodec
import app.sherdil.ai.senses.SensesCodec
import app.sherdil.ai.squads.SquadsCodec
import app.sherdil.firstnight.loss.LossCodec
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.addToBag
import app.sherdil.rules.fingerprint
import app.sherdil.save.Capture
import app.sherdil.save.LogReading
import app.sherdil.save.Played
import app.sherdil.save.Reading
import app.sherdil.save.Records
import app.sherdil.save.RunLogs
import app.sherdil.save.assertPartIsSaved
import app.sherdil.save.forgetFingers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SavingTest {
    private val mission = chowki7()
    private val records = Records(
        rules = 1, { mission.place() },
        listOf(SensesCodec, MindsCodec, FightingCodec, PressureCodec, SquadsCodec, MoraleCodec, DirectorCodec, LossCodec, NightCodec(mission)),
        SittingCodec,
    )

    /** He quits, the game is gone from memory, and he opens his save. */
    private fun quitAndOpen(attempt: Attempt, rules: Rules = NIGHT_RULES): Attempt {
        val bytes = records.write(records.capture(attempt.world, attempt = 1, step = 1, attempt.sitting).let { assertIs<Capture>(it, "$it") })
        val opened = assertIs<Reading.Opened>(records.read(bytes))
        return Attempt(mission, rules, opened.world, assertIs<Sitting>(opened.sitting), slot = SaveSlot.CAMPAIGN)
    }

    /** The minute is over, the flare is up and the first men have come. */
    private fun inTheDefence() = Attempt(mission, NIGHT_RULES, seed = 7).apply {
        world.soldier.pos = ARMOURY
        while (view().step?.id != "chowki7_defend") {
            step(Input(holdFire = true))
            assertEquals(Status.PLAYING, world.status)
        }
    }

    private fun Attempt.lose() {
        world.soldier.hp = 0.0
        step(Input())
        assertEquals(Status.LOST, world.status)
    }

    @Test
    fun `Saving · every fact of the night comes back`() {
        val night = Night(mission, seed = 3).apply {
            arrived = 40
            pressure = 50
            spotStates[0] = SpotState.SPENT
            spotStates[1] = SpotState.ARMED
            hutLoss = 3
            givenOrders[103] = Vec2(1.0, 2.0)
            givenOrders[104] = Vec2(3.0, 4.0)
            choosesPlace = true
            postHeld = true
            radioAt = Vec2(5.0, 6.0)
            scoutAt = Vec2(7.0, 8.0)
            clueSeen = true
            radioHeld = true
            lit = true
            floor = Floor.ROOF
            holding = 3
            heldTicks = 9
            health = 60.0
            cacheFound = true
            coverKills = 2
        }
        // These come from the mission, and the save of another mission never opens.
        val authored = listOf("mission", "reach", "plant", "defend", "collect", "mark", "cache").mapTo(mutableSetOf()) { "Night.$it" }
        assertPartIsSaved(NightCodec(mission), night, rebuilt = authored, notInDigest = mapOf("Night.seed" to "The world has the same seed in its own digest"))
    }

    @Test
    fun `Saving · every number of the sitting comes back`() {
        val sitting = Sitting().apply {
            retries = 2
            ticks = 900
            kills[Weapon.AK] = 3
            kills[null] = 1
            shots = 20
            hits = 7
            silentKills = 1
            damageTaken = 33.5
            deeds += Deed(101, DeedKind.HARM)
            deeds += Deed(102, DeedKind.TIE)
            notes["n043.heard"] = 4
            notes["another"] = 5
        }
        assertPartIsSaved(SittingCodec, sitting)
    }

    @Test
    fun `Saving · after quitting in the fight he plays on, loses and tries again like someone who never quit`() {
        val stayed = inTheDefence()
        val left = quitAndOpen(stayed)
        for (attempt in listOf(stayed, left)) {
            repeat(300) { attempt.step(Input(mx = 0.5, holdFire = true)) }
            attempt.lose()
        }
        assertEquals(stayed.world.fingerprint(), left.world.fingerprint())
        for (attempt in listOf(stayed, left)) {
            attempt.retry()
            repeat(30) { attempt.step(Input(holdFire = true)) }
        }
        assertEquals("chowki7_defend", left.view().step?.id)
        assertEquals(stayed.world.fingerprint(), left.world.fingerprint())
        assertEquals(1, left.run)
    }

    @Test
    fun `Saving · quitting does not hide how often he tried or what he did`() {
        val attempt = inTheDefence()
        attempt.lose()
        attempt.retry()
        attempt.sitting.notes["n043.heard"] = 1
        val back = quitAndOpen(attempt)
        assertEquals(1, back.run)
        assertEquals(1, back.sitting.notes["n043.heard"])
        attempt.lose()
        back.lose()
        assertEquals(attempt.result(), back.result())
        val fresh = back.startOver()
        assertEquals(0, fresh.run)
        assertTrue(fresh.sitting.notes.isEmpty())
        assertEquals(Attempt(mission, NIGHT_RULES, seed = 7).world.fingerprint(), fresh.world.fingerprint(), "It has the same seed and level")
    }

    @Test
    fun `Saving · a night goes on with the men of its own level`() {
        // Sherdil has no saves.
        for (level in Difficulty.entries - Difficulty.SHERDIL) {
            val stayed = Attempt(mission, NIGHT_RULES, seed = 7, Options(level))
            Night.of(stayed.world).arrived = -1L * ticks(60)
            stayed.world.soldier.pos = Vec2(140.0, 60.0)
            stayed.step(Input(holdFire = true))
            val left = quitAndOpen(stayed)
            assertEquals(Night.of(stayed.world).mission, Night.of(left.world).mission, "$level")
            // By then the second group has come too.
            for (attempt in listOf(stayed, left)) repeat(ticks(75)) { attempt.step(Input(holdFire = true)) }
            assertEquals(stayed.world.fingerprint(), left.world.fingerprint(), "$level")
            assertEquals(level, left.startOver().world.options.difficulty)
        }
    }

    @Test
    fun `Saving · a save of a night with other places does not open`() {
        val bytes = records.write(assertIs<Capture>(records.capture(inTheDefence().world, attempt = 1, step = 1)))
        val moved = mission.copy(steps = mission.steps.map { if (it is Step.Reach) it.copy(at = Vec2(50.0, 90.0)) else it })
        assertNotEquals(mission.content, moved.content)
        assertIs<Reading.MapChanged>(Records(rules = 1, { moved.place() }).read(bytes))
    }

    /** The attack begins while his finger is still on the first spot. */
    private fun holdingWhenTheMinuteEnds(): Pair<Attempt, Input> {
        val attempt = Attempt(mission, Rules.BASE, seed = 7)
        val spot = Night.of(attempt.world).plant.spots[0]
        addToBag(attempt.world.soldier, DEVICE, 2)
        attempt.world.soldier.pos = spot.at
        Night.of(attempt.world).arrived = -1760
        val press = Input(take = spot.id, holdFire = true)
        while (attempt.view().step?.id != "chowki7_defend") {
            attempt.step(press)
            assertEquals(Status.PLAYING, attempt.world.status)
        }
        assertTrue(Night.of(attempt.world).heldTicks in 20..59, "He holds it when the minute ends")
        return attempt to press
    }

    @Test
    fun `Saving · a finger that was down before a retry does not count, and the night plays the same from the disk`() {
        val (attempt, press) = holdingWhenTheMinuteEnds()
        val opened = quitAndOpen(attempt, Rules.BASE)
        attempt.lose()
        attempt.retry()
        for (one in listOf(attempt, opened)) {
            val fingers = one.world.forgetFingers()
            one.step(fingers.input(Input()))
            repeat(59) { one.step(fingers.input(press)) }
            assertEquals(SpotState.EMPTY, Night.of(one.world).spots[0], "The old hold counted")
            one.step(fingers.input(press))
            assertEquals(SpotState.ARMED, Night.of(one.world).spots[0])
        }
        assertEquals(attempt.world.fingerprint(), opened.world.fingerprint())
    }

    @Test
    fun `Saving · a button held through a retry or an opened save starts its hold again, though the host does nothing`() {
        val (attempt, press) = holdingWhenTheMinuteEnds()
        val opened = quitAndOpen(attempt, Rules.BASE)
        attempt.lose()
        attempt.retry()
        assertEquals(attempt.world.fingerprint(), opened.world.fingerprint(), "Before the first tick both are exactly the checkpoint")
        for ((name, one) in listOf("retry" to attempt, "save" to opened)) {
            repeat(59) { one.step(press) }
            assertEquals(SpotState.EMPTY, Night.of(one.world).spots[0], "The old hold counted after the $name")
            one.step(press)
            assertEquals(SpotState.ARMED, Night.of(one.world).spots[0], "After the $name")
        }
        assertEquals(attempt.world.fingerprint(), opened.world.fingerprint())
    }

    @Test
    fun `Saving · a retry with the button still held plays the same from its run log`() {
        val (attempt, press) = holdingWhenTheMinuteEnds()
        attempt.lose()
        attempt.retry()
        val logs = RunLogs(records, build = "test")
        val save = records.write(assertIs<Capture>(records.capture(attempt.world, attempt = 1, step = 3, attempt.sitting)))
        val recorder = logs.goOn(save, attempt.world)
        val fingers = recorder.forgetFingers(attempt.world)
        for (tick in 1..90) {
            val input = fingers.input(if (tick <= 60) press else Input(mx = 1.0))
            recorder.record(attempt.world, input)
            attempt.step(input)
            assertEquals(if (tick < 60) SpotState.EMPTY else SpotState.ARMED, Night.of(attempt.world).spots[0], "Tick $tick")
            // Later the device lies armed either way, so only the hold itself shows a finger that counted twice.
            if (tick == 30) recorder.mark(attempt.world)
        }
        val log = assertIs<LogReading.Opened>(logs.read(logs.write(recorder.log()))).log
        val played = assertIs<Played.Done>(logs.play(log, Rules.BASE.withNight()))
        assertNull(played.wrong)
        assertEquals(attempt.world.fingerprint(), played.world.fingerprint())
    }
}

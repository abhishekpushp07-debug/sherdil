package app.sherdil.firstnight

import app.sherdil.firstnight.tools.GOLDEN_TICKS
import app.sherdil.firstnight.tools.Leg
import app.sherdil.firstnight.tools.WALK
import app.sherdil.firstnight.tools.Walker
import app.sherdil.firstnight.tools.goldenNight
import app.sherdil.firstnight.tools.walkedNight
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.InputLog
import app.sherdil.rules.Options
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SeedTest {
    /** Plays the walk and records every input. It loses once on purpose when asked to, and goes on from the retry. */
    private fun record(seed: Long, loseAt: Long? = null): Pair<Attempt, InputLog> {
        val attempt = Attempt(chowki7(), NIGHT_RULES, seed)
        var log = InputLog("chowki7", seed)
        val walker = Walker()
        val progress = mutableMapOf(0L to walker.progress)
        while (attempt.world.tick < GOLDEN_TICKS) {
            if (attempt.world.tick == loseAt && attempt.run == 0) {
                attempt.world.soldier.hp = 0.0
                attempt.step(Input())
                assertEquals(Status.LOST, attempt.world.status)
                attempt.retry()
                val tick = attempt.world.tick
                log = InputLog(log.scenario, seed, log.entries.filter { it.first < tick }, tick)
                walker.progress = progress.getValue(tick)
            }
            val input = walker.next(attempt.world)
            log.record(attempt.world, input)
            attempt.step(input)
            progress[attempt.world.tick] = walker.progress
            assertEquals(Status.PLAYING, attempt.world.status, "The golden walk loses this night at tick ${attempt.world.tick}")
        }
        return attempt to log
    }

    @Test
    fun `Chowki7 · seed 1999 repeats`() {
        val (attempt, log) = record(1999)
        val night = Night.of(attempt.world)
        assertEquals("chowki7_defend", night.step?.id)
        assertTrue(night.ready, "Both devices stand")
        val played = attempt.world.fingerprint()
        assertEquals(played, chowki7().replay(log, NIGHT_RULES).fingerprint())
        assertEquals(played, goldenNight(), "The golden file watches this same night")

        val late = InputLog(log.scenario, log.seed, log.entries + (1799L to Input(mx = 0.5)), log.end)
        assertNotEquals(played, chowki7().replay(late, NIGHT_RULES).fingerprint())
        assertNotEquals(played, record(2000).first.world.fingerprint())
    }

    @Test
    fun `Chowki7 · the golden night notices sprint, stance and held fire`() {
        val plain = mapOf<String, (Leg) -> Leg>(
            "sprint" to { it.copy(sprint = false) }, "stance" to { it.copy(stance = Stance.STAND) }, "held fire" to { it.copy(holdFire = false) },
        )
        for ((name, change) in plain) assertNotEquals(goldenNight(), walkedNight(WALK.map(change)).fingerprint(), name)
    }

    @Test
    fun `Chowki7 · a night with a retry ends like the same night without one`() {
        val (attempt, log) = record(1999, loseAt = 1700)
        assertEquals(1, attempt.run)
        val straight = record(1999).first.world.fingerprint()
        assertEquals(straight, attempt.world.fingerprint())
        assertEquals(straight, chowki7().replay(log, NIGHT_RULES).fingerprint(), "The log is one straight line")
    }

    @Test
    fun `Chowki7 · a log of another map is refused`() {
        assertFailsWith<IllegalArgumentException> { chowki7().replay(InputLog("yard", 1), NIGHT_RULES) }
        val hard = Options(Difficulty.SHERDIL)
        assertEquals(hard, chowki7().replay(InputLog("chowki7", 1, end = 3, options = hard), NIGHT_RULES).options)
    }

    @Test
    fun `Chowki7 · a log that began in another start is refused`() {
        val (_, log) = record(1999)
        assertFailsWith<IllegalArgumentException> { chowki7().replay(InputLog(log.scenario, log.seed, log.entries, log.end, start = "false"), NIGHT_RULES) }
    }
}
